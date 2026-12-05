package com.ffaibooster

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import com.ffaibooster.ui.AppViewModel
import com.ffaibooster.ui.FFTheme
import com.ffaibooster.ui.Screen
import com.ffaibooster.ui.screens.*

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FFTheme(vm.dark) {
                BackHandler(enabled = vm.backStack.size > 1) { vm.back() }
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    AnimatedContent(targetState = vm.screen, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "nav") { s ->
                        when (s) {
                            Screen.DASHBOARD -> DashboardScreen(vm)
                            Screen.SCAN -> ScanScreen(vm)
                            Screen.RESULT -> ResultScreen(vm)
                            Screen.SENSITIVITY -> SensitivityScreen(vm)
                            Screen.CALIBRATION -> CalibrationScreen(vm)
                            Screen.HEADSHOT -> HeadshotScreen(vm)
                            Screen.DPI -> DpiScreen(vm)
                            Screen.HUD -> HudScreen(vm)
                            Screen.JOYSTICK -> JoystickScreen(vm)
                            Screen.FIRE -> FireScreen(vm)
                            Screen.GRAPHICS -> GraphicsScreen(vm)
                            Screen.OPTIMIZER -> OptimizerScreen(vm)
                            Screen.GAMING_MODE -> GamingModeScreen(vm)
                            Screen.BATTERY -> BatteryScreen(vm)
                            Screen.SETTINGS_MGR -> SettingsMgrScreen(vm)
                            Screen.LIVE -> LiveScreen(vm)
                            Screen.PROFILES -> ProfilesScreen(vm)
                            Screen.ASSISTANT -> AssistantScreen(vm)
                            Screen.PRIVACY -> PrivacyScreen(vm)
                        }
                    }
                }
            }
        }
    }
}
