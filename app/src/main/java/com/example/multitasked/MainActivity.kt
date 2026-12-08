package com.example.multitasked

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.compose.rememberNavController
import com.example.multitasked.data.repository.AuthRepository
import com.example.multitasked.ui.SettingsRepository
import com.example.multitasked.ui.navigation.CrowdTasksNavHost
import com.example.multitasked.ui.navigation.Routes
import com.example.multitasked.ui.theme.AppTheme
import com.example.multitasked.ui.theme.MultiTaskedTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val Authenticating = "authenticating"

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var authRepository: AuthRepository

    @Inject
    lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MultiTaskedApp(
                authRepository = authRepository,
                settingsRepository = settingsRepository
            )
        }
    }
}

@Composable
fun MultiTaskedApp(
    authRepository: AuthRepository,
    settingsRepository: SettingsRepository
) {
    val scope = rememberCoroutineScope()
    val currentTheme by settingsRepository.theme.collectAsState(initial = AppTheme.SYSTEM)

    MultiTaskedTheme(theme = currentTheme) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            val navController = rememberNavController()

            // Remember the flow: creating a new one on every recomposition restarted
            // collection at "Authenticating", which tore down and rebuilt the NavHost
            // and dropped signed-in users back on the login screen.
            val authFlow = remember(authRepository) { authRepository.authStateChanges() }
            val userId by authFlow.collectAsState(initial = Authenticating)

            if (userId == Authenticating) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                // Decide the start screen once; later auth changes navigate instead.
                val startDestination = remember {
                    if (userId != null) Routes.BOARDS else Routes.AUTH
                }

                CrowdTasksNavHost(
                    navController = navController,
                    startDestination = startDestination,
                    currentTheme = currentTheme,
                    onThemeChange = { newTheme: AppTheme ->
                        scope.launch {
                            settingsRepository.setTheme(newTheme)
                        }
                    },
                    onLogout = { authRepository.logout() }
                )

                LaunchedEffect(userId) {
                    if (userId == null && navController.currentDestination?.route != Routes.AUTH) {
                        navController.navigate(Routes.AUTH) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
            }
        }
    }
}
