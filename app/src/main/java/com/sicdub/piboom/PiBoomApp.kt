package com.sicdub.piboom

import android.app.Application
import com.sicdub.piboom.data.AppRepository
import com.sicdub.piboom.data.CredentialRepository
import com.sicdub.piboom.notifications.DmNotificationManager
import com.sicdub.piboom.web.PiAssetCache

class PiBoomApp : Application() {
    lateinit var appRepository: AppRepository
        private set
    lateinit var credentialRepository: CredentialRepository
        private set
    lateinit var assetCache: PiAssetCache
        private set

    override fun onCreate() {
        super.onCreate()
        appRepository = AppRepository(this)
        credentialRepository = CredentialRepository(this)
        assetCache = PiAssetCache(this)

        DmNotificationManager.ensureChannel(this)
        val settings = appRepository.state.value.settings
        DmNotificationManager.syncSchedule(
            context = this,
            enabled = settings.dmNotificationsEnabled,
            intervalMinutes = settings.dmCheckIntervalMinutes
        )
        if (settings.prefetchEnabled) {
            assetCache.warmUpConnection()
        }
    }
}
