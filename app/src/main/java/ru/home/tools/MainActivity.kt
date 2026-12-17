package ru.home.tools

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ru.home.tools.navigation.HomeToolsApp
import ru.home.tools.ui.theme.HomeToolsTheme
import java.util.Locale

class MainActivity : ComponentActivity() {

    // The app is Russian-only: system pickers (calendar, time) must not follow the device language.
    override fun attachBaseContext(newBase: Context) {
        val ru = Locale.forLanguageTag("ru")
        Locale.setDefault(ru)
        val config = Configuration(newBase.resources.configuration).apply { setLocale(ru) }
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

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
