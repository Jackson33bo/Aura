package ai.aura.app.pixel

const val CANVAS_SIZE = 128

/** Límite duro de operaciones que se aplican por respuesta de la IA. */
const val MAX_OPS_PER_TURN = 8192

private const val UNDO_LIMIT = 8

/** Una operación: la IA decide la coordenada y el color de cada píxel. */
data class PixelOp(val x: Int, val y: Int, val r: Int, val g: Int, val b: Int)

data class ApplyResult(val applied: Int, val skipped: Int, val cleared: Boolean)

/**
 * Motor de píxeles propio. Guarda un búfer ARGB de [size]x[size] y solo acepta
 * operaciones de píxel individual; no hay primitivas de dibujo ni modelos visuales.
 * Todos los accesos están sincronizados porque la IA trabaja en un hilo secundario.
 */
class PixelEngine(val size: Int = CANVAS_SIZE) {

    private var pixels = IntArray(size * size)
    private val undoStack = ArrayDeque<IntArray>()

    @Synchronized
    fun snapshot(): IntArray = pixels.copyOf()

    @Synchronized
    fun filledCount(): Int = pixels.count { it != 0 }

    @Synchronized
    fun apply(ops: List<PixelOp>, clear: Boolean): ApplyResult {
        pushUndo()
        if (clear) pixels.fill(0)
        val limit = minOf(ops.size, MAX_OPS_PER_TURN)
        var applied = 0
        for (i in 0 until limit) {
            val op = ops[i]
            if (op.x !in 0 until size || op.y !in 0 until size) continue
            pixels[op.y * size + op.x] = argb(op.r, op.g, op.b)
            applied++
        }
        return ApplyResult(applied = applied, skipped = ops.size - applied, cleared = clear)
    }

    @Synchronized
    fun undo(): Boolean {
        if (undoStack.isEmpty()) return false
        pixels = undoStack.removeLast()
        return true
    }

    /** Restaura un dibujo guardado (por ejemplo, desde el historial). */
    @Synchronized
    fun replace(source: IntArray) {
        require(source.size == size * size) { "Tamaño de dibujo incompatible." }
        pushUndo()
        pixels = source.copyOf()
    }

    private fun pushUndo() {
        undoStack.addLast(pixels.copyOf())
        while (undoStack.size > UNDO_LIMIT) undoStack.removeFirst()
    }

    companion object {
        /** Empaqueta un color opaco en ARGB. Los valores fuera de 0..255 se recortan. */
        fun argb(r: Int, g: Int, b: Int): Int =
            (0xFF shl 24) or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)
    }
}
