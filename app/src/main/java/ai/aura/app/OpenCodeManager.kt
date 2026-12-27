package ai.aura.app
import android.content.Context
import android.content.Intent
class OpenCodeManager(private val c:Context) {
 fun setup():String {
  if(c.packageManager.getLaunchIntentForPackage("com.termux")==null) return "Termux no está instalado. Instálalo y ábrelo una vez para configurar OpenCode."
  return try {
   val i=Intent("com.termux.RUN_COMMAND").apply {
    setClassName("com.termux","com.termux.app.RunCommandService")
    putExtra("com.termux.RUN_COMMAND_PATH","/data/data/com.termux/files/usr/bin/sh")
    putExtra("com.termux.RUN_COMMAND_ARGUMENTS",arrayOf("-lc","if command -v opencode >/dev/null 2>&1; then echo 'OpenCode ya existe'; else pkg update -y && pkg install -y opencode; fi"))
    putExtra("com.termux.RUN_COMMAND_WORKDIR","/data/data/com.termux/files/home")
    putExtra("com.termux.RUN_COMMAND_BACKGROUND",true)
   }; c.startService(i)
   "Petición enviada a Termux. Comprobará primero si opencode existe y solo instalará si falta. Confirma el resultado en Termux."
  } catch(e:Exception) { "Termux rechazó la petición: "+(e.message?: "error")+". Habilita RUN_COMMAND para aplicaciones externas." }
 }
}