package ai.aura.app.brain

import ai.aura.app.AuraSettings
import ai.aura.app.ai.TextProviders
import ai.aura.app.memory.AuraMemory
import ai.aura.app.memory.DrawingEntry
import ai.aura.app.pixel.PixelEngine
import ai.aura.app.pixel.PixelParser

/**
 * Cerebro de Aura: arma la petición con memoria, consulta al proveedor,
 * valida la respuesta, pinta en el motor y registra lo aprendido.
 * No conoce la interfaz; se ejecuta siempre fuera del hilo principal.
 */
class AuraBrain(
    private val memory: AuraMemory,
    private val engine: PixelEngine,
    private val settings: AuraSettings,
) {

    class Outcome(val note: String, val applied: Int, val skipped: Int, val entry: DrawingEntry) {
        val message: String
            get() = buildString {
                if (note.isNotBlank()) append(note).append('\n')
                append(applied).append(" píxeles aplicados")
                if (skipped > 0) append(" · ").append(skipped).append(" omitidos")
            }
    }

    fun draw(prompt: String, correction: String? = null): Outcome {
        val provider = TextProviders.create(settings.provider, settings.activeKey, settings.activeModel)
        val user = buildString {
            append("Petición: ").append(prompt.trim()).append('\n')
            if (!correction.isNullOrBlank()) {
                append("Corrección que debes aplicar sobre el dibujo anterior: ").append(correction.trim()).append('\n')
            }
            append("Memoria previa:\n").append(memory.contextForPrompt())
        }

        val raw = try {
            provider.complete(SYSTEM_PROMPT, user)
        } catch (e: Exception) {
            memory.addExperience("Llamada a la API fallida: ${e.message?.take(120)}")
            throw e
        }

        val parsed = try {
            PixelParser.parse(raw)
        } catch (e: Exception) {
            memory.addExperience("Respuesta con formato inválido: ${e.message?.take(120)}. Devuelve JSON estricto.")
            throw e
        }

        val result = engine.apply(parsed.ops, parsed.clear)
        val entry = memory.addDrawing(prompt, result.applied, engine.snapshot())
        if (result.skipped > 0) {
            memory.addExperience("Se omitieron ${result.skipped} píxeles fuera de rango en: ${prompt.take(80)}")
        }
        memory.addExperience("Dibujado «${prompt.take(60)}» con ${result.applied} píxeles")
        return Outcome(parsed.note, result.applied, result.skipped, entry)
    }

    private companion object {
        val SYSTEM_PROMPT = """
            Eres Aura, una IA que dibuja píxel a píxel en un lienzo de 128 x 128.
            Decides tú cada coordenada entera x e y (0 a 127) y cada color RGB (0 a 255) de cada píxel.
            No uses imágenes, plantillas ni generadores: emite solo píxeles individuales.
            Responde únicamente con un objeto JSON con esta forma:
            {"clear": true, "note": "frase corta en español", "operations": [[x, y, r, g, b], ...]}
            Reglas:
            - "clear": true para empezar un lienzo nuevo; false solo si la petición pide añadir o completar el dibujo actual.
            - "operations": como máximo 1500 píxeles por respuesta; cada elemento pinta un único píxel.
            - Aplica las correcciones de la memoria y no repitas los errores anotados.
            - Usa enteros dentro del rango indicado.
        """.trimIndent()
    }
}
