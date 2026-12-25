package com.sicdub.piboom

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.sicdub.piboom.notifications.DmNotificationManager
import com.sicdub.piboom.ui.PiBoomRoot

class MainActivity : ComponentActivity() {

    private var incomingNavUrl by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        incomingNavUrl = intent?.getStringExtra(DmNotificationManager.EXTRA_OPEN_URL)

        val app = application as PiBoomApp
        setContent {
            PiBoomRoot(
                appRepository = app.appRepository,
                credentialRepository = app.credentialRepository,
                assetCache = app.assetCache,
                incomingNavigationUrl = incomingNavUrl,
                onConsumeIncomingNavigation = { incomingNavUrl = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val url = intent.getStringExtra(DmNotificationManager.EXTRA_OPEN_URL)
        if (!url.isNullOrBlank()) {
            incomingNavUrl = url
        }
    }
}
