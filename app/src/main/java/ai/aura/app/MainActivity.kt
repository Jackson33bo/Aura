package ai.aura.app
import android.app.Activity
import android.os.Bundle
import android.graphics.*
import android.view.View
import android.widget.*
import android.content.Context
import java.util.concurrent.Executors
class MainActivity:Activity() {
 private val worker=Executors.newSingleThreadExecutor()
 private val prefs by lazy{getSharedPreferences("aura",0)}
 private lateinit var engine:PixelEngine; private lateinit var memory:AuraMemory
 private lateinit var canvas:PixelCanvas; private lateinit var prompt:EditText; private lateinit var status:TextView
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);engine=PixelEngine();memory=AuraMemory(this);ui()}
 private fun ui(){
  val root=LinearLayout(this).apply{orientation=1;setPadding(16,16,16,16);setBackgroundColor(0xFF10131D.toInt())}
  root.addView(TextView(this).apply{text="AURA";textSize=26f;gravity=17;setTextColor(0xFF8DEBFF.toInt())})
  status=TextView(this).apply{text="Lienzo 128 × 128 · dibujo píxel a píxel";gravity=17;setTextColor(-1)};root.addView(status)
  canvas=PixelCanvas(this);canvas.setBitmap(engine.bitmap());root.addView(canvas,LinearLayout.LayoutParams(-1,0,1f))
  prompt=EditText(this).apply{hint="¿Qué quieres dibujar?";setTextColor(-1)};root.addView(prompt)
  root.addView(Button(this).apply{text="Dibujar con OpenAI";setOnClickListener{draw()}})
  root.addView(Button(this).apply{text="Ajustes API / modelo";setOnClickListener{settings()}})
  root.addView(Button(this).apply{text="Historial ("+memory.load().length()+")";setOnClickListener{history()}})
  root.addView(Button(this).apply{text="Instalar / comprobar OpenCode";setOnClickListener{status.text=OpenCodeManager(this@MainActivity).setup()}})
  setContentView(root)
 }
 private fun draw(){
  val p=prompt.text.toString().trim();if(p.isEmpty()){status.text="Escribe qué dibujar.";return}
  val key=prefs.getString("key","")?:"";val model=prefs.getString("model","gpt-4.1-mini")?:"gpt-4.1-mini";status.text="Generando instrucciones de píxeles…"
  worker.execute{try{val ops=OpenAIProvider().draw(key,model,p,memory.summary());val n=engine.apply(ops);memory.save(p,ops);val b=engine.bitmap();runOnUiThread{canvas.setBitmap(b);status.text="Listo: "+n+" píxeles aplicados."}}catch(e:Exception){runOnUiThread{status.text="Error: "+(e.message?:"desconocido")}}}
 }
 private fun settings(){
  val box=LinearLayout(this).apply{orientation=1;setPadding(20,8,20,8)}
  val k=EditText(this).apply{hint="OpenAI API Key";inputType=129;setText(prefs.getString("key",""))}
  val m=EditText(this).apply{hint="Modelo (gpt-4.1-mini)";setText(prefs.getString("model","gpt-4.1-mini"))}
  box.addView(k);box.addView(m)
  android.app.AlertDialog.Builder(this).setTitle("Ajustes").setView(box).setPositiveButton("Guardar"){_,_->prefs.edit().putString("key",k.text.toString().trim()).putString("model",m.text.toString().trim()).apply();status.text="Ajustes guardados."}.setNegativeButton("Cancelar",null).show()
 }
 private fun history(){val a=memory.load();val labels=(0 until a.length()).map{a.optJSONObject(it)?.optString("prompt")?:""};android.app.AlertDialog.Builder(this).setTitle("Dibujos guardados").setItems(labels.toTypedArray()){_,i->prompt.setText(labels[i])}.setNegativeButton("Cerrar",null).show()}
 override fun onDestroy(){worker.shutdownNow();super.onDestroy()}
}
private class PixelCanvas(c:Context):View(c){private var bitmap:Bitmap?=null;private val p=Paint().apply{isFilterBitmap=false};fun setBitmap(b:Bitmap){bitmap=b;invalidate()};override fun onDraw(c:Canvas){super.onDraw(c);c.drawColor(0xFF202638.toInt());bitmap?.let{val s=minOf(width,height).toFloat();val x=(width-s)/2;val y=(height-s)/2;c.drawBitmap(it,null,RectF(x,y,x+s,y+s),p)}}}
