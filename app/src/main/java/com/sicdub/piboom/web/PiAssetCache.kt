package com.sicdub.piboom.web

import android.content.Context
import android.util.LruCache
import android.webkit.CookieManager
import android.webkit.WebResourceResponse
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.Cache
import okhttp3.CacheControl
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayInputStream
import java.io.File
import java.net.URI
import java.util.Collections
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

data class CacheMetrics(
    val ramHits: Int = 0,
    val diskHits: Int = 0,
    val misses: Int = 0,
    val prefetched: Int = 0,
    val diskSizeBytes: Long = 0L
) {
    val hits: Int get() = ramHits + diskHits
    val hitRatePercent: Int
        get() {
            val total = hits + misses
            return if (total == 0) 0 else ((hits * 100) / total)
        }
}

private data class CachedAsset(
    val bytes: ByteArray,
    val mimeType: String,
    val charset: String?,
    val statusCode: Int,
    val reasonPhrase: String
)

/**
 * Two-tier high-performance asset cache (L1 RAM LruCache + L2 150MB OkHttp disk cache)
 * plus polite read-only image & touch-start preloader for ponyisland.net.
 *
 * - L1 RAM hits return in ~1-3 ms with zero disk I/O.
 * - Strictly read-only static asset GETs — never caches or automates POST/gameplay mutations.
 */
class PiAssetCache(context: Context) {
    private val cacheDir = File(context.applicationContext.cacheDir, "pi_http_cache")
    private val diskCache = Cache(cacheDir, MAX_DISK_CACHE_BYTES)

    private val ramBudgetBytes: Int = run {
        val fifthHeap = (Runtime.getRuntime().maxMemory() / 5L).toInt()
        fifthHeap.coerceIn(16 * 1024 * 1024, 48 * 1024 * 1024)
    }

    private val ramCache = object : LruCache<String, CachedAsset>(ramBudgetBytes) {
        override fun sizeOf(key: String, value: CachedAsset): Int = value.bytes.size
    }

    private val client = OkHttpClient.Builder()
        .cache(diskCache)
        .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .addNetworkInterceptor { chain ->
            val response = chain.proceed(chain.request())
            val url = chain.request().url.toString()
            if (response.isSuccessful && isImmutableOrLongLivedAsset(url)) {
                val maxAge = if (isImmutableVersionedAsset(url)) 31536000 else 86400
                response.newBuilder()
                    .removeHeader("Pragma")
                    .header("Cache-Control", "public, max-age=$maxAge, stale-while-revalidate=604800")
                    .build()
            } else {
                response
            }
        }
        .build()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefetchSemaphore = Semaphore(4)
    private val seenPrefetchUrls = Collections.synchronizedSet(HashSet<String>())
    private val ramHitCounter = AtomicInteger(0)
    private val diskHitCounter = AtomicInteger(0)
    private val missCounter = AtomicInteger(0)
    private val prefetchCounter = AtomicInteger(0)

    private val _metrics = MutableStateFlow(CacheMetrics(diskSizeBytes = currentSizeBytes()))
    val metrics: StateFlow<CacheMetrics> = _metrics.asStateFlow()

    /**
     * Pre-opens TCP + TLS/HTTP2 connection to ponyisland.net on app start.
     */
    fun warmUpConnection() {
        scope.launch {
            runCatching {
                val req = Request.Builder()
                    .url("https://ponyisland.net/")
                    .head()
                    .build()
                client.newCall(req).execute().close()
            }
        }
    }

    fun shouldInterceptAsset(url: String, method: String): Boolean {
        if (!method.equals("GET", ignoreCase = true)) return false
        if (!PiUrlPolicy.isPonyIslandUrl(url)) return false
        return isStaticAssetUrl(url)
    }

