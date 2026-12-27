package ai.aura.app

import ai.aura.app.ai.Provider
import ai.aura.app.opencode.OpenCodeState
import android.content.Context

/** Preferencias privadas de la app. Las claves nunca se incluyen en el APK. */
class AuraSettings(context: Context) {

    private val prefs = context.getSharedPreferences("aura", Context.MODE_PRIVATE)

    /** Proveedor activo para dibujar. */
    var provider: Provider
        get() = Provider.fromName(prefs.getString("provider", null))
        set(value) {
            prefs.edit().putString("provider", value.name).apply()
        }

    /** Clave del proveedor indicado. Mantiene compatibilidad con la clave antigua de OpenAI. */
    fun apiKey(provider: Provider): String =
        prefs.getString("key_${provider.name}", null)
            ?: if (provider == Provider.OPENAI) prefs.getString("api_key", "").orEmpty() else ""

    fun setApiKey(provider: Provider, value: String) {
        prefs.edit().putString("key_${provider.name}", value.trim()).apply()
    }

    fun model(provider: Provider): String =
        (prefs.getString("model_${provider.name}", null)
            ?: if (provider == Provider.OPENAI) prefs.getString("model", null) else null)
            .orEmpty()
            .ifBlank { provider.defaultModel }

    fun setModel(provider: Provider, value: String) {
        prefs.edit().putString("model_${provider.name}", value.trim().ifBlank { provider.defaultModel }).apply()
    }

    val activeKey: String get() = apiKey(provider)
    val activeModel: String get() = model(provider)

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
