package ai.aura.app.ui

import ai.aura.app.pixel.PixelRenderer
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View

/**
 * Lienzo ampliable: pellizco para hacer zoom, arrastre con un dedo para desplazarse.
 * Usa muestreo de vecino más cercano para que los píxeles se vean nítidos.
 */
class PixelCanvasView(context: Context) : View(context) {

    private var bitmap: Bitmap? = null
    private val bitmapPaint = Paint().apply { isFilterBitmap = false }
    private var scale = 1f
    private var offsetX = 0f
    private var offsetY = 0f
    private var lastX = 0f
    private var lastY = 0f

    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                zoomBy(detector.scaleFactor)
                return true
            }
        }
    )

    fun show(pixels: IntArray, size: Int) {
        val fresh = PixelRenderer.toBitmap(pixels, size)
        bitmap?.recycle()
        bitmap = fresh
        invalidate()
    }

    fun zoomBy(factor: Float) {
        scale = (scale * factor).coerceIn(MIN_SCALE, MAX_SCALE)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(BACKGROUND)
        val bmp = bitmap ?: return
        val side = minOf(width, height).toFloat() * scale
        val left = (width - side) / 2f + offsetX
        val top = (height - side) / 2f + offsetY
        canvas.drawBitmap(bmp, null, RectF(left, top, left + side, top + side), bitmapPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_UP -> {
                lastX = event.x
                lastY = event.y
            }
            MotionEvent.ACTION_MOVE -> if (!scaleDetector.isInProgress && event.pointerCount == 1) {
                offsetX += event.x - lastX
                offsetY += event.y - lastY
                lastX = event.x
                lastY = event.y
                invalidate()
            }
        }
        return true
    }

    private companion object {
        const val MIN_SCALE = 1f
        const val MAX_SCALE = 12f
        val BACKGROUND = 0xFF0E1220.toInt()
    }
}
