package io.github.jason081112.wristdecode

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.jason081112.wristdecode.ui.AppRoot
import io.github.jason081112.wristdecode.ui.theme.WristDecodeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WristDecodeTheme {
                AppRoot()
            }
        }
    }
}
