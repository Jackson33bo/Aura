package ai.aura.app.pixel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CanvasDescriberTest {

    @Test
    fun emptyCanvasIsDescribedAsEmpty() {
        assertEquals("(lienzo vacío)", CanvasDescriber.describe(IntArray(16) { 0 }, 4, 10))
    }

    @Test
    fun listsDrawnPixelsWithCoordinatesAndHexColor() {
        val pixels = IntArray(16) { 0 }
        pixels[1 * 4 + 3] = PixelEngine.argb(255, 0, 0)
        val text = CanvasDescriber.describe(pixels, 4, 10)
        assertTrue(text, text.contains("3,1,#FF0000"))
        assertTrue(text, text.contains("(1)") || text.contains("Píxeles ya dibujados (1)"))
    }

    @Test
    fun reportsPixelsBeyondTheLimit() {
        val pixels = IntArray(16) { PixelEngine.argb(1, 2, 3) }
        val text = CanvasDescriber.describe(pixels, 4, 2)
        assertTrue(text, text.contains("y 14 píxeles más sin listar"))
    }
}
