package ai.aura.app

import ai.aura.app.opencode.OpenCodeState
import android.content.Context

const val DEFAULT_MODEL = "gpt-4.1-mini"

/** Preferencias privadas de la app. La clave de API nunca se incluye en el APK. */
class AuraSettings(context: Context) {

    private val prefs = context.getSharedPreferences("aura", Context.MODE_PRIVATE)

    var apiKey: String
        get() = prefs.getString("api_key", "").orEmpty()
        set(value) {
            prefs.edit().putString("api_key", value.trim()).apply()
        }

    var model: String
        get() = prefs.getString("model", DEFAULT_MODEL).orEmpty().ifBlank { DEFAULT_MODEL }
        set(value) {
            prefs.edit().putString("model", value.trim()).apply()
        }

    var setupDone: Boolean
        get() = prefs.getBoolean("setup_done", false)
        set(value) {
            prefs.edit().putBoolean("setup_done", value).apply()
        }

    var openCodeState: OpenCodeState
        get() = OpenCodeState.fromName(prefs.getString("opencode_state", null))
        set(value) {
            prefs.edit().putString("opencode_state", value.name).apply()
        }

    var openCodeMessage: String
        get() = prefs.getString("opencode_message", "").orEmpty()
        set(value) {
            prefs.edit().putString("opencode_message", value).apply()
        }
}
