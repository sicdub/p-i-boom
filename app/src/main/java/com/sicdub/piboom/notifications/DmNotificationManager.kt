package com.sicdub.piboom.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.sicdub.piboom.MainActivity
import com.sicdub.piboom.R
import com.sicdub.piboom.model.AppSettings
import java.util.concurrent.TimeUnit

object DmNotificationManager {
    const val CHANNEL_ID = "pi_dm_notifications"
    const val WORK_NAME = "piboom_dm_periodic_check"
    const val EXTRA_OPEN_URL = "com.sicdub.piboom.EXTRA_OPEN_URL"
    private const val NOTIFICATION_ID = 4102

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "PonyIsland Nachrichten (DMs)",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Opt-in Benachrichtigungen bei neuen privaten Nachrichten auf ponyisland.net"
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun syncSchedule(context: Context, enabled: Boolean, intervalMinutes: Int) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        if (!enabled) {
            workManager.cancelUniqueWork(WORK_NAME)
            return
        }
        val safeMinutes = intervalMinutes.coerceAtLeast(15).toLong()
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<DmCheckWorker>(safeMinutes, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        workManager.enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun showDmNotification(
        context: Context,
        accountLabel: String?,
        unreadCount: Int,
        isTest: Boolean = false
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_URL, AppSettings.DEFAULT_PI_MESSAGES)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = when {
            isTest -> "PI-BOOM Test-Benachrichtigung"
            !accountLabel.isNullOrBlank() -> "Neue DM für $accountLabel"
            else -> "Neue Nachricht auf PonyIsland"
        }
        val body = when {
            isTest -> "Benachrichtigungen für PonyIsland-DMs sind aktiv. Tippen öffnet Messages."
            unreadCount == 1 -> "Du hast 1 ungelesene Nachricht — tippen zum Öffnen."
            else -> "Du hast $unreadCount ungelesene Nachrichten — tippen zum Öffnen."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    /**
     * Parses unread message counts from PonyIsland HTML headers or navigation links.
     * Returns null when unable to determine (e.g., logged-out page).
     */
    fun parseUnreadCountFromHtml(html: String): Int? {
        if (html.isBlank()) return null
        val patterns = listOf(
            Regex("""class\s*=\s*['"]contact['"][^>]*>\s*<span\s+class\s*=\s*['"]counter['"][^>]*>\s*(\d+)\s*</span>""", RegexOption.IGNORE_CASE),
            Regex("""(?:src=contact&(?:amp;)?sub=messages|src=messages|messages|mail)[^<\n]{0,80}\((\d+)\)""", RegexOption.IGNORE_CASE),
            Regex("""unread[^0-9]{0,20}(\d+)""", RegexOption.IGNORE_CASE),
            Regex("""new\s+messages?[^0-9]{0,16}(\d+)""", RegexOption.IGNORE_CASE)
        )
        for (regex in patterns) {
            val match = regex.find(html)
            val count = match?.groupValues?.getOrNull(1)?.toIntOrNull()
            if (count != null) return count
        }
        return if (
            Regex("""class\s*=\s*['"]logged_in['"]""", RegexOption.IGNORE_CASE).containsMatchIn(html) ||
            html.contains("sub=messages", ignoreCase = true) ||
            html.contains("src=messages", ignoreCase = true) ||
            html.contains("Logout", ignoreCase = true)
        ) {
            0
        } else {
            null
        }
    }

    /**
     * Read-only live DOM check executed on PonyIsland pages when the user has opted into DM notifications.
     * Targets PonyIsland's verified `<span class='contact'><span class='counter'>` badge first.
     */
    const val DETECT_UNREAD_DOM_JS: String = """
        (function() {
          try {
            var counter = document.querySelector('header .contact .counter, #main-nav .contact .counter');
            if (counter) {
              var num = parseInt((counter.textContent || '').replace(/[^\d]/g, ''), 10);
              if (!isNaN(num)) return String(num);
              if (document.querySelector('header.logged_in')) return "0";
            }
            var links = document.querySelectorAll('a[href*="messages"], a[href*="mail"], .unread');
            for (var i = 0; i < links.length; i++) {
              var txt = (links[i].textContent || '').trim();
              var m = txt.match(/\((\d+)\)/) || txt.match(/\b(\d+)\s*(new|unread)\b/i);
              if (m) return String(parseInt(m[1], 10));
            }
            var hasSession = !!document.querySelector('header.logged_in, a[href*="messages"], a[href*="logout"]');
            return hasSession ? "0" : "-1";
          } catch (e) {
            return "-1";
          }
        })();
    """
}
