package com.sicdub.piboom.notifications

import android.content.Context
import android.webkit.CookieManager
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.sicdub.piboom.PiBoomApp
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Polite, opt-in background worker (WorkManager, 15-60 min intervals) performing a single read-only
 * check of PonyIsland's header using the existing session cookie so players get notified on new DMs.
 */
class DmCheckWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? PiBoomApp ?: return Result.success()
        val state = app.appRepository.state.value
        val settings = state.settings
        if (!settings.dmNotificationsEnabled) return Result.success()
        if (!DmNotificationManager.hasNotificationPermission(applicationContext)) return Result.success()

        val cookies = runCatching {
            CookieManager.getInstance().getCookie("https://ponyisland.net/")
        }.getOrNull()
        if (cookies.isNullOrBlank()) return Result.success()

        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()

        return runCatching {
            val request = Request.Builder()
                .url("https://ponyisland.net/")
                .get()
                .header("Cookie", cookies)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return Result.retry()
                val html = response.body?.string().orEmpty()
                val unread = DmNotificationManager.parseUnreadCountFromHtml(html) ?: return Result.success()
                val previous = settings.lastNotifiedUnreadCount
                if (unread > previous) {
                    val activeAccountLabel = app.credentialRepository.accounts.value
                        .find { it.id == settings.activeAccountId }
                        ?.label
                    DmNotificationManager.showDmNotification(
                        context = applicationContext,
                        accountLabel = activeAccountLabel,
                        unreadCount = unread
                    )
                }
                if (unread != previous) {
                    app.appRepository.setLastNotifiedUnreadCount(unread)
                }
            }
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }
}
