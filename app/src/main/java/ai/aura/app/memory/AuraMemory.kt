package ai.aura.app.memory

import ai.aura.app.pixel.CANVAS_SIZE
import ai.aura.app.pixel.PixelRenderer
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class DrawingEntry(val id: String, val prompt: String, val applied: Int, val time: Long, val png: File)

private const val MAX_DRAWINGS = 40
private const val MAX_CORRECTIONS = 100
private const val MAX_EXPERIENCES = 200

/**
 * Memoria persistente en almacenamiento privado de la app:
 * dibujos (PNG + metadatos), correcciones del usuario y experiencias (aciertos y errores).
 * Todo se limita en número para mantener el consumo de disco y de RAM bajo.
 */
class AuraMemory(context: Context) {

    private val store = File(context.filesDir, "aura-memory.json")
    val drawingsDir: File = File(context.filesDir, "drawings").apply { mkdirs() }

    @Synchronized
    fun addDrawing(prompt: String, applied: Int, pixels: IntArray): DrawingEntry {
        val root = load()
        val id = "d" + System.currentTimeMillis()
        val png = File(drawingsDir, "$id.png")
        PixelRenderer.writePng(pixels, CANVAS_SIZE, png)
        val time = System.currentTimeMillis()
        val list = section(root, "drawings")
        list.put(JSONObject().put("id", id).put("prompt", prompt.take(500)).put("applied", applied).put("time", time))
        while (list.length() > MAX_DRAWINGS) {
            val old = list.getJSONObject(0).getString("id")
            File(drawingsDir, "$old.png").delete()
            list.remove(0)
        }
        write(root)
        return DrawingEntry(id, prompt, applied, time, png)
    }

    /** Dibujos del más reciente al más antiguo. */
    @Synchronized
    fun drawings(): List<DrawingEntry> {
        val list = section(load(), "drawings")
        return (0 until list.length()).map { i ->
            val o = list.getJSONObject(i)
            val id = o.getString("id")
            DrawingEntry(id, o.optString("prompt"), o.optInt("applied"), o.optLong("time"), File(drawingsDir, "$id.png"))
        }.reversed()
    }

    @Synchronized
    fun addCorrection(text: String) = append("corrections", text, MAX_CORRECTIONS)

    @Synchronized
    fun addExperience(text: String) = append("experiences", text, MAX_EXPERIENCES)

    /** Resumen compacto que se envía a la IA junto con cada petición. */
    @Synchronized
    fun contextForPrompt(): String {
        val root = load()
        val out = StringBuilder()
        appendRecent(out, "Correcciones del usuario (aplícalas):", section(root, "corrections"), 10, "text")
        appendRecent(out, "Experiencias previas:", section(root, "experiences"), 10, "text")
        appendRecent(out, "Dibujos recientes:", section(root, "drawings"), 5, "prompt")
        return if (out.isEmpty()) "(sin memoria todavía)" else out.toString()
    }

    private fun append(name: String, text: String, max: Int) {
        val root = load()
        val list = section(root, name)
        list.put(JSONObject().put("text", text.take(600)).put("time", System.currentTimeMillis()))
        while (list.length() > max) list.remove(0)
        write(root)
    }

    private fun appendRecent(out: StringBuilder, title: String, list: JSONArray, take: Int, key: String) {
        val start = maxOf(0, list.length() - take)
        if (start >= list.length()) return
        out.append(title).append('\n')
        for (i in start until list.length()) {
            out.append("- ").append(list.getJSONObject(i).optString(key)).append('\n')
        }
    }

    private fun section(root: JSONObject, name: String): JSONArray =
        root.optJSONArray(name) ?: JSONArray().also { root.put(name, it) }

    private fun load(): JSONObject = try {
        if (store.exists()) JSONObject(store.readText()) else JSONObject()
    } catch (_: Exception) {
        JSONObject()
    }

    private fun write(root: JSONObject) {
        store.writeText(root.toString())
    }
}