    fun interceptAsset(url: String, requestHeaders: Map<String, String>): WebResourceResponse? {
        // L1 RAM lookup (~1-2 ms)
        ramCache.get(url)?.let { cached ->
            ramHitCounter.incrementAndGet()
            publishMetrics()
            return WebResourceResponse(
                cached.mimeType,
                cached.charset,
                cached.statusCode,
                cached.reasonPhrase,
                mapOf("X-PI-Boom-Cache" to "RAM-HIT"),
                ByteArrayInputStream(cached.bytes)
            )
        }

        // L2 Disk + Network via OkHttp
        return runCatching {
            val builder = Request.Builder()
                .url(url)
                .get()
                .cacheControl(
                    CacheControl.Builder()
                        .maxStale(7, TimeUnit.DAYS)
                        .build()
                )

            requestHeaders["User-Agent"]?.let { builder.header("User-Agent", it) }
            requestHeaders["Accept"]?.let { builder.header("Accept", it) }
            requestHeaders["Referer"]?.let { builder.header("Referer", it) }

            val cookies = runCatching { CookieManager.getInstance().getCookie(url) }.getOrNull()
            if (!cookies.isNullOrBlank()) {
                builder.header("Cookie", cookies)
            }

            client.newCall(builder.build()).execute().use { response ->
                val fromDisk = response.cacheResponse != null && response.networkResponse == null
                if (fromDisk) diskHitCounter.incrementAndGet() else missCounter.incrementAndGet()
                publishMetrics()

                if (!response.isSuccessful) return null
                val bodyBytes = response.body?.bytes() ?: return null
                val contentTypeHeader = response.header("Content-Type") ?: guessMimeType(url)
                val mimeType = contentTypeHeader.substringBefore(';').trim()
                val charset = contentTypeHeader.substringAfter("charset=", "").ifBlank { null }
                val reason = response.message.ifBlank { "OK" }

                if (bodyBytes.size <= MAX_SINGLE_RAM_ASSET_BYTES) {
                    ramCache.put(
                        url,
                        CachedAsset(
                            bytes = bodyBytes,
                            mimeType = mimeType,
                            charset = charset,
                            statusCode = response.code,
                            reasonPhrase = reason
                        )
                    )
                }

                val headers = buildMap {
                    put("X-PI-Boom-Cache", if (fromDisk) "DISK-HIT" else "MISS")
                    response.header("Cache-Control")?.let { put("Cache-Control", it) }
                }

                WebResourceResponse(
                    mimeType,
                    charset,
                    response.code,
                    reason,
                    headers,
                    ByteArrayInputStream(bodyBytes)
                )
            }
        }.getOrNull()
    }

    /**
     * High-priority warmup triggered on pointerdown/touchstart (the 100-150ms before click completes)
     * so pony images & linked assets are already hot in L1 RAM when the page renders.
     */
    fun prefetchImageImmediately(url: String, referer: String?) {
        val clean = url.trim()
        if (!PiUrlPolicy.isPonyIslandUrl(clean)) return
        if (!isStaticAssetUrl(clean)) return
        if (ramCache.get(clean) != null) return

        scope.launch {
            fetchIntoRamAndDisk(clean, referer)
        }
    }

    /**
     * Politely warms L1 RAM + L2 Disk for images already referenced on the current PonyIsland page.
     */
    fun prefetchStaticAssets(urls: List<String>, referer: String?) {
        val candidates = urls
            .asSequence()
            .map { it.trim() }
            .filter { PiUrlPolicy.isPonyIslandUrl(it) && isLongLivedImageAsset(it) }
            .filter { ramCache.get(it) == null && seenPrefetchUrls.add(it) }
            .take(MAX_PREFETCH_BATCH)
            .toList()

        if (candidates.isEmpty()) return

        for (assetUrl in candidates) {
            scope.launch {
                prefetchSemaphore.withPermit {
                    fetchIntoRamAndDisk(assetUrl, referer)
                }
            }
        }
    }

