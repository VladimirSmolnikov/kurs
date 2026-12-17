package ru.home.tools

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ru.home.tools.navigation.HomeToolsApp
import ru.home.tools.ui.theme.HomeToolsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HomeToolsTheme {
                HomeToolsApp()
            }
        }
    }
}
