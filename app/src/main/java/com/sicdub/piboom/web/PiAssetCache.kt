package com.sicdub.piboom.web

import android.content.Context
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
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayInputStream
import java.io.File
import java.net.URI
import java.util.Collections
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

data class CacheMetrics(
    val hits: Int = 0,
    val misses: Int = 0,
    val prefetched: Int = 0,
    val diskSizeBytes: Long = 0L
) {
    val hitRatePercent: Int
        get() {
            val total = hits + misses
            return if (total == 0) 0 else ((hits * 100) / total)
        }
}

/**
 * High-performance disk-backed asset cache and polite read-only preloader for ponyisland.net.
 * Caches ONLY static images, stylesheets, fonts, and immutable scripts on GET requests so
 * international players experience low latency while never caching authenticated POSTs or mutating gameplay.
 */
class PiAssetCache(context: Context) {
    private val cacheDir = File(context.applicationContext.cacheDir, "pi_http_cache")
    private val diskCache = Cache(cacheDir, MAX_CACHE_BYTES)

    private val client = OkHttpClient.Builder()
        .cache(diskCache)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .addNetworkInterceptor { chain ->
            val response = chain.proceed(chain.request())
            val url = chain.request().url.toString()
            if (response.isSuccessful && isLongLivedImageAsset(url)) {
                response.newBuilder()
                    .removeHeader("Pragma")
                    .header("Cache-Control", "public, max-age=86400, stale-while-revalidate=604800")
                    .build()
            } else {
                response
            }
        }
        .build()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefetchSemaphore = Semaphore(3)
    private val seenPrefetchUrls = Collections.synchronizedSet(HashSet<String>())
    private val hitCounter = AtomicInteger(0)
    private val missCounter = AtomicInteger(0)
    private val prefetchCounter = AtomicInteger(0)

    private val _metrics = MutableStateFlow(CacheMetrics(diskSizeBytes = currentSizeBytes()))
    val metrics: StateFlow<CacheMetrics> = _metrics.asStateFlow()

    fun shouldInterceptAsset(url: String, method: String): Boolean {
        if (!method.equals("GET", ignoreCase = true)) return false
        if (!PiUrlPolicy.isPonyIslandUrl(url)) return false
        return isStaticAssetUrl(url)
    }

    fun interceptAsset(url: String, requestHeaders: Map<String, String>): WebResourceResponse? {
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
                val fromCache = response.cacheResponse != null && response.networkResponse == null
                if (fromCache) hitCounter.incrementAndGet() else missCounter.incrementAndGet()
                publishMetrics()

                if (!response.isSuccessful) return null
                val bodyBytes = response.body?.bytes() ?: return null
                val contentTypeHeader = response.header("Content-Type") ?: guessMimeType(url)
                val mimeType = contentTypeHeader.substringBefore(';').trim()
                val charset = contentTypeHeader.substringAfter("charset=", "").ifBlank { null }

                val headers = buildMap {
                    put("X-PI-Boom-Cache", if (fromCache) "HIT" else "MISS")
                    response.header("Cache-Control")?.let { put("Cache-Control", it) }
                }

                WebResourceResponse(
                    mimeType,
                    charset,
                    response.code,
                    response.message.ifBlank { "OK" },
                    headers,
                    ByteArrayInputStream(bodyBytes)
                )
            }
        }.getOrNull()
    }

    /**
     * Politely warms the disk cache for visible/upcoming pony images already referenced on the page.
     * Strictly read-only static image GETs — never clicks or automates game actions.
     */
    fun prefetchStaticAssets(urls: List<String>, referer: String?) {
        val candidates = urls
            .asSequence()
            .map { it.trim() }
            .filter { PiUrlPolicy.isPonyIslandUrl(it) && isLongLivedImageAsset(it) }
            .filter { seenPrefetchUrls.add(it) }
            .take(MAX_PREFETCH_BATCH)
            .toList()

        if (candidates.isEmpty()) return

        for (assetUrl in candidates) {
            scope.launch {
                prefetchSemaphore.withPermit {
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
                            resp.body?.bytes()
                            if (resp.isSuccessful) {
                                prefetchCounter.incrementAndGet()
                                publishMetrics()
                            }
                        }
                    }
                }
            }
        }
    }

    fun clearCache() {
        runCatching { diskCache.evictAll() }
        seenPrefetchUrls.clear()
        hitCounter.set(0)
        missCounter.set(0)
        prefetchCounter.set(0)
        publishMetrics()
    }

    private fun currentSizeBytes(): Long = runCatching { diskCache.size() }.getOrDefault(0L)

    private fun publishMetrics() {
        _metrics.value = CacheMetrics(
            hits = hitCounter.get(),
            misses = missCounter.get(),
            prefetched = prefetchCounter.get(),
            diskSizeBytes = currentSizeBytes()
        )
    }

    companion object {
        private const val MAX_CACHE_BYTES = 120L * 1024L * 1024L // 120 MB
        private const val MAX_PREFETCH_BATCH = 24

        private val STATIC_EXTENSIONS = setOf(
            "png", "jpg", "jpeg", "gif", "webp", "svg", "ico",
            "css", "js", "woff", "woff2", "ttf"
        )

        private val IMAGE_EXTENSIONS = setOf("png", "jpg", "jpeg", "gif", "webp", "svg", "ico")

        fun isStaticAssetUrl(url: String): Boolean {
            val path = runCatching { URI(url).path.orEmpty().lowercase() }.getOrDefault("")
            if (path.contains("/img/") || path.contains("/images/") || path.contains("/assets/")) {
                return true
            }
            val ext = path.substringAfterLast('.', "")
            return ext in STATIC_EXTENSIONS
        }

        fun isLongLivedImageAsset(url: String): Boolean {
            val path = runCatching { URI(url).path.orEmpty().lowercase() }.getOrDefault("")
            if (path.contains("/img/pony") || path.contains("/img/")) return true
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
         * Read-only DOM scan returning image URLs on the current PonyIsland page for polite preloading.
         */
        const val COLLECT_PAGE_IMAGES_JS: String = """
            (function() {
              try {
                var urls = [];
                var imgs = document.querySelectorAll('img[src]');
                for (var i = 0; i < imgs.length && urls.length < 30; i++) {
                  var src = imgs[i].currentSrc || imgs[i].src;
                  if (src && src.indexOf('ponyisland.net') !== -1) {
                    urls.push(src);
                  }
                }
                return JSON.stringify(urls);
              } catch (e) {
                return "[]";
              }
            })();
        """
    }
}
