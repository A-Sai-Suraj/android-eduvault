package com.eduvault

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eduvault.presentation.navigation.EduVaultNavHost
import com.eduvault.presentation.theme.EduVaultTheme
import com.eduvault.viewmodel.MainViewModel
import com.eduvault.viewmodel.viewModelFactory

class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels {
        val app = application as EduVaultApplication
        viewModelFactory {
            MainViewModel(
                academicRepository = app.container.academicRepository,
                preferencesDataStore = app.container.preferencesDataStore,
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        splashScreen.setKeepOnScreenCondition { !mainViewModel.isReady.value }
        enableEdgeToEdge()

        val appContainer = (application as EduVaultApplication).container

        setContent {
            val themeMode by mainViewModel.themeMode.collectAsStateWithLifecycle()
            EduVaultTheme(themeMode = themeMode) {
                EduVaultNavHost(container = appContainer)
            }
        }
    }
}
