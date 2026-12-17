package ru.home.tools

import android.app.Application
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras

class ToolsApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** Shortcut for viewModelFactory initializers. */
val CreationExtras.container: AppContainer
    get() = (this[APPLICATION_KEY] as ToolsApp).container
