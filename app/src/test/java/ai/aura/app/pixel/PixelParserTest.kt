package ai.aura.app.pixel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PixelParserTest {

    @Test
    fun parsesArrayOperationsWithFlagsAndNote() {
        val parsed = PixelParser.parse(
            """Aquí va: {"clear": true, "note": "Sol", "operations": [[1,2,3,4,5],[6,7,8,9,10]]} fin"""
        )
        assertEquals(true, parsed.clear)
        assertEquals("Sol", parsed.note)
        assertEquals(2, parsed.ops.size)
        assertEquals(PixelOp(6, 7, 8, 9, 10), parsed.ops[1])
    }

    @Test
    fun acceptsObjectOperations() {
        val parsed = PixelParser.parse("""{"operations":[{"x":4,"y":5,"r":10,"g":20,"b":30}]}""")
        assertEquals(PixelOp(4, 5, 10, 20, 30), parsed.ops.single())
        assertEquals(false, parsed.clear)
    }

    @Test
    fun dropsMalformedItemsInsteadOfFailing() {
        val parsed = PixelParser.parse("""{"operations":[[1,2,3],"basura",[1,2,3,4,5]]}""")
        assertEquals(1, parsed.ops.size)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsTextWithoutJson() {
        PixelParser.parse("no hay json aquí")
    }

    @Test
    fun rejectsMissingOperations() {
        val error = runCatching { PixelParser.parse("""{"note":"x"}""") }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
    }
}

class PixelParserRoundTest {

    @Test
    fun reportsReceivedCountAndDoneFlag() {
        val parsed = PixelParser.parse("""{"done": true, "operations": [[1,2,3,4,5],"x",[1,2]]}""")
        assertEquals(3, parsed.received)
        assertEquals(1, parsed.ops.size)
        assertEquals(true, parsed.done)
    }
}
