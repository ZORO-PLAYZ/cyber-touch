package com.cybertouch.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cybertouch.CyberTouchApp
import com.cybertouch.core.AppShortcutLoader
import com.cybertouch.core.InstalledApp
import com.cybertouch.data.ActionType
import com.cybertouch.data.AdminConfig
import com.cybertouch.data.AnimationPreset
import com.cybertouch.data.AppSettings
import com.cybertouch.data.AvatarConfig
import com.cybertouch.data.MenuItemConfig
import com.cybertouch.data.Profile
import com.cybertouch.data.ThemeConfig
import com.cybertouch.data.ThemePresets
import com.cybertouch.service.FloatingAvatarService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as CyberTouchApp
    private val repo = app.settingsRepository

    val settings: StateFlow<AppSettings> = repo.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val installedApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val appsLoading = MutableStateFlow(false)

    private fun update(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { repo.update(transform) }
    }

    // ---------------------------------------------------------------- Avatar

    fun updateAvatar(transform: (AvatarConfig) -> AvatarConfig) {
        update { it.copy(avatar = transform(it.avatar)) }
    }

    fun applyAnimationPreset(preset: AnimationPreset) {
        updateAvatar { a ->
            when (preset) {
                AnimationPreset.CALM -> a.copy(
                    animationsEnabled = true, idleAnimation = true, blink = true, breathing = true,
                    touchReaction = true, dragReaction = false, menuReaction = true,
                    chargingReaction = true, sleeping = false, floatSpeed = 0.7f
                )
                AnimationPreset.ENERGETIC -> a.copy(
                    animationsEnabled = true, idleAnimation = true, blink = true, breathing = true,
                    touchReaction = true, dragReaction = true, menuReaction = true,
                    chargingReaction = true, sleeping = false, floatSpeed = 1.8f
                )
                AnimationPreset.MINIMAL -> a.copy(
                    animationsEnabled = false, idleAnimation = false, blink = false, breathing = false,
                    touchReaction = false, dragReaction = false, menuReaction = false,
                    chargingReaction = false, sleeping = false, floatSpeed = 1f
                )
                AnimationPreset.SLEEPY -> a.copy(
                    animationsEnabled = true, idleAnimation = true, blink = true, breathing = true,
                    touchReaction = true, dragReaction = false, menuReaction = false,
                    chargingReaction = false, sleeping = true, floatSpeed = 0.5f
                )
                AnimationPreset.CUSTOM -> a
            }
        }
    }

    // ----------------------------------------------------------------- Theme

    fun updateTheme(transform: (ThemeConfig) -> ThemeConfig) {
        update { it.copy(theme = transform(it.theme)) }
    }

    /** Applies a visual preset while preserving the user's layout and glass preferences. */
    fun applyThemePreset(preset: ThemeConfig) {
        updateTheme { current ->
            current.copy(
                name = preset.name,
                accent = preset.accent,
                secondary = preset.secondary,
                background = preset.background
            )
        }
    }

    // ----------------------------------------------------------------- Admin

    /**
     * Verifies the device-local admin credentials and, on success, applies the white &
     * gold admin theme while remembering the previous theme so logout can restore it.
     */
    fun loginAdmin(username: String, password: String, onResult: (Boolean) -> Unit) {
        if (!AdminAuth.verify(username, password)) {
            onResult(false)
            return
        }
        viewModelScope.launch {
            repo.update { s ->
                if (s.adminMode) {
                    s
                } else {
                    val gold = ThemePresets.adminGold.theme
                    s.copy(
                        adminMode = true,
                        preAdminTheme = s.theme,
                        theme = s.theme.copy(
                            name = gold.name,
                            accent = gold.accent,
                            secondary = gold.secondary,
                            background = gold.background,
                            glassAlpha = gold.glassAlpha,
                            cornerRadius = gold.cornerRadius,
                            iconStyle = gold.iconStyle,
                            glowIntensity = gold.glowIntensity
                        )
                    )
                }
            }
            onResult(true)
        }
    }

    fun logoutAdmin() {
        update { s ->
            s.copy(
                adminMode = false,
                theme = s.preAdminTheme ?: ThemeConfig(),
                preAdminTheme = null
            )
        }
    }

    fun updateAdmin(transform: (AdminConfig) -> AdminConfig) {
        update { it.copy(admin = transform(it.admin)) }
    }

    fun setShakeToOpen(enabled: Boolean) {
        updateAdmin { it.copy(shakeToOpen = enabled) }
    }

    fun setSpokenFeedback(enabled: Boolean) {
        updateAdmin { it.copy(spokenFeedback = enabled) }
    }

    // ------------------------------------------------------------------ Menu

    fun toggleItemVisible(index: Int) {
        update { s ->
            s.copy(menu = s.menu.mapIndexed { i, item ->
                if (i == index) item.copy(visible = !item.visible) else item
            })
        }
    }

    fun moveItem(index: Int, delta: Int) {
        update { s ->
            val list = s.menu.toMutableList()
            val to = index + delta
            if (index in list.indices && to in list.indices) {
                val tmp = list[index]
                list[index] = list[to]
                list[to] = tmp
            }
            s.copy(menu = list)
        }
    }

    fun removeItem(index: Int) {
        update { s -> s.copy(menu = s.menu.filterIndexed { i, _ -> i != index }) }
    }

    fun addAction(type: ActionType) {
        if (type == ActionType.CUSTOM_APP) return
        update { s ->
            if (s.menu.any { it.type == type }) s
            else s.copy(menu = s.menu + MenuItemConfig(type))
        }
    }

    fun addCustomApp(packageName: String, label: String) {
        update { s ->
            if (s.menu.any { it.type == ActionType.CUSTOM_APP && it.customPackage == packageName }) s
            else s.copy(
                menu = s.menu + MenuItemConfig(
                    type = ActionType.CUSTOM_APP,
                    customPackage = packageName,
                    customLabel = label
                )
            )
        }
    }

    fun resetMenu() {
        update { it.copy(menu = AppSettings.defaultMenu()) }
    }

    fun availableActions(menu: List<MenuItemConfig>): List<ActionType> {
        val present = menu.map { it.type }.toSet()
        return ActionType.entries.filter { it != ActionType.CUSTOM_APP && it !in present }
    }

    // -------------------------------------------------------------- Profiles

    fun saveProfile(name: String) {
        update { s ->
            val clean = name.trim().ifEmpty { "Profile ${s.profiles.size + 1}" }
            val profile = Profile(
                id = System.currentTimeMillis().toString(),
                name = clean,
                avatar = s.avatar,
                theme = s.theme,
                menu = s.menu,
                createdAt = System.currentTimeMillis()
            )
            s.copy(profiles = s.profiles + profile)
        }
    }

    fun applyProfile(id: String) {
        update { s ->
            val p = s.profiles.firstOrNull { it.id == id } ?: return@update s
            s.copy(
                avatar = p.avatar.copy(xRatio = s.avatar.xRatio, yRatio = s.avatar.yRatio),
                theme = p.theme,
                menu = p.menu
            )
        }
    }

    fun deleteProfile(id: String) {
        update { s -> s.copy(profiles = s.profiles.filterNot { it.id == id }) }
    }

    // --------------------------------------------------------------- Overlay

    fun setOverlayEnabled(enabled: Boolean) {
        val ctx = getApplication<Application>()
        update { it.copy(overlayEnabled = enabled) }
        if (enabled) FloatingAvatarService.start(ctx) else FloatingAvatarService.stop(ctx)
    }

    fun setStartOnBoot(enabled: Boolean) {
        update { it.copy(startOnBoot = enabled) }
    }

    fun setHaptics(enabled: Boolean) {
        update { it.copy(hapticsEnabled = enabled) }
    }

    // ------------------------------------------------------------------ Apps

    fun loadInstalledApps(force: Boolean = false) {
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

/** Infers which animation preset the current avatar config matches. */
fun detectAnimationPreset(c: AvatarConfig): AnimationPreset {
    return when {
        !c.animationsEnabled && !c.sleeping -> AnimationPreset.MINIMAL
        c.sleeping -> AnimationPreset.SLEEPY
        c.animationsEnabled && c.idleAnimation && c.blink && c.breathing &&
            c.touchReaction && c.dragReaction && c.menuReaction && c.chargingReaction &&
            c.floatSpeed >= 1.4f -> AnimationPreset.ENERGETIC
        c.animationsEnabled && c.idleAnimation && c.blink && c.breathing &&
            c.touchReaction && !c.dragReaction && c.menuReaction && c.chargingReaction &&
            c.floatSpeed <= 0.9f -> AnimationPreset.CALM
        else -> AnimationPreset.CUSTOM
    }
}
