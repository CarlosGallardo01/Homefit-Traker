package com.carlos.homefittraker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.ui.graphics.Color
import com.carlos.homefittraker.ui.chatbot.ChatBotBottomSheet
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.carlos.homefittraker.ui.components.AnimatedPillBottomBar
import com.carlos.homefittraker.ui.components.NavTab
import com.carlos.homefittraker.ui.screens.AjustesScreen
import com.carlos.homefittraker.ui.screens.DescubreScreen
import com.carlos.homefittraker.ui.screens.EjerciciosScreen
import com.carlos.homefittraker.ui.screens.InformeScreen
import com.carlos.homefittraker.ui.theme.HomeFitTheme
import com.carlos.homefittraker.data.AuthManager
import com.carlos.homefittraker.data.WorkoutHistoryStore
import com.carlos.homefittraker.ui.screens.LoginScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var isDarkTheme by remember { mutableStateOf(false) }
            HomeFitTheme(darkTheme = isDarkTheme) {
                var authStateResolved by remember { mutableStateOf(false) }
                var isAuthenticatedAndReady by remember { mutableStateOf(false) }

                LaunchedEffect(Unit) {
                    val user = AuthManager.getCurrentUser()
                    if (user != null) {
                        val profile = AuthManager.getUserProfile(user.uid)
                        if (profile != null) {
                            isAuthenticatedAndReady = true
                        }
                    }
                    authStateResolved = true
                }

                LaunchedEffect(isAuthenticatedAndReady) {
                    if (isAuthenticatedAndReady) {
                        AuthManager.getCurrentUser()?.uid?.let { uid ->
                            WorkoutHistoryStore.listenToHistory(uid)
                        }
                    } else {
                        WorkoutHistoryStore.clear()
                    }
                }

                if (!authStateResolved) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                } else if (!isAuthenticatedAndReady) {
                    LoginScreen(
                        onLoginSuccess = { isAuthenticatedAndReady = true }
                    )
                } else {
                    MainAppContainer(
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = { isDarkTheme = !isDarkTheme },
                        onLogout = {
                            AuthManager.logout()
                            isAuthenticatedAndReady = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun MainAppContainer(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onLogout: () -> Unit
) {
    var currentTab by remember { mutableStateOf(NavTab.Ejercicios) }
    var hideBottomBar by remember { mutableStateOf(false) } // Estado para controlar visibilidad de barra inferior
    var showChatBot by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (!hideBottomBar) {
                AnimatedPillBottomBar(
                    currentTab = currentTab,
                    onTabSelected = { currentTab = it }
                )
            }
        },
        floatingActionButton = {
            if (!hideBottomBar) {
                FloatingActionButton(
                    onClick = { showChatBot = true },
                    shape = CircleShape,
                    containerColor = Color.Black,
                    contentColor = Color.White
                ) {
                    Icon(imageVector = Icons.Default.Chat, contentDescription = "Chatbot")
                }
            }
        }
    ) { innerPadding ->
        // Si hideBottomBar es true, el innerPadding de abajo no lo aplicamos para poder usar pantalla completa.
        val modifier = if (hideBottomBar) {
            Modifier.fillMaxSize()
        } else {
            Modifier.padding(innerPadding).fillMaxSize()
        }
        
        Box(modifier = modifier) {
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = {
                    fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(220))
                },
                label = "ScreenTransition"
            ) { tab ->
                when (tab) {
                    NavTab.Ejercicios -> EjerciciosScreen(isDarkTheme, onToggleTheme, onHideBottomBar = { hideBottomBar = it })
                    NavTab.Descubre -> DescubreScreen()
                    NavTab.Informe -> InformeScreen()
                    NavTab.Ajustes -> AjustesScreen(
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = onToggleTheme,
                        onLogout = onLogout,
                        onHideBottomBar = { hideBottomBar = it }
                    )
                }
            }
        }

        if (showChatBot) {
            ChatBotBottomSheet(
                onDismiss = { showChatBot = false }
            )
        }
    }
}