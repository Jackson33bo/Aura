package ai.aura.app.pixel

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File

/** Puente entre el búfer de píxeles y Android (bitmaps y PNG). */
object PixelRenderer {

    fun toBitmap(pixels: IntArray, size: Int): Bitmap =
        Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)

    fun writePng(pixels: IntArray, size: Int, file: File) {
        val bitmap = toBitmap(pixels, size)
        try {
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        } finally {
            bitmap.recycle()
        }
    }

    fun readPng(file: File, size: Int): IntArray? {
        val bitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return null
        try {
            if (bitmap.width != size || bitmap.height != size) return null
            val pixels = IntArray(size * size)
            bitmap.getPixels(pixels, 0, size, 0, 0, size, size)
            return pixels
        } finally {
            bitmap.recycle()
        }
    }
}
