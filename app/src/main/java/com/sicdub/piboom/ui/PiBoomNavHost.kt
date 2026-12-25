package com.sicdub.piboom.ui

import android.Manifest
import android.app.Activity
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.sicdub.piboom.model.BookmarkletPlacement
import com.sicdub.piboom.notifications.DmNotificationManager
import com.sicdub.piboom.ui.bookmarklets.BookmarkletImporterScreen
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
    assetCache: PiAssetCache,
    incomingNavigationUrl: String?,
    onConsumeIncomingNavigation: () -> Unit
) {
    val appState by appRepository.state.collectAsStateWithLifecycle()
    val accounts by credentialRepository.accounts.collectAsStateWithLifecycle()
    val cacheMetrics by assetCache.metrics.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val activity = context as? Activity
    val snackbarHostState = remember { SnackbarHostState() }

    var currentScreen by remember { mutableStateOf(AppScreen.BROWSER) }
    var currentBrowserUrl by remember { mutableStateOf(appState.settings.homeUrl) }
    var pendingBrowserNavUrl by remember { mutableStateOf<String?>(null) }

    var importerSheetOpen by remember { mutableStateOf(false) }
    var importerInitialPlacement by remember { mutableStateOf(BookmarkletPlacement.BOTTOM_BAR) }
    var editingBookmarklet by remember { mutableStateOf<Bookmarklet?>(null) }

    LaunchedEffect(incomingNavigationUrl) {
        if (!incomingNavigationUrl.isNullOrBlank()) {
            currentScreen = AppScreen.BROWSER
            pendingBrowserNavUrl = incomingNavigationUrl
            onConsumeIncomingNavigation()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            appRepository.setDmNotificationsEnabled(true)
            DmNotificationManager.syncSchedule(
                context = context,
                enabled = true,
                intervalMinutes = appState.settings.dmCheckIntervalMinutes
            )
            scope.launch {
                snackbarHostState.showSnackbar("DM-Benachrichtigungen aktiviert.")
            }
        } else {
            appRepository.setDmNotificationsEnabled(false)
            DmNotificationManager.syncSchedule(context, false, appState.settings.dmCheckIntervalMinutes)
            scope.launch {
                snackbarHostState.showSnackbar("Benachrichtigungs-Berechtigung wurde nicht erteilt.")
            }
        }
    }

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
                pendingNavigationUrl = pendingBrowserNavUrl,
                onConsumePendingNavigation = { pendingBrowserNavUrl = null },
                onCurrentUrlChange = { currentBrowserUrl = it },
                snackbarHostState = snackbarHostState,
                onMoveBookmarklet = { id, targetPlacement, targetIndex ->
                    appRepository.moveBookmarklet(id, targetPlacement, targetIndex)
                },
                onOpenImport = { placement ->
                    editingBookmarklet = null
                    importerInitialPlacement = placement
                    importerSheetOpen = true
                },
                onEditBookmarklet = { bm ->
                    editingBookmarklet = bm
                    importerInitialPlacement = bm.placement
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
                onSaveCapturedWebLogin = { username, password ->
                    scope.launch {
                        val host = activity
                        if (host != null) {
                            val (saved, result) = credentialRepository.saveWithAndroidCredentialManager(
                                activity = host,
                                label = username,
                                username = username,
                                password = password
                            )
                            appRepository.setActiveAccountId(saved.id)
                            val msg = when (result) {
                                CredentialSyncResult.SavedToSystemAndVault ->
                                    "Login „$username“ lokal & im Android Credential Manager gespeichert."
                                is CredentialSyncResult.SavedToVaultOnly ->
                                    "Login „$username“ sicher lokal gespeichert."
                            }
                            snackbarHostState.showSnackbar(msg)
                        } else {
                            val saved = credentialRepository.addOrUpdateAccount(
                                label = username,
                                username = username,
                                password = password
                            )
                            appRepository.setActiveAccountId(saved.id)
                            snackbarHostState.showSnackbar("Login „$username“ sicher lokal gespeichert.")
                        }
                    }
                },
                onUnreadCountObserved = { unread ->
                    val prev = appState.settings.lastNotifiedUnreadCount
                    if (appState.settings.dmNotificationsEnabled && unread > prev) {
                        val label = accounts.find { it.id == appState.settings.activeAccountId }?.label
                        DmNotificationManager.showDmNotification(
                            context = context,
                            accountLabel = label,
                            unreadCount = unread
                        )
                    }
                    if (unread != prev) {
                        appRepository.setLastNotifiedUnreadCount(unread)
                    }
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
                            importerInitialPlacement = BookmarkletPlacement.BOTTOM_BAR
                            importerSheetOpen = true
                        },
                        onSetShowBookmarkletLabels = { appRepository.setShowBookmarkletLabels(it) },
                        onOpenQuicklinksManager = { currentScreen = AppScreen.QUICKLINKS_MANAGER },
                        onOpenCredentialsManager = { currentScreen = AppScreen.CREDENTIALS },
                        onToggleDmNotifications = { enable ->
                            if (enable) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !DmNotificationManager.hasNotificationPermission(context)
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    appRepository.setDmNotificationsEnabled(true)
                                    DmNotificationManager.syncSchedule(
                                        context = context,
                                        enabled = true,
                                        intervalMinutes = appState.settings.dmCheckIntervalMinutes
                                    )
                                }
                            } else {
                                appRepository.setDmNotificationsEnabled(false)
                                DmNotificationManager.syncSchedule(
                                    context = context,
                                    enabled = false,
                                    intervalMinutes = appState.settings.dmCheckIntervalMinutes
                                )
                            }
                        },
                        onSetDmIntervalMinutes = { mins ->
                            appRepository.setDmCheckIntervalMinutes(mins)
                            if (appState.settings.dmNotificationsEnabled) {
                                DmNotificationManager.syncSchedule(context, true, mins)
                            }
                        },
                        onSendTestNotification = {
                            val label = accounts.find { it.id == appState.settings.activeAccountId }?.label
                            DmNotificationManager.showDmNotification(
                                context = context,
                                accountLabel = label,
                                unreadCount = 1,
                                isTest = true
                            )
                        },
                        onSetPrefetchEnabled = { appRepository.setPrefetchEnabled(it) },
                        onClearCache = {
                            assetCache.clearCache()
                            scope.launch {
                                snackbarHostState.showSnackbar("RAM- & Disk-Cache geleert.")
                            }
                        }
                    )
                }

                AppScreen.BOOKMARKLET_MANAGER -> {
                    BookmarkletManagerScreen(
                        bottomBookmarklets = appState.bottomBarBookmarklets,
                        sidebarBookmarklets = appState.sidebarBookmarklets,
                        isDarkTheme = isDark,
                        onBack = { currentScreen = AppScreen.SETTINGS },
                        onAddBookmarklet = { placement ->
                            editingBookmarklet = null
                            importerInitialPlacement = placement
                            importerSheetOpen = true
                        },
                        onEditBookmarklet = { bm ->
                            editingBookmarklet = bm
                            importerInitialPlacement = bm.placement
                            importerSheetOpen = true
                        },
                        onDeleteBookmarklet = { appRepository.deleteBookmarklet(it) },
                        onMoveWithinPlacement = { id, delta ->
                            appRepository.moveBookmarkletWithinPlacement(id, delta)
                        },
                        onSwapPlacement = { bm ->
                            val target = if (bm.placement == BookmarkletPlacement.BOTTOM_BAR) {
                                BookmarkletPlacement.SIDEBAR
                            } else {
                                BookmarkletPlacement.BOTTOM_BAR
                            }
                            val targetIdx = if (target == BookmarkletPlacement.BOTTOM_BAR) {
                                appState.bottomBarBookmarklets.size
                            } else {
                                0
                            }
                            appRepository.moveBookmarklet(bm.id, target, targetIdx)
                        },
                        onExportBackupJson = {
                            val exported = appRepository.exportBookmarkletsJson()
                            scope.launch {
                                snackbarHostState.showSnackbar("Bookmarklet-Backup in Zwischenablage kopiert.")
                            }
                            exported
                        },
                        onImportBackupJson = { raw ->
                            appRepository.importBookmarkletsJson(raw)
                                .onSuccess { added ->
                                    scope.launch {
                                        snackbarHostState.showSnackbar("$added Bookmarklet(s) aus Backup importiert.")
                                    }
                                }
                                .onFailure { err ->
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            "Backup ungültig: ${err.localizedMessage ?: "JSON prüfen"}"
                                        )
                                    }
                                }
                        }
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
            BookmarkletImporterScreen(
                bottomBarCount = appState.bottomBarBookmarklets.size,
                initialPlacement = importerInitialPlacement,
                editingBookmarklet = editingBookmarklet,
                showBookmarkletLabels = appState.settings.showBookmarkletLabels,
                isDarkTheme = isDark,
                onDismiss = {
                    importerSheetOpen = false
                    editingBookmarklet = null
                },
                onSave = { existingId, name, rawCode, iconKey, customBadge, colorKey, customColorHex, placement ->
                    appRepository.addOrUpdateBookmarklet(
                        existingId = existingId,
                        name = name,
                        rawCode = rawCode,
                        iconKey = iconKey,
                        customBadgeText = customBadge,
                        colorKey = colorKey,
                        customColorHex = customColorHex,
                        placement = placement
                    )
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
