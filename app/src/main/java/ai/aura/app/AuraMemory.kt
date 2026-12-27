package ai.aura.app
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
class AuraMemory(c:Context) {
 private val f=File(c.filesDir,"aura-memory.json")
 @Synchronized fun load()=try { if(f.exists()) JSONArray(f.readText()) else JSONArray() } catch(_:Exception){JSONArray()}
 @Synchronized fun save(prompt:String,ops:JSONArray) { val a=load(); a.put(JSONObject().put("prompt",prompt.take(1000)).put("operations",ops).put("time",System.currentTimeMillis())); while(a.length()>40)a.remove(0); f.writeText(a.toString()) }
 fun summary():String { val a=load(); return (maxOf(0,a.length()-5) until a.length()).joinToString("\n"){a.optJSONObject(it)?.optString("prompt")?:""} }
}