package com.aracmuzik

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.SideEffect
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        C.system = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        setContent {
            val systemDark = isSystemInDarkTheme()
            SideEffect { C.system = systemDark }
            MaterialTheme(colorScheme = if (C.dark) darkColorScheme() else lightColorScheme()) {
                // Laid out for a 360 dp tall screen and scaled to the real one: big, finger-sized buttons.
                FitHeight(360f) { AracRoot(viewModel()) }
            }
        }
    }

    override fun onDestroy() {
        if (isFinishing) Fm.shutdown()
        super.onDestroy()
    }
}
