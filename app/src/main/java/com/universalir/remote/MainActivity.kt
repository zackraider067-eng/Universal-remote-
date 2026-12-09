package com.universalir.remote

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.universalir.remote.data.local.SharedPreferencesRemoteProfileRepository
import com.universalir.remote.domain.profile.RemoteControlEngine
import com.universalir.remote.hardware.ir.IRHardwareManager
import com.universalir.remote.navigation.AppNavigation
import com.universalir.remote.ui.theme.UniversalIRTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val irHardwareManager = IRHardwareManager(applicationContext)
        val profileRepository = SharedPreferencesRemoteProfileRepository(applicationContext)
        val controlEngine = RemoteControlEngine(irHardwareManager)
        setContent {
            UniversalIRTheme {
                AppNavigation(irHardwareManager, profileRepository, controlEngine)
            }
        }
    }
}