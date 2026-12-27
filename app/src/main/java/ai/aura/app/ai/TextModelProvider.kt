package ai.aura.app.ai

import java.io.IOException

/** Error devuelto por un proveedor de IA (red, cuota, contenido bloqueado, etc.). */
class ProviderException(message: String) : IOException(message)

/** Proveedores de texto disponibles. Ninguno genera imágenes ni usa modelos visuales. */
enum class Provider(val label: String, val defaultModel: String) {
    OPENAI("OpenAI", "gpt-4.1-mini"),
    GOOGLE("Google AI Studio", "gemini-2.5-flash");

    companion object {
        fun fromName(name: String?): Provider = entries.firstOrNull { it.name == name } ?: OPENAI
    }
}

/** Contrato común: el cerebro solo conoce esta interfaz, no el proveedor concreto. */
interface TextModelProvider {
    /** Devuelve el texto de la respuesta; se espera JSON porque el cerebro lo valida. */
    fun complete(system: String, user: String): String

    /** Modelos de texto que admite la clave configurada. */
    fun listModels(): List<String>
}

object TextProviders {
    fun create(provider: Provider, apiKey: String, model: String): TextModelProvider = when (provider) {
        Provider.OPENAI -> OpenAIProvider(apiKey, model)
        Provider.GOOGLE -> GeminiProvider(apiKey, model)
    }
}
