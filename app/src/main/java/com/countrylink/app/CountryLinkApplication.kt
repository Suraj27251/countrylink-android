package com.countrylink.app

import android.app.Application
import com.countrylink.app.core.logging.RemoteLogTree
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber
import javax.inject.Inject

@HiltAndroidApp
class CountryLinkApplication : Application() {

    @Inject
    lateinit var remoteLogTree: RemoteLogTree

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) Timber.plant(Timber.DebugTree())
        // The remote tree self-gates: it stays idle without a session and stops
        // trying for a cooldown if the backend log endpoint is missing.
        Timber.plant(remoteLogTree)
    }
}
