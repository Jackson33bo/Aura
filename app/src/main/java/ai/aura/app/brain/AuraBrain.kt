package ai.aura.app.brain

import ai.aura.app.AuraSettings
import ai.aura.app.ai.TextProviders
import ai.aura.app.memory.AuraMemory
import ai.aura.app.memory.DrawingEntry
import ai.aura.app.pixel.CANVAS_SIZE
import ai.aura.app.pixel.CanvasDescriber
import ai.aura.app.pixel.PixelEngine
import ai.aura.app.pixel.PixelParser

/**
 * Cerebro de Aura: dibuja por rondas. En cada ronda la IA ve el estado actual del lienzo,
 * devuelve un trozo nuevo o corregido y dice si ya ha terminado. Se detiene al terminar,
 * si una ronda no aporta píxeles o al llegar a [MAX_ROUNDS].
 * No conoce la interfaz; se ejecuta siempre fuera del hilo principal.
 */
class AuraBrain(
    private val memory: AuraMemory,
    private val engine: PixelEngine,
    private val settings: AuraSettings,
) {

    class Outcome(
        val note: String,
        val rounds: Int,
        val received: Int,
        val valid: Int,
        val applied: Int,
        val skipped: Int,
        val entry: DrawingEntry,
    ) {
        val message: String
            get() = buildString {
                if (note.isNotBlank()) append(note).append('\n')
                append("Rondas: ").append(rounds)
                append(" · devueltos: ").append(received)
                append(" · válidos: ").append(valid)
                append(" · aplicados: ").append(applied)
                if (skipped > 0) append(" · omitidos: ").append(skipped)
            }
    }

    fun draw(prompt: String, correction: String? = null): Outcome {
        val provider = TextProviders.create(settings.provider, settings.activeKey, settings.activeModel)
        var note = ""
        var received = 0
        var valid = 0
        var applied = 0
        var skipped = 0
        var rounds = 0
        var finished = false

        for (round in 1..MAX_ROUNDS) {
            rounds = round
            val user = buildString {
                append("Petición: ").append(prompt.trim()).append('\n')
                append("Ronda ").append(round).append(" de ").append(MAX_ROUNDS).append(".\n")
                if (!correction.isNullOrBlank()) {
                    append("Corrección que debes aplicar: ").append(correction.trim()).append('\n')
                }
                append("Estado actual del lienzo: ")
                    .append(CanvasDescriber.describe(engine.snapshot(), CANVAS_SIZE, MAX_LISTED_PIXELS))
                    .append('\n')
                append("Memoria previa:\n").append(memory.contextForPrompt())
            }

            val raw = try {
                provider.complete(SYSTEM_PROMPT, user)
            } catch (e: Exception) {
                memory.addExperience("Llamada a la API fallida en la ronda $round: ${e.message?.take(120)}")
                throw e
            }

            val parsed = try {
                PixelParser.parse(raw)
            } catch (e: Exception) {
                memory.addExperience("Respuesta con formato inválido en la ronda $round: ${e.message?.take(120)}")
                throw e
            }

            // Solo la primera ronda puede borrar el lienzo; las siguientes completan o corrigen.
            val result = engine.apply(parsed.ops, clear = round == 1 && parsed.clear)
            received += parsed.received
            valid += parsed.ops.size
            applied += result.applied
            skipped += result.skipped
            if (parsed.note.isNotBlank()) note = parsed.note

            if (parsed.done) {
                finished = true
                break
            }
            if (parsed.ops.isEmpty()) break
        }

        if (!finished) {
            memory.addExperience("«${prompt.take(60)}» no terminó tras $rounds rondas; revisar el número de píxeles pedidos.")
        }
        if (skipped > 0) {
            memory.addExperience("Se omitieron $skipped píxeles fuera de rango en: ${prompt.take(80)}")
        }
        memory.addExperience("Dibujado «${prompt.take(60)}» en $rounds rondas con $applied píxeles")
        val entry = memory.addDrawing(prompt, applied, engine.snapshot())
        return Outcome(note, rounds, received, valid, applied, skipped, entry)
    }

    private companion object {
        const val MAX_ROUNDS = 6
        const val MAX_LISTED_PIXELS = 1500

        val SYSTEM_PROMPT = """
            Eres Aura, una IA que dibuja píxel a píxel en un lienzo de 128 x 128.
            Decides tú cada coordenada entera x e y (0 a 127) y cada color RGB (0 a 255) de cada píxel.
            No uses imágenes, plantillas ni generadores: emite solo píxeles individuales.
            Recibirás el estado actual del lienzo como lista de píxeles ya dibujados (x,y,#RRGGBB).
            Responde únicamente con un objeto JSON con esta forma:
            {"clear": true, "done": false, "note": "frase corta en español", "operations": [[x, y, r, g, b], ...]}
            Reglas:
            - "operations": hasta 1500 píxeles por ronda. Cada elemento pinta un único píxel nuevo o corregido.
            - Si la petición es un número, un símbolo o una forma concreta, dibújala con claridad y completa: trazos continuos, grosor de al menos 2 píxeles en los trazos principales.
            - "done": true cuando el dibujo pedido esté completo; false si faltan rondas.
            - "clear": true solo en la primera ronda si hay que empezar un lienzo nuevo; en las demás rondas siempre false.
            - No repitas píxeles que ya están bien. Usa la lista del lienzo para completar o corregir.
            - Aplica las correcciones de la memoria y no repitas los errores anotados.
            - Usa enteros dentro del rango indicado.
        """.trimIndent()
    }
}
