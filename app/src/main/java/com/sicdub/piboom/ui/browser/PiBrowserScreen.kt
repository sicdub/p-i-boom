package com.sicdub.piboom.ui.browser

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.sicdub.piboom.data.BookmarkletParser
import com.sicdub.piboom.model.Bookmarklet
import com.sicdub.piboom.model.PersistedAppState
import com.sicdub.piboom.model.SavedAccount
import com.sicdub.piboom.web.CacheMetrics
import com.sicdub.piboom.web.PiAssetCache
import com.sicdub.piboom.web.PiDarkModeCss
import com.sicdub.piboom.web.PiUrlPolicy
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PiBrowserScreen(
    appState: PersistedAppState,
    accounts: List<SavedAccount>,
    cacheMetrics: CacheMetrics,
    assetCache: PiAssetCache,
    isDarkTheme: Boolean,
    currentUrl: String,
    onCurrentUrlChange: (String) -> Unit,
    snackbarHostState: SnackbarHostState,
    onSelectRow: (String) -> Unit,
    onOpenImport: (String) -> Unit,
    onEditBookmarklet: (Bookmarklet) -> Unit,
    onSetCurrentAsHome: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenQuicklinksEditor: () -> Unit,
    onOpenCredentialsSettings: () -> Unit,
    onSelectAccountForFill: (SavedAccount, (String) -> Unit) -> Unit,
    onLoadFromSystemCredentialManager: ((String) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val json = remember { Json { ignoreUnknownKeys = true } }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var pageError by remember { mutableStateOf<String?>(null) }
    var quicklinksOpen by remember { mutableStateOf(false) }
    var accountSheetOpen by remember { mutableStateOf(false) }
    var lastExecutedBookmarkletId by remember { mutableStateOf<String?>(null) }

    val activeRowId = appState.settings.activeRowId
    val rowBookmarklets = remember(appState.bookmarklets, activeRowId) {
        appState.bookmarklets
            .filter { it.rowId == activeRowId }
            .sortedBy { it.orderInRow }
    }
    val activeAccount = remember(accounts, appState.settings.activeAccountId) {
        accounts.find { it.id == appState.settings.activeAccountId } ?: accounts.firstOrNull()
    }

    val shouldAdaptDark = isDarkTheme && appState.settings.adaptPiDarkBackground

    LaunchedEffect(shouldAdaptDark, webViewRef) {
        webViewRef?.evaluateJavascript(PiDarkModeCss.buildToggleScript(shouldAdaptDark), null)
    }

    // Preserve Android predictive Back & in-page WebView history
    BackHandler(enabled = quicklinksOpen || (webViewRef?.canGoBack() == true)) {
        when {
            quicklinksOpen -> quicklinksOpen = false
            webViewRef?.canGoBack() == true -> webViewRef?.goBack()
        }
    }

    fun evaluateScriptWithFeedback(script: String, successNotice: String?) {
        val wv = webViewRef ?: return
        wv.evaluateJavascript(script) { raw ->
            val unquoted = raw?.let {
                runCatching { json.decodeFromString<String>(it) }.getOrDefault(it)
            }
            val parsedObj = unquoted?.let { runCatching { json.parseToJsonElement(it).jsonObject }.getOrNull() }
            val ok = parsedObj?.get("ok")?.jsonPrimitive?.booleanOrNull
            val err = parsedObj?.get("error")?.jsonPrimitive?.content
            scope.launch {
                if (ok == false && !err.isNullOrBlank()) {
                    snackbarHostState.showSnackbar("Fehler: $err")
                } else if (!successNotice.isNullOrBlank()) {
                    snackbarHostState.showSnackbar(successNotice)
                }
            }
        }
    }

    fun openExternalInOsBrowser(uri: Uri) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            scope.launch {
                snackbarHostState.showSnackbar("Externer Link konnte nicht geöffnet werden.")
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.statusBarsPadding()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { quicklinksOpen = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.Menu,
                                    contentDescription = "Quicklinks öffnen"
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(start = 12.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = PiUrlPolicy.formatDisplayPath(currentUrl),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (cacheMetrics.hits > 0) {
                                        Text(
                                            text = "${cacheMetrics.hitRatePercent}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(end = 6.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier.clickable { accountSheetOpen = true }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Person,
                                                contentDescription = "Account wechseln",
                                                modifier = Modifier.size(14.dp),
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = activeAccount?.label ?: "Login",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            IconButton(onClick = {
                                pageError = null
                                webViewRef?.reload()
                            }) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "Seite neu laden"
                                )
                            }

                            IconButton(onClick = onOpenSettings) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = "Einstellungen"
                                )
                            }
                        }

                        if (loadProgress in 1..99) {
                            LinearProgressIndicator(
                                progress = { loadProgress / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                            )
                        } else {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                    }
                }
            },
            bottomBar = {
                BookmarkletDock(
                    rows = appState.rows,
                    activeRowId = activeRowId,
                    bookmarkletsInRow = rowBookmarklets,
                    lastExecutedId = lastExecutedBookmarkletId,
                    isDarkTheme = isDarkTheme,
                    onSelectRow = onSelectRow,
                    onRunBookmarklet = { bm ->
                        lastExecutedBookmarkletId = bm.id
                        val wrapped = BookmarkletParser.wrapForWebViewExecution(bm.code)
                        evaluateScriptWithFeedback(wrapped, null)
                        scope.launch {
                            delay(900)
                            if (lastExecutedBookmarkletId == bm.id) {
                                lastExecutedBookmarkletId = null
                            }
                        }
                    },
                    onEditBookmarklet = onEditBookmarklet,
                    onOpenImport = onOpenImport
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            val webView = this
                            CookieManager.getInstance().apply {
                                setAcceptCookie(true)
                                setAcceptThirdPartyCookies(webView, true)
                            }
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                databaseEnabled = true
                                cacheMode = WebSettings.LOAD_DEFAULT
                                useWideViewPort = true
                                loadWithOverviewMode = true
                                builtInZoomControls = true
                                displayZoomControls = false
                                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            }

                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    loadProgress = newProgress
                                }
                            }

                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val uri = request?.url ?: return false
                                    val urlStr = uri.toString()
                                    return if (PiUrlPolicy.isPonyIslandUrl(urlStr)) {
                                        false
                                    } else {
                                        openExternalInOsBrowser(uri)
                                        true
                                    }
                                }

                                override fun shouldInterceptRequest(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): WebResourceResponse? {
                                    val req = request ?: return null
                                    val urlStr = req.url?.toString() ?: return null
                                    if (!assetCache.shouldInterceptAsset(urlStr, req.method ?: "GET")) {
                                        return null
                                    }
                                    return assetCache.interceptAsset(urlStr, req.requestHeaders.orEmpty())
                                }

                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    pageError = null
                                    if (!url.isNullOrBlank() && PiUrlPolicy.isPonyIslandUrl(url)) {
                                        onCurrentUrlChange(url)
                                    }
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    if (!url.isNullOrBlank() && PiUrlPolicy.isPonyIslandUrl(url)) {
                                        onCurrentUrlChange(url)
                                    }
                                    if (shouldAdaptDark) {
                                        view?.evaluateJavascript(PiDarkModeCss.buildToggleScript(true), null)
                                    }
                                    if (appState.settings.prefetchEnabled && view != null) {
                                        view.evaluateJavascript(PiAssetCache.COLLECT_PAGE_IMAGES_JS) { raw ->
                                            val decoded = raw?.let {
                                                runCatching { json.decodeFromString<String>(it) }.getOrNull()
                                            }
                                            val urls = decoded?.let {
                                                runCatching { json.decodeFromString<List<String>>(it) }.getOrNull()
                                            }.orEmpty()
                                            assetCache.prefetchStaticAssets(urls, url)
                                        }
                                    }
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    if (request?.isForMainFrame == true) {
                                        pageError = error?.description?.toString()
                                            ?: "Verbindung zu ponyisland.net fehlgeschlagen."
                                    }
                                }
                            }

                            webViewRef = this
                            loadUrl(currentUrl.ifBlank { appState.settings.homeUrl })
                        }
                    }
                )

                // Offline / Load Error Recovery
                if (pageError != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(28.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "ponyisland.net nicht erreichbar",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = pageError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(18.dp))
                            Button(onClick = {
                                pageError = null
                                webViewRef?.reload()
                            }) {
                                Text("Erneut versuchen")
                            }
                        }
                    }
                }

                // Right-edge Quicklinks swipe handle (avoids system Back gesture zone)
                QuicklinksEdgeSwipeHandle(
                    onOpen = { quicklinksOpen = true },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(bottom = 84.dp)
                )
            }
        }

        // Swipe-accessible Quicklinks Drawer
        QuicklinksDrawerOverlay(
            visible = quicklinksOpen,
            quicklinks = appState.quicklinks,
            homeUrl = appState.settings.homeUrl,
            onDismiss = { quicklinksOpen = false },
            onSelectUrl = { url ->
                pageError = null
                onCurrentUrlChange(url)
                webViewRef?.loadUrl(url)
            },
            onSetCurrentAsHome = { onSetCurrentAsHome(currentUrl) },
            onEditQuicklinks = onOpenQuicklinksEditor
        )

        // Multi-account switcher bottom sheet
        if (accountSheetOpen) {
            AccountSwitcherSheet(
                accounts = accounts,
                activeAccountId = appState.settings.activeAccountId,
                onDismiss = { accountSheetOpen = false },
                onFillAccount = { account ->
                    onSelectAccountForFill(account) { js ->
                        evaluateScriptWithFeedback(js, "Login-Daten für ${account.label} eingefügt.")
                    }
                },
                onLoadFromSystemCredentialManager = {
                    onLoadFromSystemCredentialManager { js ->
                        evaluateScriptWithFeedback(js, "System-Login-Daten eingefügt.")
                    }
                },
                onOpenCredentialsSettings = onOpenCredentialsSettings
            )
        }
    }
}
