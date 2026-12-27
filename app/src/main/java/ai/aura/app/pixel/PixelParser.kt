package ai.aura.app.pixel

import org.json.JSONArray
import org.json.JSONObject

/**
 * Resultado de interpretar una ronda.
 * [received] es el número de elementos que devolvió el modelo; [ops] son los válidos.
 * [done] indica que el modelo considera el dibujo terminado.
 */
data class ParsedDrawing(
    val ops: List<PixelOp>,
    val clear: Boolean,
    val note: String,
    val received: Int,
    val done: Boolean,
)

/**
 * Convierte la respuesta de la IA en operaciones de píxel.
 * Acepta cada píxel como [x,y,r,g,b] o como objeto {"x":..,"y":..,"r":..,"g":..,"b":..}.
 * Los elementos mal formados se descartan en vez de invalidar toda la respuesta.
 */
object PixelParser {

    fun parse(text: String): ParsedDrawing {
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        require(start >= 0 && end > start) { "La respuesta no contiene JSON válido." }
        val root = JSONObject(text.substring(start, end + 1))
        val array = root.optJSONArray("operations")
            ?: throw IllegalArgumentException("Falta el campo 'operations'.")

        val ops = ArrayList<PixelOp>(array.length())
        for (i in 0 until array.length()) {
            when (val item = array.opt(i)) {
                is JSONArray -> if (item.length() >= 5) {
                    ops.add(PixelOp(item.optInt(0, -1), item.optInt(1, -1), item.optInt(2), item.optInt(3), item.optInt(4)))
                }
                is JSONObject -> ops.add(
                    PixelOp(item.optInt("x", -1), item.optInt("y", -1), item.optInt("r"), item.optInt("g"), item.optInt("b"))
                )
            }
        }
        return ParsedDrawing(
            ops = ops,
            clear = root.optBoolean("clear", false),
            note = root.optString("note", ""),
            received = array.length(),
            done = root.optBoolean("done", false),
        )
    }
}