    private fun fetchIntoRamAndDisk(assetUrl: String, referer: String?) {
        runCatching {
            val req = Request.Builder()
                .url(assetUrl)
                .get()
                .apply {
                    if (!referer.isNullOrBlank()) header("Referer", referer)
                    runCatching { CookieManager.getInstance().getCookie(assetUrl) }
                        .getOrNull()
                        ?.takeIf { it.isNotBlank() }
                        ?.let { header("Cookie", it) }
                }
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return
                val bytes = resp.body?.bytes() ?: return
                val contentTypeHeader = resp.header("Content-Type") ?: guessMimeType(assetUrl)
                val mimeType = contentTypeHeader.substringBefore(';').trim()
                val charset = contentTypeHeader.substringAfter("charset=", "").ifBlank { null }
                if (bytes.size <= MAX_SINGLE_RAM_ASSET_BYTES) {
                    ramCache.put(
                        assetUrl,
                        CachedAsset(
                            bytes = bytes,
                            mimeType = mimeType,
                            charset = charset,
                            statusCode = resp.code,
                            reasonPhrase = resp.message.ifBlank { "OK" }
                        )
                    )
                }
                prefetchCounter.incrementAndGet()
                publishMetrics()
            }
        }
    }

    fun clearCache() {
        ramCache.evictAll()
        runCatching { diskCache.evictAll() }
        seenPrefetchUrls.clear()
        ramHitCounter.set(0)
        diskHitCounter.set(0)
        missCounter.set(0)
        prefetchCounter.set(0)
        publishMetrics()
    }

    private fun currentSizeBytes(): Long = runCatching { diskCache.size() }.getOrDefault(0L)

    private fun publishMetrics() {
        _metrics.value = CacheMetrics(
            ramHits = ramHitCounter.get(),
            diskHits = diskHitCounter.get(),
            misses = missCounter.get(),
            prefetched = prefetchCounter.get(),
            diskSizeBytes = currentSizeBytes()
        )
    }

    companion object {
        private const val MAX_DISK_CACHE_BYTES = 150L * 1024L * 1024L // 150 MB
        private const val MAX_SINGLE_RAM_ASSET_BYTES = 4 * 1024 * 1024 // 4 MB max per RAM item
        private const val MAX_PREFETCH_BATCH = 36

        private val STATIC_EXTENSIONS = setOf(
            "png", "jpg", "jpeg", "gif", "webp", "svg", "ico",
            "css", "js", "woff", "woff2", "ttf"
        )

        private val IMAGE_EXTENSIONS = setOf("png", "jpg", "jpeg", "gif", "webp", "svg", "ico")

        fun isStaticAssetUrl(url: String): Boolean {
            val path = runCatching { URI(url).path.orEmpty().lowercase() }.getOrDefault("")
            if (path.contains("/img/") ||
                path.contains("/images/") ||
                path.contains("/assets/") ||
                path.contains("/static/") ||
                path.endsWith("/colorize.php")
            ) {
                return true
            }
            val ext = path.substringAfterLast('.', "")
            return ext in STATIC_EXTENSIONS
        }

        fun isImmutableVersionedAsset(url: String): Boolean {
            val lower = url.lowercase()
            return lower.contains("modified=") || lower.contains("/static/") || lower.contains("/colorize.php")
        }

        fun isImmutableOrLongLivedAsset(url: String): Boolean =
            isImmutableVersionedAsset(url) || isLongLivedImageAsset(url)

        fun isLongLivedImageAsset(url: String): Boolean {
            val path = runCatching { URI(url).path.orEmpty().lowercase() }.getOrDefault("")
            if (path.contains("/img/pony") || path.contains("/img/breed") || path.contains("/img/")) return true
            val ext = path.substringAfterLast('.', "")
            return ext in IMAGE_EXTENSIONS
        }

        private fun guessMimeType(url: String): String {
            val path = runCatching { URI(url).path.orEmpty().lowercase() }.getOrDefault("")
            return when (path.substringAfterLast('.', "")) {
                "png" -> "image/png"
                "jpg", "jpeg" -> "image/jpeg"
                "gif" -> "image/gif"
                "webp" -> "image/webp"
                "svg" -> "image/svg+xml"
                "ico" -> "image/x-icon"
                "css" -> "text/css"
                "js" -> "application/javascript"
                "woff2" -> "font/woff2"
                "woff" -> "font/woff"
                else -> "application/octet-stream"
            }
        }

        /**
         * Read-only DOM scan returning image URLs (and linked full-size pony image URLs) on the current page.
         */
        const val COLLECT_PAGE_IMAGES_JS: String = """
            (function() {
              try {
                var seen = {};
                var urls = [];
                function add(u) {
                  if (!u || seen[u] || u.indexOf('ponyisland.net') === -1 || urls.length >= 36) return;
                  seen[u] = true;
                  urls.push(u);
                }
                var imgs = document.querySelectorAll('img[src], img[data-src]');
                for (var i = 0; i < imgs.length; i++) {
                  var src = imgs[i].currentSrc || imgs[i].getAttribute('src') || imgs[i].getAttribute('data-src');
                  if (src) {
                    try { add(new URL(src, location.href).href); } catch (e) {}
                    if (src.indexOf('/img/pony/') !== -1 && src.indexOf('size=') !== -1) {
                      try {
                        var full = new URL(src, location.href);
                        full.searchParams.set('size', '400');
                        add(full.href);
                      } catch (e) {}
                    }
                  }
                }
                return JSON.stringify(urls);
              } catch (e) {
                return "[]";
              }
            })();
        """

        /**
         * Passive SPA MutationObserver on #src + pointerdown/touchstart listener:
         * - Whenever PonyIsland swaps new content into #src (Pony Market, Stables, Newborns, Auctions, Back),
         *   automatically warms visible pony images AND their size=400 full profile portraits into L1 RAM.
         * - On pointerdown/touchstart on any clickable pony or link, warms assets immediately during the tap.
         * Strictly read-only static image GETs — never triggers POSTs or game mutations.
         */
        const val INSTALL_TOUCH_PRELOADER_JS: String = """
            (function() {
              if (window.__piBoomPreloadInstalled) return;
              window.__piBoomPreloadInstalled = true;
              var sent = {};
              function pushAsset(rawUrl) {
                if (!rawUrl || !window.PiBoomPreload) return;
                try {
                  var u = new URL(rawUrl, location.href);
                  if (u.hostname.indexOf('ponyisland.net') === -1) return;
                  var href = u.href;
                  if (!sent[href]) {
                    sent[href] = true;
                    window.PiBoomPreload.onTouchAsset(href);
                  }
                  if (u.pathname.indexOf('/img/pony/') !== -1) {
                    u.searchParams.set('size', '400');
                    var bigHref = u.href;
                    if (!sent[bigHref]) {
                      sent[bigHref] = true;
                      window.PiBoomPreload.onTouchAsset(bigHref);
                    }
                  }
                } catch (e) {}
              }
              function scanVisibleAssets(root) {
                if (!root || !root.querySelectorAll) return;
                var imgs = root.querySelectorAll('img[src], img[data-src]');
                var count = 0;
                for (var i = 0; i < imgs.length && count < 40; i++) {
                  var src = imgs[i].currentSrc || imgs[i].getAttribute('src') || imgs[i].getAttribute('data-src');
                  if (src && (src.indexOf('/img/') !== -1 || src.indexOf('/static/') !== -1)) {
                    pushAsset(src);
                    count++;
                  }
                }
              }
              var scanTimer = null;
              function scheduleScan() {
                if (scanTimer) clearTimeout(scanTimer);
                scanTimer = setTimeout(function() {
                  scanVisibleAssets(document.getElementById('src') || document.body);
                }, 120);
              }
              var srcEl = document.getElementById('src') || document.getElementById('content') || document.body;
              if (srcEl && window.MutationObserver) {
                var obs = new MutationObserver(scheduleScan);
                obs.observe(srcEl, { childList: true, subtree: true });
              }
              window.addEventListener('hashchange', scheduleScan, { passive: true });
              scheduleScan();

              function warmFromTarget(target) {
                if (!target || !window.PiBoomPreload) return;
                var img = target.closest ? target.closest('img') : null;
                if (img) pushAsset(img.currentSrc || img.src);
                var link = target.closest ? target.closest('a[href]') : null;
                if (link) {
                  if (link.href) pushAsset(link.href);
                  var nestedImg = link.querySelector('img');
                  if (nestedImg) pushAsset(nestedImg.currentSrc || nestedImg.src);
                }
              }
              document.addEventListener('pointerdown', function(ev) { warmFromTarget(ev.target); }, { passive: true, capture: true });
              document.addEventListener('touchstart', function(ev) { warmFromTarget(ev.target); }, { passive: true, capture: true });
            })();
        """
    }
}
