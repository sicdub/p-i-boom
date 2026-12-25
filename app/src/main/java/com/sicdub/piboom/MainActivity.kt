package com.sicdub.piboom

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.sicdub.piboom.ui.PiBoomRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as PiBoomApp
        setContent {
            PiBoomRoot(
                appRepository = app.appRepository,
                credentialRepository = app.credentialRepository,
                assetCache = app.assetCache
            )
        }
    }
}
