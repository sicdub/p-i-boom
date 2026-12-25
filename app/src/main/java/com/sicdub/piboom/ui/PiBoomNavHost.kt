package com.sicdub.piboom.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sicdub.piboom.data.AppRepository
import com.sicdub.piboom.data.CredentialRepository
import com.sicdub.piboom.data.CredentialSyncResult
import com.sicdub.piboom.model.Bookmarklet
import com.sicdub.piboom.ui.bookmarklets.BookmarkletImporterSheet
import com.sicdub.piboom.ui.bookmarklets.BookmarkletManagerScreen
import com.sicdub.piboom.ui.browser.PiBrowserScreen
import com.sicdub.piboom.ui.settings.CredentialsScreen
import com.sicdub.piboom.ui.settings.QuicklinksManagerScreen
import com.sicdub.piboom.ui.settings.SettingsScreen
import com.sicdub.piboom.ui.theme.PiBoomTheme
import com.sicdub.piboom.ui.theme.isEffectiveDarkTheme
import com.sicdub.piboom.web.PiAssetCache
import kotlinx.coroutines.launch

private enum class AppScreen {
    BROWSER,
    SETTINGS,
    BOOKMARKLET_MANAGER,
    QUICKLINKS_MANAGER,
    CREDENTIALS
}

@Composable
fun PiBoomRoot(
    appRepository: AppRepository,
    credentialRepository: CredentialRepository,
    assetCache: PiAssetCache
) {
    val appState by appRepository.state.collectAsStateWithLifecycle()
    val accounts by credentialRepository.accounts.collectAsStateWithLifecycle()
    val cacheMetrics by assetCache.metrics.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()
    val activity = LocalContext.current as? Activity
    val snackbarHostState = remember { SnackbarHostState() }

    var currentScreen by remember { mutableStateOf(AppScreen.BROWSER) }
    var currentBrowserUrl by remember { mutableStateOf(appState.settings.homeUrl) }

    var importerSheetOpen by remember { mutableStateOf(false) }
    var importerInitialRowId by remember { mutableStateOf(appState.settings.activeRowId) }
    var editingBookmarklet by remember { mutableStateOf<Bookmarklet?>(null) }

    PiBoomTheme(
        themeMode = appState.settings.themeMode,
        colorPreset = appState.settings.themeColorPreset
    ) {
        val isDark = isEffectiveDarkTheme(appState.settings.themeMode)

        BackHandler(enabled = currentScreen != AppScreen.BROWSER) {
            currentScreen = when (currentScreen) {
                AppScreen.BOOKMARKLET_MANAGER,
                AppScreen.QUICKLINKS_MANAGER,
                AppScreen.CREDENTIALS -> AppScreen.SETTINGS
                AppScreen.SETTINGS -> AppScreen.BROWSER
                AppScreen.BROWSER -> AppScreen.BROWSER
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            // Keep the WebView browser mounted so opening Settings or Importer never reloads PI
            PiBrowserScreen(
                appState = appState,
                accounts = accounts,
                cacheMetrics = cacheMetrics,
                assetCache = assetCache,
                isDarkTheme = isDark,
                currentUrl = currentBrowserUrl,
                onCurrentUrlChange = { currentBrowserUrl = it },
                snackbarHostState = snackbarHostState,
                onSelectRow = { appRepository.setActiveRow(it) },
                onOpenImport = { rowId ->
                    editingBookmarklet = null
                    importerInitialRowId = rowId
                    importerSheetOpen = true
                },
                onEditBookmarklet = { bm ->
                    editingBookmarklet = bm
                    importerInitialRowId = bm.rowId
                    importerSheetOpen = true
                },
                onSetCurrentAsHome = { url ->
                    val saved = appRepository.setHomeUrl(url)
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (saved) "Startseite aktualisiert: $url" else "Nur ponyisland.net-Seiten können Home sein."
                        )
                    }
                },
                onOpenSettings = { currentScreen = AppScreen.SETTINGS },
                onOpenQuicklinksEditor = { currentScreen = AppScreen.QUICKLINKS_MANAGER },
                onOpenCredentialsSettings = { currentScreen = AppScreen.CREDENTIALS },
                onSelectAccountForFill = { account, runJs ->
                    credentialRepository.markAccountUsed(account.id)
                    appRepository.setActiveAccountId(account.id)
                    runJs(credentialRepository.buildLoginAutofillScript(account))
                },
                onLoadFromSystemCredentialManager = { runJs ->
                    val host = activity ?: return@PiBrowserScreen
                    scope.launch {
                        credentialRepository.fetchFromAndroidCredentialManager(host)
                            .onSuccess { cred ->
                                val saved = credentialRepository.addOrUpdateAccount(
                                    label = cred.username,
                                    username = cred.username,
                                    password = cred.password
                                )
                                appRepository.setActiveAccountId(saved.id)
                                runJs(credentialRepository.buildLoginAutofillScript(saved))
                            }
                            .onFailure { err ->
                                snackbarHostState.showSnackbar(
                                    err.localizedMessage ?: "Kein Eintrag im Android Credential Manager gefunden."
                                )
                            }
                    }
                }
            )

            when (currentScreen) {
                AppScreen.BROWSER -> Unit
                AppScreen.SETTINGS -> {
                    SettingsScreen(
                        appState = appState,
                        savedAccountCount = accounts.size,
                        currentBrowserUrl = currentBrowserUrl,
                        cacheMetrics = cacheMetrics,
                        isDarkTheme = isDark,
                        onBack = { currentScreen = AppScreen.BROWSER },
                        onSetThemeMode = { appRepository.setThemeMode(it) },
                        onSetThemeColorPreset = { appRepository.setThemeColorPreset(it) },
                        onSetAdaptPiDarkBackground = { appRepository.setAdaptPiDarkBackground(it) },
                        onSetCurrentAsHome = { url ->
                            val saved = appRepository.setHomeUrl(url)
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (saved) "Startseite gespeichert." else "Nur ponyisland.net-Seiten erlaubt."
                                )
                            }
                        },
                        onResetHome = {
                            appRepository.resetHomeUrl()
                            scope.launch {
                                snackbarHostState.showSnackbar("Startseite auf PonyIsland Home zurückgesetzt.")
                            }
                        },
                        onOpenBookmarkletManager = { currentScreen = AppScreen.BOOKMARKLET_MANAGER },
                        onOpenBookmarkletImport = {
                            editingBookmarklet = null
                            importerInitialRowId = appState.settings.activeRowId
                            importerSheetOpen = true
                        },
                        onOpenQuicklinksManager = { currentScreen = AppScreen.QUICKLINKS_MANAGER },
                        onOpenCredentialsManager = { currentScreen = AppScreen.CREDENTIALS },
                        onSetPrefetchEnabled = { appRepository.setPrefetchEnabled(it) },
                        onClearCache = {
                            assetCache.clearCache()
                            scope.launch {
                                snackbarHostState.showSnackbar("Asset-Cache geleert.")
                            }
                        }
                    )
                }

                AppScreen.BOOKMARKLET_MANAGER -> {
                    BookmarkletManagerScreen(
                        rows = appState.rows,
                        bookmarklets = appState.bookmarklets,
                        isDarkTheme = isDark,
                        onBack = { currentScreen = AppScreen.SETTINGS },
                        onAddBookmarklet = { rowId ->
                            editingBookmarklet = null
                            importerInitialRowId = rowId
                            importerSheetOpen = true
                        },
                        onEditBookmarklet = { bm ->
                            editingBookmarklet = bm
                            importerInitialRowId = bm.rowId
                            importerSheetOpen = true
                        },
                        onDeleteBookmarklet = { appRepository.deleteBookmarklet(it) },
                        onMoveBookmarkletWithinRow = { id, delta ->
                            appRepository.moveBookmarkletWithinRow(id, delta)
                        },
                        onMoveBookmarkletToRow = { id, targetRow ->
                            appRepository.moveBookmarkletToRow(id, targetRow)
                        },
                        onAddRow = { appRepository.addRow(it) },
                        onRenameRow = { id, name -> appRepository.renameRow(id, name) },
                        onMoveRow = { id, delta -> appRepository.moveRow(id, delta) },
                        onDeleteRow = { appRepository.deleteRow(it) }
                    )
                }

                AppScreen.QUICKLINKS_MANAGER -> {
                    QuicklinksManagerScreen(
                        quicklinks = appState.quicklinks,
                        onBack = { currentScreen = AppScreen.SETTINGS },
                        onSaveQuicklink = { id, label, url, iconKey ->
                            appRepository.addOrUpdateQuicklink(id, label, url, iconKey)
                        },
                        onDeleteQuicklink = { appRepository.deleteQuicklink(it) },
                        onMoveQuicklink = { id, delta -> appRepository.moveQuicklink(id, delta) }
                    )
                }

                AppScreen.CREDENTIALS -> {
                    CredentialsScreen(
                        accounts = accounts,
                        onBack = { currentScreen = AppScreen.SETTINGS },
                        onSaveAccount = { id, label, username, password, syncToSystem ->
                            scope.launch {
                                if (syncToSystem && activity != null) {
                                    val (saved, result) = credentialRepository.saveWithAndroidCredentialManager(
                                        activity = activity,
                                        id = id,
                                        label = label,
                                        username = username,
                                        password = password
                                    )
                                    appRepository.setActiveAccountId(saved.id)
                                    val msg = when (result) {
                                        CredentialSyncResult.SavedToSystemAndVault ->
                                            "Account lokal & im Android Credential Manager gespeichert."
                                        is CredentialSyncResult.SavedToVaultOnly ->
                                            "Account lokal verschlüsselt gespeichert."
                                    }
                                    snackbarHostState.showSnackbar(msg)
                                } else {
                                    val saved = credentialRepository.addOrUpdateAccount(
                                        id = id,
                                        label = label,
                                        username = username,
                                        password = password
                                    )
                                    appRepository.setActiveAccountId(saved.id)
                                    snackbarHostState.showSnackbar("Account lokal verschlüsselt gespeichert.")
                                }
                            }
                        },
                        onDeleteAccount = { id ->
                            credentialRepository.deleteAccount(id)
                            if (appState.settings.activeAccountId == id) {
                                appRepository.setActiveAccountId(null)
                            }
                        },
                        onImportFromSystemCredentialManager = {
                            val host = activity ?: return@CredentialsScreen
                            scope.launch {
                                credentialRepository.fetchFromAndroidCredentialManager(host)
                                    .onSuccess { cred ->
                                        val saved = credentialRepository.addOrUpdateAccount(
                                            label = cred.username,
                                            username = cred.username,
                                            password = cred.password
                                        )
                                        appRepository.setActiveAccountId(saved.id)
                                        snackbarHostState.showSnackbar("Account „${saved.username}“ importiert.")
                                    }
                                    .onFailure { err ->
                                        snackbarHostState.showSnackbar(
                                            err.localizedMessage ?: "Kein Eintrag aus dem System-Passwortmanager geladen."
                                        )
                                    }
                            }
                        },
                        onClearAll = {
                            credentialRepository.clearAllAccounts()
                            appRepository.setActiveAccountId(null)
                            scope.launch {
                                snackbarHostState.showSnackbar("Alle gespeicherten Accounts entfernt.")
                            }
                        }
                    )
                }
            }
        }

        if (importerSheetOpen) {
            val rowCounts = remember(appState.bookmarklets, appState.rows) {
                appState.rows.associate { row ->
                    row.id to appState.bookmarklets.count { it.rowId == row.id }
                }
            }
            BookmarkletImporterSheet(
                rows = appState.rows,
                rowCounts = rowCounts,
                initialRowId = importerInitialRowId,
                editingBookmarklet = editingBookmarklet,
                isDarkTheme = isDark,
                onDismiss = {
                    importerSheetOpen = false
                    editingBookmarklet = null
                },
                onSave = { existingId, name, rawCode, iconKey, customBadge, colorKey, rowId ->
                    appRepository.addOrUpdateBookmarklet(
                        existingId = existingId,
                        name = name,
                        rawCode = rawCode,
                        iconKey = iconKey,
                        customBadgeText = customBadge,
                        colorKey = colorKey,
                        rowId = rowId
                    )
                    appRepository.setActiveRow(rowId)
                    scope.launch {
                        snackbarHostState.showSnackbar("Bookmarklet „$name“ gespeichert.")
                    }
                },
                onDelete = { id ->
                    appRepository.deleteBookmarklet(id)
                    scope.launch {
                        snackbarHostState.showSnackbar("Bookmarklet gelöscht.")
                    }
                }
            )
        }
    }
}
