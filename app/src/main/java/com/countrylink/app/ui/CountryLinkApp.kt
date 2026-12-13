package com.countrylink.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.countrylink.app.ui.auth.LoginScreen
import com.countrylink.app.ui.auth.SessionViewModel
import com.countrylink.app.ui.chat.ChatScreen
import com.countrylink.app.ui.conversations.ConversationListScreen
import com.countrylink.app.ui.navigation.Routes

@Composable
fun CountryLinkApp(sessionViewModel: SessionViewModel = hiltViewModel()) {
    val session by sessionViewModel.state.collectAsState()

    when (val current = session) {
        is SessionViewModel.State.Loading -> SplashScreen()
        else -> key(current is SessionViewModel.State.LoggedIn) {
            val navController = rememberNavController()
            val startDestination = if (current is SessionViewModel.State.LoggedIn) {
                Routes.CONVERSATIONS
            } else {
                Routes.LOGIN
            }

            NavHost(navController = navController, startDestination = startDestination) {
                composable(Routes.LOGIN) {
                    LoginScreen(onLoggedIn = sessionViewModel::onLoggedIn)
                }
                composable(Routes.CONVERSATIONS) {
                    ConversationListScreen(
                        onOpenConversation = { conversation ->
                            navController.navigate(
                                Routes.chat(
                                    conversationId = conversation.id,
                                    name = conversation.customerName,
                                    phone = conversation.phone
                                )
                            )
                        },
                        onLogout = sessionViewModel::logout,
                        onSessionExpired = sessionViewModel::onSessionExpired
                    )
                }
                composable(
                    route = Routes.CHAT,
                    arguments = listOf(
                        navArgument("conversationId") { type = NavType.LongType },
                        navArgument("name") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                        navArgument("phone") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        }
                    )
                ) {
                    ChatScreen(
                        onBack = { navController.popBackStack() },
                        onSessionExpired = sessionViewModel::onSessionExpired
                    )
                }
            }
        }
    }
}

@Composable
private fun SplashScreen() {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    }
}
