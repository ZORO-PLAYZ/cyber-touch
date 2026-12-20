package com.cybertouch.ui

import android.app.Activity
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.cybertouch.CyberTouchApp
import com.cybertouch.core.PermissionUtils
import com.cybertouch.data.ThemeConfig
import com.cybertouch.service.FloatingAvatarService
import com.cybertouch.ui.admin.AdminPanelScreen
import com.cybertouch.ui.components.CyberBackground
import com.cybertouch.ui.screens.AdminLoginScreen
import com.cybertouch.ui.screens.AnimationScreen
import com.cybertouch.ui.screens.AvatarScreen
import com.cybertouch.ui.screens.DashboardScreen
import com.cybertouch.ui.screens.MenuEditorScreen
import com.cybertouch.ui.screens.PermissionsScreen
import com.cybertouch.ui.screens.ThemeScreen
import com.cybertouch.ui.theme.CyberMuted
import com.cybertouch.ui.theme.CyberWhite
import com.cybertouch.ui.theme.CyberTouchTheme
import com.cybertouch.ui.theme.isLightTheme
import androidx.core.view.WindowCompat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val lightTheme = isLightTheme(settings.theme)
            val view = LocalView.current
            SideEffect {
                val window = (view.context as? Activity)?.window ?: return@SideEffect
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = lightTheme
                    isAppearanceLightNavigationBars = lightTheme
                }
            }
            CyberTouchTheme(settings.theme) {
                CyberBackground {
                    AppScaffold(viewModel = viewModel, theme = settings.theme)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        restoreOverlayIfNeeded()
    }

    private fun restoreOverlayIfNeeded() {
        val app = application as CyberTouchApp
        if (FloatingAvatarService.isRunning) return
        lifecycleScope.launch {
            val saved = app.settingsRepository.settings.first()
            if (saved.overlayEnabled &&
                PermissionUtils.canDrawOverlays(this@MainActivity) &&
                !FloatingAvatarService.isRunning
            ) {
                FloatingAvatarService.start(this@MainActivity)
            }
        }
    }
}

private data class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val bottomTabs = listOf(
    BottomTab("home", "Home", Icons.Rounded.Home),
    BottomTab("avatar", "Avatar", Icons.Rounded.Face),
    BottomTab("menu", "Menu", Icons.Rounded.Apps),
    BottomTab("motion", "Motion", Icons.Rounded.AutoAwesome),
    BottomTab("theme", "Theme", Icons.Rounded.Palette)
)

@Composable
private fun AppScaffold(viewModel: MainViewModel, theme: ThemeConfig) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "home"

    Box(Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.fillMaxSize().padding(bottom = 80.dp)
        ) {
            composable("home") {
                DashboardScreen(
                    viewModel = viewModel,
                    settings = settings,
                    onNavigate = { target ->
                        if (target == "permissions" || target == "admin") {
                            navController.navigate(target) { launchSingleTop = true }
                        } else {
                            navController.navigateTab(target)
                        }
                    }
                )
            }
            composable("avatar") { AvatarScreen(viewModel, settings) }
            composable("menu") { MenuEditorScreen(viewModel, settings) }
            composable("motion") { AnimationScreen(viewModel, settings) }
            composable("theme") { ThemeScreen(viewModel, settings) }
            composable("permissions") {
                PermissionsScreen(viewModel = viewModel) {
                    if (!navController.popBackStack()) navController.navigate("home")
                }
            }
            composable("admin") {
                if (settings.adminMode) {
                    AdminPanelScreen(
                        viewModel = viewModel,
                        settings = settings,
                        onBack = {
                            if (!navController.popBackStack()) navController.navigate("home")
                        }
                    )
                } else {
                    AdminLoginScreen(
                        viewModel = viewModel,
                        settings = settings,
                        onBack = {
                            if (!navController.popBackStack()) navController.navigate("home")
                        },
                        onLoggedIn = { }
                    )
                }
            }
        }

        if (currentRoute != "permissions" && currentRoute != "admin") {
            BottomBar(
                currentRoute = currentRoute,
                theme = theme,
                onSelect = { route -> navController.navigateTab(route) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

private fun NavHostController.navigateTab(route: String) {
    navigate(route) {
        popUpTo("home") { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun BottomBar(
    currentRoute: String,
    theme: ThemeConfig,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(theme.accent)
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(theme.background).copy(alpha = 0.92f))
            .border(1.dp, accent.copy(alpha = 0.28f), shape)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        bottomTabs.forEach { tab ->
            val selected = tab.route == currentRoute
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (selected) accent.copy(alpha = 0.16f) else Color.Transparent)
                    .clickable { onSelect(tab.route) }
                    .padding(vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = tab.label,
                    tint = if (selected) accent else CyberMuted,
                    modifier = Modifier.size(21.dp)
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        letterSpacing = 0.5.sp
                    ),
                    color = if (selected) CyberWhite else CyberMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
