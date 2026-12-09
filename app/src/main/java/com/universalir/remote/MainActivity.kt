package com.universalir.remote

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.universalir.remote.hardware.ir.IRHardwareManager
import com.universalir.remote.ui.home.HomeScreen
import com.universalir.remote.ui.theme.UniversalIRTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val irHardwareManager = IRHardwareManager(applicationContext)

        setContent {
            UniversalIRTheme {
                HomeScreen(
                    irAvailable = irHardwareManager.isIrEmitterAvailable()
                )
            }
        }
    }
}
