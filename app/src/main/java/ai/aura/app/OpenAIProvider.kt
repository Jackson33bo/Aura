package ai.aura.app
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
class OpenAIProvider {
 fun draw(key:String,model:String,prompt:String,memory:String):JSONArray {
  require(key.isNotBlank()){"Configura tu API Key de OpenAI."}
  val instruction="Return ONLY JSON {\"operations\":[{\"x\":0,\"y\":0,\"r\":0,\"g\":0,\"b\":0}]}. Each item paints one pixel. Canvas 128x128, integer coordinates 0..127, RGB 0..255, max 1800 items. No markdown. Request: "+prompt+"\nMemory: "+memory
  val body=JSONObject().put("model",model.ifBlank{"gpt-4.1-mini"}).put("messages",JSONArray().put(JSONObject().put("role","user").put("content",instruction))).put("temperature",0.2).put("max_tokens",12000)
  val c=URL("https://api.openai.com/v1/chat/completions").openConnection() as HttpURLConnection
  return try { c.requestMethod="POST"; c.connectTimeout=20000; c.readTimeout=90000; c.doOutput=true; c.setRequestProperty("Authorization","Bearer "+key); c.setRequestProperty("Content-Type","application/json")
   c.outputStream.use{it.write(body.toString().toByteArray())}; val s=if(c.responseCode in 200..299)c.inputStream else c.errorStream; val raw=s.bufferedReader().use{it.readText()}
   if(c.responseCode !in 200..299) throw IllegalStateException("OpenAI "+c.responseCode+": "+raw)
   val text=JSONObject(raw).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
   val start=text.indexOf('{'); val end=text.lastIndexOf('}'); require(start>=0&&end>start){"Respuesta JSON inválida"}
   JSONObject(text.substring(start,end+1)).getJSONArray("operations")
  } finally { c.disconnect() }
 }
}