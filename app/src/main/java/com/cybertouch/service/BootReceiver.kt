package com.cybertouch.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.cybertouch.CyberTouchApp
import com.cybertouch.core.PermissionUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Restores the floating avatar after a reboot or an app update when the user left it enabled. */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? CyberTouchApp ?: return@launch
                val settings = app.settingsRepository.current()
                if (settings.overlayEnabled && settings.startOnBoot &&
                    PermissionUtils.canDrawOverlays(context)
                ) {
                    FloatingAvatarService.start(context)
                }
            } catch (t: Throwable) {
                // Never crash during boot; the user can start the avatar from the app.
            } finally {
                pending.finish()
            }
        }
    }
}
