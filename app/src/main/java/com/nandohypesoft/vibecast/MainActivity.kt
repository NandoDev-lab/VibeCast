package com.nandohypesoft.vibecast

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.nandohypesoft.vibecast.ui.MainScreen
import com.nandohypesoft.vibecast.ui.MainViewModel
import com.nandohypesoft.vibecast.ui.SettingsScreen
import com.nandohypesoft.vibecast.ui.MissionScreen
import com.nandohypesoft.vibecast.ui.LoginScreen
import com.nandohypesoft.vibecast.ui.SplashScreen
import com.nandohypesoft.vibecast.ui.AdManager
import com.nandohypesoft.vibecast.ui.theme.VibeCastTheme
import com.google.android.gms.ads.MobileAds

class MainActivity : ComponentActivity() {
    private fun showInterstitialIfNeeded(viewModel: MainViewModel, onNavigate: () -> Unit) {
        if (viewModel.isAdmin.value) {
            onNavigate()
            return
        }

        if (AdManager.isAdReady) {
            AdManager.showInterstitial(this) {
                onNavigate()
            }
        } else {
            val progressDialog = android.app.AlertDialog.Builder(this)
                .setView(android.widget.ProgressBar(this).apply { 
                    setPadding(32, 32, 32, 32) 
                })
                .setTitle("Carregando anúncio...")
                .setCancelable(false)
                .create()
            progressDialog.show()

            AdManager.loadInterstitial(this)

            val handler = android.os.Handler(mainLooper)
            val startTime = System.currentTimeMillis()

            val checkRunnable = object : Runnable {
                override fun run() {
                    if (AdManager.isAdReady) {
                        try { progressDialog.dismiss() } catch (e: Exception) {}
                        AdManager.showInterstitial(this@MainActivity) {
                            onNavigate()
                        }
                    } else if (System.currentTimeMillis() - startTime > 10000L) {
                        try { progressDialog.dismiss() } catch (e: Exception) {}
                        onNavigate()
                    } else {
                        handler.postDelayed(this, 500)
                    }
                }
            }
            handler.post(checkRunnable)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        
        // Inicializar Mobile Ads SDK e pré-carregar intersticial
        MobileAds.initialize(this) {}
        AdManager.loadInterstitial(this)
        
        requestPermissions()
        
        enableEdgeToEdge()
        setContent {
            VibeCastTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    val navController = rememberNavController()
                    val viewModel: MainViewModel = viewModel()
                    
                    NavHost(navController = navController, startDestination = "splash") {
                        composable("splash") {
                            SplashScreen(
                                onTimeout = { 
                                    showInterstitialIfNeeded(viewModel) {
                                        // Verifica se o usuário é Pro ou tem tempo Ad-Free
                                        val isAdFree = viewModel.isAdFree.value
                                        if (isAdFree) {
                                            navController.navigate("main") {
                                                popUpTo("splash") { inclusive = true }
                                            }
                                        } else {
                                            navController.navigate("mission") {
                                                popUpTo("splash") { inclusive = true }
                                            }
                                        }
                                    }
                                }
                            )
                        }
                        composable("main") {
                            MainScreen(
                                viewModel = viewModel,
                                onNavigateToSettings = { navController.navigate("settings") },
                                onNavigateToLogin = { 
                                    showInterstitialIfNeeded(viewModel) {
                                        navController.navigate("mission")
                                    }
                                }
                            )
                        }
                        composable("mission") {
                            MissionScreen(
                                viewModel = viewModel,
                                onComplete = { 
                                    showInterstitialIfNeeded(viewModel) {
                                        navController.navigate("main") {
                                            popUpTo("mission") { inclusive = true }
                                        }
                                    }
                                }
                            )
                        }
                        composable("settings") {
                            SettingsScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable("login") { // Mantida apenas para acesso Admin via código
                            LoginScreen(
                                viewModel = viewModel,
                                onLoginSuccess = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }

    private fun requestPermissions() {
        val permissions = mutableListOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.INTERNET,
        )
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
            permissions.add(Manifest.permission.READ_MEDIA_AUDIO)
        } else {
            permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

        val toRequest = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (toRequest.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, toRequest.toTypedArray(), 0)
        }
    }
}
