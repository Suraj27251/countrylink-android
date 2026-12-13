package com.countrylink.app.push

import com.countrylink.app.core.datastore.JwtTokenStore
import com.countrylink.app.data.repository.AuthRepository
import com.google.firebase.messaging.FirebaseMessagingService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class CountryLinkMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var tokenStore: JwtTokenStore

    @Inject
    lateinit var authRepository: AuthRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        scope.launch {
            tokenStore.savePushToken(token)
            authRepository.registerPushTokenIfAvailable()
        }
    }
}
