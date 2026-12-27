package ai.aura.app.pixel

import org.junit.Assert.assertEquals
import org.junit.Test

class PixelEngineTest {

    @Test
    fun appliesOnlyInRangeOperations() {
        val engine = PixelEngine()
        val result = engine.apply(
            listOf(
                PixelOp(0, 0, 255, 0, 0),
                PixelOp(127, 127, 0, 0, 255),
                PixelOp(128, 0, 1, 1, 1),
                PixelOp(-1, 5, 1, 1, 1),
            ),
            clear = false,
        )
        assertEquals(2, result.applied)
        assertEquals(2, result.skipped)
        assertEquals(2, engine.filledCount())
        assertEquals(PixelEngine.argb(255, 0, 0), engine.snapshot()[0])
    }

    @Test
    fun clampsColorChannels() {
        val engine = PixelEngine()
        engine.apply(listOf(PixelOp(1, 1, 300, -5, 12)), clear = false)
        assertEquals(PixelEngine.argb(255, 0, 12), engine.snapshot()[128 + 1])
    }

    @Test
    fun undoRestoresPreviousState() {
        val engine = PixelEngine()
        engine.apply(listOf(PixelOp(3, 3, 9, 9, 9)), clear = false)
        engine.apply(listOf(PixelOp(4, 4, 9, 9, 9)), clear = false)
        assertEquals(2, engine.filledCount())
        assertEquals(true, engine.undo())
        assertEquals(1, engine.filledCount())
    }

    @Test
    fun clearResetsCanvasBeforeApplying() {
        val engine = PixelEngine()
        engine.apply(listOf(PixelOp(0, 0, 1, 1, 1), PixelOp(1, 1, 1, 1, 1)), clear = false)
        engine.apply(listOf(PixelOp(5, 5, 1, 1, 1)), clear = true)
        assertEquals(1, engine.filledCount())
    }

    @Test
    fun capsOperationsPerTurn() {
        val engine = PixelEngine()
        val ops = List(MAX_OPS_PER_TURN + 10) { PixelOp(it % 128, (it / 128) % 128, 1, 2, 3) }
        val result = engine.apply(ops, clear = false)
        assertEquals(MAX_OPS_PER_TURN, result.applied)
        assertEquals(10, result.skipped)
    }
}
