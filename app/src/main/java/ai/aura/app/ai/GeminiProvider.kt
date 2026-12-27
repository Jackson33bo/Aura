package ai.aura.app.ai

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Proveedor Google AI Studio (Gemini API, generateContent). Solo texto.
 * La clave viaja en la cabecera x-goog-api-key, no en la URL.
 */
class GeminiProvider(private val apiKey: String, private val model: String) : TextModelProvider {

    override fun complete(system: String, user: String): String {
        require(apiKey.isNotBlank()) { "Configura tu API Key de Google AI Studio en Ajustes." }
        val body = JSONObject()
            .put("systemInstruction", JSONObject().put("parts", textParts(system)))
            .put(
                "contents",
                JSONArray().put(JSONObject().put("role", "user").put("parts", textParts(user)))
            )
            .put(
                "generationConfig",
                JSONObject()
                    .put("responseMimeType", "application/json")
                    .put("temperature", 0.3)
                    .put("maxOutputTokens", 16000)
            )

        val raw = request("POST", "/v1beta/models/${model.removePrefix("models/")}:generateContent", body.toString())
        val root = JSONObject(raw)
        val candidates = root.optJSONArray("candidates")
        if (candidates == null || candidates.length() == 0) {
            val reason = root.optJSONObject("promptFeedback")?.optString("blockReason").orEmpty()
            throw ProviderException("Google AI Studio no devolvió contenido${if (reason.isNotEmpty()) " ($reason)" else ""}.")
        }
        val parts = candidates.getJSONObject(0).optJSONObject("content")?.optJSONArray("parts")
            ?: throw ProviderException("Respuesta de Google AI Studio sin texto.")
        val text = StringBuilder()
        for (i in 0 until parts.length()) text.append(parts.getJSONObject(i).optString("text"))
        return text.toString()
    }

    /** Modelos que admiten generateContent. */
    override fun listModels(): List<String> {
        val models = JSONObject(request("GET", "/v1beta/models?pageSize=200", null)).optJSONArray("models")
            ?: return emptyList()
        val ids = ArrayList<String>()
        for (i in 0 until models.length()) {
            val model = models.getJSONObject(i)
            val methods = model.optJSONArray("supportedGenerationMethods")
            val supportsGenerate = methods != null &&
                (0 until methods.length()).any { methods.getString(it) == "generateContent" }
            if (supportsGenerate) ids.add(model.getString("name").removePrefix("models/"))
        }
        return ids.sorted()
    }

    private fun textParts(text: String): JSONArray =
        JSONArray().put(JSONObject().put("text", text))

    private fun request(method: String, path: String, body: String?): String {
        val connection = URL(BASE_URL + path).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = 20_000
            connection.readTimeout = 240_000
            connection.setRequestProperty("x-goog-api-key", apiKey)
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw ProviderException("Google AI Studio $code: ${extractError(text)}")
            return text
        } finally {
            connection.disconnect()
        }
    }

    private fun extractError(text: String): String = try {
        JSONObject(text).getJSONObject("error").getString("message")
    } catch (_: Exception) {
        text.take(300)
    }

    private companion object {
        const val BASE_URL = "https://generativelanguage.googleapis.com"
    }
}
