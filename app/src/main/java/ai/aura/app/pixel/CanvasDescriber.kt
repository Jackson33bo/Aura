package ai.aura.app.pixel

/**
 * Describe el lienzo actual como texto compacto para que la IA pueda completarlo o corregirlo.
 * Formato: "x,y,#RRGGBB" por píxel dibujado. Si hay más de [limit], se indica cuántos quedan fuera.
 */
object CanvasDescriber {

    fun describe(pixels: IntArray, size: Int, limit: Int): String {
        val list = StringBuilder()
        var listed = 0
        var total = 0
        for (i in pixels.indices) {
            val argb = pixels[i]
            if (argb == 0) continue
            total++
            if (listed < limit) {
                if (listed > 0) list.append(' ')
                list.append(i % size).append(',').append(i / size).append(",#")
                    .append("%06X".format(argb and 0xFFFFFF))
                listed++
            }
        }
        if (total == 0) return "(lienzo vacío)"
        if (total > listed) list.append(" … y ").append(total - listed).append(" píxeles más sin listar")
        return "Píxeles ya dibujados ($total): $list"
    }
}
