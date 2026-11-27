package com.sequoia.desktop

import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sequoia.desktop.core.model.OrientationMode
import com.sequoia.desktop.core.viewmodel.SequoiaViewModel
import com.sequoia.desktop.core.viewmodel.SequoiaViewModelFactory
import com.sequoia.desktop.designsystem.SequoiaTheme
import com.sequoia.desktop.desktop.SequoiaShellScreen

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val app = application as SequoiaApplication
        val factory = SequoiaViewModelFactory(applicationContext, app.preferencesRepository)

        setContent {
            val viewModel: SequoiaViewModel = viewModel(factory = factory)
            val uiState by viewModel.uiState.collectAsState()

            LaunchedEffect(uiState.settings.immersiveMode) {
                applySystemBarMode(uiState.settings.immersiveMode)
            }

            LaunchedEffect(uiState.settings.orientationMode) {
                requestedOrientation = when (uiState.settings.orientationMode) {
                    OrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
                    OrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    OrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                }
            }

            SequoiaTheme(
                darkTheme = uiState.settings.darkTheme,
                uiScale = uiState.settings.uiScale
            ) {
                SequoiaShellScreen(
                    viewModel = viewModel,
                    onRefreshSystemBars = { applySystemBarMode(uiState.settings.immersiveMode) }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val app = application as SequoiaApplication
        applySystemBarMode(app.preferencesRepository.lastKnownImmersive)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            val app = application as SequoiaApplication
            applySystemBarMode(app.preferencesRepository.lastKnownImmersive)
        }
    }

    private fun applySystemBarMode(immersive: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.let { controller ->
                if (immersive) {
                    controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                    controller.systemBarsBehavior =
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                } else {
                    controller.show(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                }
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = if (immersive) {
                (View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION)
            } else {
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            }
        }
    }
}
