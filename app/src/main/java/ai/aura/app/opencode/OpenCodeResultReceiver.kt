package ai.aura.app.opencode

import ai.aura.app.AuraSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Recibe el resultado del script de Termux y guarda el estado de OpenCode. */
class OpenCodeResultReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val settings = AuraSettings(context)
        val result = intent.getBundleExtra("result")
        if (result == null) {
            settings.openCodeState = OpenCodeState.ERROR
            settings.openCodeMessage = "Termux no devolvió resultado."
            return
        }
        val stdout = result.getString("stdout").orEmpty()
        if (stdout.contains("AURA_OPENCODE=installed") || stdout.contains("AURA_OPENCODE=present")) {
            settings.openCodeState = OpenCodeState.READY
            settings.openCodeMessage = ""
        } else {
            settings.openCodeState = OpenCodeState.ERROR
            settings.openCodeMessage = "código ${result.getInt("exitCode", -1)}: ${stdout.takeLast(200)}"
        }
    }
}
