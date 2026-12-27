package ai.aura.app.ai

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class OpenAIException(message: String) : IOException(message)

/**
 * Proveedor OpenAI: solo texto. Usa Chat Completions con salida JSON y listado de modelos.
 * No usa endpoints de imagen ni modelos visuales.
 */
class OpenAIProvider(private val apiKey: String, private val model: String) : TextModelProvider {

    override fun complete(system: String, user: String): String {
        require(apiKey.isNotBlank()) { "Configura tu API Key de OpenAI en Ajustes." }
        val body = JSONObject()
            .put("model", model)
            .put(
                "messages",
                JSONArray()
                    .put(JSONObject().put("role", "system").put("content", system))
                    .put(JSONObject().put("role", "user").put("content", user))
            )
            .put("response_format", JSONObject().put("type", "json_object"))
            .put("max_completion_tokens", 16000)
        // Los modelos de razonamiento (o-series) no admiten temperature.
        if (!model.startsWith("o")) body.put("temperature", 0.3)

        val raw = request("POST", "/v1/chat/completions", body.toString())
        return JSONObject(raw)
            .getJSONArray("choices").getJSONObject(0)
            .getJSONObject("message").getString("content")
    }

    /** Modelos de texto de chat disponibles para esta clave. */
    override fun listModels(): List<String> {
        val data = JSONObject(request("GET", "/v1/models", null)).getJSONArray("data")
        val ids = ArrayList<String>()
        for (i in 0 until data.length()) {
            val id = data.getJSONObject(i).getString("id")
            if (id.startsWith("gpt-") || Regex("^o\\d").containsMatchIn(id)) ids.add(id)
        }
        return ids.sorted()
    }

    private fun request(method: String, path: String, body: String?): String {
        val connection = URL(BASE_URL + path).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = 20_000
            connection.readTimeout = 240_000
            connection.setRequestProperty("Authorization", "Bearer $apiKey")
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw OpenAIException("OpenAI $code: ${extractError(text)}")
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
        const val BASE_URL = "https://api.openai.com"
    }
}
