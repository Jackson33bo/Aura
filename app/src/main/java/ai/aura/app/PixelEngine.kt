package ai.aura.app
import android.graphics.Bitmap
import org.json.JSONArray
class PixelEngine(private val width:Int=128, private val height:Int=128) {
 private val pixels=IntArray(width*height){-1}
 fun apply(ops:JSONArray):Int { var n=0
  for(i in 0 until minOf(ops.length(),8192)) { val o=ops.optJSONObject(i)?:continue
   val x=o.optInt("x",-1); val y=o.optInt("y",-1); if(x !in 0 until width || y !in 0 until height) continue
   val r=o.optInt("r").coerceIn(0,255); val g=o.optInt("g").coerceIn(0,255); val b=o.optInt("b").coerceIn(0,255)
   pixels[y*width+x]=(255 shl 24) or (r shl 16) or (g shl 8) or b; n++
  }; return n
 }
 fun bitmap()=Bitmap.createBitmap(pixels,width,height,Bitmap.Config.ARGB_8888)
}