package com.cybertouch.ui.admin

import com.cybertouch.data.ActionType
import java.util.Locale

/**
 * Everything the admin voice console can do. Actions that map to an [ActionType] are
 * executed through the same [com.cybertouch.service.ActionDispatcher] as the control
 * menu, so permissions and OS restrictions behave identically.
 */
enum class VoiceAction(
    val label: String,
    val example: String,
    val actionType: ActionType? = null
) {
    HOME("Home", "\"go home\"", ActionType.HOME),
    BACK("Back", "\"go back\"", ActionType.BACK),
    RECENTS("Recents", "\"recent apps\"", ActionType.RECENTS),
    NOTIFICATIONS("Notifications", "\"show notifications\"", ActionType.NOTIFICATIONS),
    QUICK_SETTINGS("Quick Settings", "\"quick settings\"", ActionType.QUICK_SETTINGS),
    LOCK("Lock screen", "\"lock the screen\"", ActionType.LOCK_SCREEN),
    SCREENSHOT("Screenshot", "\"take a screenshot\"", ActionType.SCREENSHOT),
    RECORD("Record toggle", "\"start recording\" / \"stop recording\"", ActionType.SCREEN_RECORD),
    FLASHLIGHT("Flashlight", "\"toggle flashlight\"", ActionType.FLASHLIGHT),
    VOLUME_UP("Volume up", "\"volume up\"", ActionType.VOLUME_UP),
    VOLUME_DOWN("Volume down", "\"volume down\"", ActionType.VOLUME_DOWN),
    BRIGHTNESS("Brightness", "\"brightness\"", ActionType.BRIGHTNESS),
    WIFI("Wi-Fi settings", "\"open wi-fi\"", ActionType.WIFI),
    BLUETOOTH("Bluetooth settings", "\"open bluetooth\"", ActionType.BLUETOOTH),
    MOBILE_DATA("Mobile data", "\"mobile data\"", ActionType.MOBILE_DATA),
    AIRPLANE("Airplane settings", "\"airplane mode\"", ActionType.AIRPLANE),
    HIDE_AVATAR("Hide avatar", "\"hide avatar\"", ActionType.HIDE_AVATAR),
    SHOW_AVATAR("Show avatar", "\"show avatar\""),
    OPEN_MENU("Control menu", "\"open menu\""),
    SYSTEM_SETTINGS("System settings", "\"system settings\""),
    OPEN_APP("Open an app", "\"open youtube\"")
}

data class ParsedVoiceCommand(
    val action: VoiceAction,
    val appQuery: String? = null
)

/** Tiny offline phrase matcher. No network or language model is involved. */
object VoiceCommandParser {

    private val cleanup = Regex("[^a-z0-9]+")

    fun parse(raw: String): ParsedVoiceCommand? {
        val words = raw.lowercase(Locale.ROOT).replace(cleanup, " ").trim()
        if (words.isEmpty()) return null
        fun has(vararg needles: String) = needles.any { words == it || words.contains(it) }

        return when {
            has("stop recording", "stop screen recording", "stop record") ->
                ParsedVoiceCommand(VoiceAction.RECORD)
            has(
                "screen recording", "start recording", "start screen recording", "record screen",
                "start screen record", "screen record", "start record", "screen recorder"
            ) || words == "record" ->
                ParsedVoiceCommand(VoiceAction.RECORD)
            has("screenshot", "screen shot", "capture screen", "screen capture") ->
                ParsedVoiceCommand(VoiceAction.SCREENSHOT)
            has("quick settings", "quick setting") ->
                ParsedVoiceCommand(VoiceAction.QUICK_SETTINGS)
            has("notifications", "notification shade", "notification panel") ->
                ParsedVoiceCommand(VoiceAction.NOTIFICATIONS)
            has("recent apps", "recent app", "recents", "recent", "app switcher") ->
                ParsedVoiceCommand(VoiceAction.RECENTS)
            has("go back", "navigate back") || words == "back" ->
                ParsedVoiceCommand(VoiceAction.BACK)
            has("go home", "home screen", "navigate home") || words == "home" ->
                ParsedVoiceCommand(VoiceAction.HOME)
            has("lock screen", "lock the screen", "lock phone", "lock device") || words == "lock" ->
                ParsedVoiceCommand(VoiceAction.LOCK)
            has("flashlight", "torch") ->
                ParsedVoiceCommand(VoiceAction.FLASHLIGHT)
            has("volume up", "increase volume", "turn up volume", "louder") ->
                ParsedVoiceCommand(VoiceAction.VOLUME_UP)
            has("volume down", "decrease volume", "lower volume", "turn down volume", "quieter") ->
                ParsedVoiceCommand(VoiceAction.VOLUME_DOWN)
            has("brightness", "screen brightness") ->
                ParsedVoiceCommand(VoiceAction.BRIGHTNESS)
            has("airplane mode", "airplane") ->
                ParsedVoiceCommand(VoiceAction.AIRPLANE)
            has("mobile data", "cellular data") ->
                ParsedVoiceCommand(VoiceAction.MOBILE_DATA)
            has("wi fi", "wifi", "wireless") ->
                ParsedVoiceCommand(VoiceAction.WIFI)
            has("bluetooth") ->
                ParsedVoiceCommand(VoiceAction.BLUETOOTH)
            has("hide avatar", "hide ball", "hide bubble", "hide touch") ->
                ParsedVoiceCommand(VoiceAction.HIDE_AVATAR)
            has("show avatar", "show ball", "show bubble", "launch avatar", "start avatar") ->
                ParsedVoiceCommand(VoiceAction.SHOW_AVATAR)
            has("open menu", "show menu", "control menu", "open control") ->
                ParsedVoiceCommand(VoiceAction.OPEN_MENU)
            has("system settings", "android settings", "open settings", "settings") ->
                ParsedVoiceCommand(VoiceAction.SYSTEM_SETTINGS)
            words.startsWith("open ") || words.startsWith("launch ") || words.startsWith("start ") -> {
                val query = words.removePrefix("open ")
                    .removePrefix("launch ")
                    .removePrefix("start ")
                    .trim()
                if (query.isEmpty()) null else ParsedVoiceCommand(VoiceAction.OPEN_APP, query)
            }
            else -> null
        }
    }
}
