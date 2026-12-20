package com.cybertouch.ui.menu

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cybertouch.CyberTouchApp
import com.cybertouch.core.AppShortcutLoader
import com.cybertouch.core.InstalledApp
import com.cybertouch.data.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MenuViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = (application as CyberTouchApp).settingsRepository

    val settings: StateFlow<AppSettings> = repo.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val installedApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val appsLoading = MutableStateFlow(false)

    fun loadApps(force: Boolean = false) {
        if (appsLoading.value) return
        if (!force && installedApps.value.isNotEmpty()) return
        appsLoading.value = true
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) {
                AppShortcutLoader.loadLaunchableApps(getApplication())
            }
            installedApps.value = list
            appsLoading.value = false
        }
    }
}
