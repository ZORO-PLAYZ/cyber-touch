package com.cybertouch.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.cybertouch.data.AppSettings
import com.cybertouch.ui.MainViewModel
import com.cybertouch.ui.components.GlassCard
import com.cybertouch.ui.components.GradientActionButton
import com.cybertouch.ui.components.ScreenHeader
import com.cybertouch.ui.components.StatusPill
import com.cybertouch.ui.theme.LocalCyberPalette
import com.cybertouch.ui.theme.LocalThemeConfig
import com.cybertouch.ui.toast

/**
 * Optional, device-local admin login. Regular users never need this screen; it is
 * reached from the small admin control on the dashboard. Signing in switches the app
 * to the White Gold theme, and signing out restores the previous theme.
 */
@Composable
fun AdminLoginScreen(
    viewModel: MainViewModel,
    settings: AppSettings,
    onBack: () -> Unit,
    onLoggedIn: () -> Unit
) {
    val context = LocalContext.current
    val theme = LocalThemeConfig.current
    val palette = LocalCyberPalette.current
    val accent = Color(theme.accent)
    val secondary = Color(theme.secondary)

    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun submit() {
        if (busy) return
        if (username.isBlank() || password.isBlank()) {
            error = "Enter the admin username and password"
            return
        }
        busy = true
        error = null
        viewModel.loginAdmin(username, password) { ok ->
            busy = false
            if (ok) {
                context.toast("Welcome Aizen · White Gold theme applied")
                onLoggedIn()
            } else {
                error = "That username or password is not correct"
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 18.dp)
            .padding(bottom = 28.dp)
    ) {
        ScreenHeader(
            title = "ADMIN ACCESS",
            subtitle = "Private console for the device owner",
            onBack = onBack
        )

        Spacer(Modifier.height(6.dp))

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f))
                        .border(1.dp, accent.copy(alpha = 0.40f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.AdminPanelSettings,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(25.dp)
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (settings.adminMode) "Signed in as Aizen" else "Owner login",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (settings.adminMode) {
                            "White Gold theme is active on your device."
                        } else {
                            "Optional. Normal users can keep using Cyber Touch without signing in."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted
                    )
                }
            }
            if (settings.adminMode) {
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill("ADMIN", true)
                    StatusPill(theme.name.uppercase(), true)
                }
                Spacer(Modifier.height(16.dp))
                GradientActionButton(
                    text = "Sign out & restore theme",
                    icon = Icons.Rounded.Lock,
                    secondaryStyle = true,
                    onClick = {
                        viewModel.logoutAdmin()
                        context.toast("Signed out · previous theme restored")
                        onBack()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (!settings.adminMode) {
            Spacer(Modifier.height(16.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "ADMIN CREDENTIALS",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = username,
                    onValueChange = {
                        username = it
                        if (error != null) error = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Username") },
                    leadingIcon = {
                        Icon(Icons.Rounded.AdminPanelSettings, null, tint = accent)
                    },
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = palette.chipBorder,
                        focusedTextColor = palette.onSurface,
                        unfocusedTextColor = palette.onSurface,
                        focusedContainerColor = palette.chipFill,
                        unfocusedContainerColor = palette.chipFill,
                        focusedLabelColor = accent,
                        unfocusedLabelColor = palette.onSurfaceMuted,
                        cursorColor = accent
                    )
                )

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        if (error != null) error = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Password") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Lock, null, tint = accent)
                    },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                tint = palette.onSurfaceMuted
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = palette.chipBorder,
                        focusedTextColor = palette.onSurface,
                        unfocusedTextColor = palette.onSurface,
                        focusedContainerColor = palette.chipFill,
                        unfocusedContainerColor = palette.chipFill,
                        focusedLabelColor = accent,
                        unfocusedLabelColor = palette.onSurfaceMuted,
                        cursorColor = accent
                    )
                )

                if (error != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        error!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFB3261E),
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(Modifier.height(18.dp))
                GradientActionButton(
                    text = if (busy) "Checking…" else "Unlock admin mode",
                    icon = Icons.Rounded.AdminPanelSettings,
                    enabled = !busy,
                    onClick = { submit() },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.padding(horizontal = 6.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    Modifier
                        .padding(top = 5.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(secondary)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "The account is stored only on this device as a salted hash. Signing in switches the studio and control menu to the white-and-gold admin theme; it never connects to the internet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceMuted
                )
            }
        }
    }
}
