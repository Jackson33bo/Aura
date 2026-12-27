package ai.aura.app.opencode

import ai.aura.app.AuraSettings
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

enum class OpenCodeState {
    NOT_CHECKED, PENDING, READY, ERROR;

    companion object {
        fun fromName(name: String?): OpenCodeState = entries.firstOrNull { it.name == name } ?: NOT_CHECKED
    }
}

/**
 * Gestiona OpenCode (`opencode`, la herramienta de programación por agentes).
 * No tiene relación con OpenAI Codex.
 *
 * Estrategia de instalación, similar a la de Buddy:
 *  - se ejecuta una vez durante la configuración inicial y también bajo demanda;
 *  - el script comprueba primero `command -v opencode` y solo instala si falta;
 *  - Termux conserva su almacenamiento entre reinicios, así que la instalación persiste.
 * Aura no puede ejecutar binarios por sí misma en Android, por eso delega en Termux
 * (RUN_COMMAND, en segundo plano) y recibe el resultado por un PendingIntent.
 */
class OpenCodeManager(private val context: Context, private val settings: AuraSettings) {

    fun describeState(): String = when (settings.openCodeState) {
        OpenCodeState.NOT_CHECKED -> "Aún no se ha comprobado OpenCode."
        OpenCodeState.PENDING -> "Comprobación enviada a Termux. Espera a que termine."
        OpenCodeState.READY -> "OpenCode está instalado en Termux."
        OpenCodeState.ERROR -> "Último resultado con error: ${settings.openCodeMessage}"
    }

    fun ensureInstalled(): String {
        if (context.packageManager.getLaunchIntentForPackage(TERMUX_PACKAGE) == null) {
            fail("Termux no está instalado.")
            return "Termux no está instalado. Instálalo, ábrelo una vez y vuelve a intentarlo."
        }

        val callback = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, OpenCodeResultReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
        val intent = Intent(RUN_COMMAND_ACTION)
            .setClassName(TERMUX_PACKAGE, TERMUX_SERVICE)
            .putExtra("com.termux.RUN_COMMAND_PATH", TERMUX_SH)
            .putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arrayOf("-c", CHECK_AND_INSTALL))
            .putExtra("com.termux.RUN_COMMAND_WORKDIR", TERMUX_HOME)
            .putExtra("com.termux.RUN_COMMAND_BACKGROUND", true)
            .putExtra("com.termux.RUN_COMMAND_PENDING_INTENT", callback)

        return try {
            context.startService(intent)
            settings.openCodeState = OpenCodeState.PENDING
            settings.openCodeMessage = ""
            "Enviado a Termux: comprobará si OpenCode existe y lo instalará solo si falta."
        } catch (e: Exception) {
            fail(e.message.orEmpty())
            "Termux rechazó la petición. Activa 'allow-external-apps' en ~/.termux/termux.properties."
        }
    }

    private fun fail(message: String) {
        settings.openCodeState = OpenCodeState.ERROR
        settings.openCodeMessage = message
    }

    private companion object {
        const val TERMUX_PACKAGE = "com.termux"
        const val TERMUX_SERVICE = "com.termux.app.RunCommandService"
        const val RUN_COMMAND_ACTION = "com.termux.RUN_COMMAND"
        const val TERMUX_SH = "/data/data/com.termux/files/usr/bin/sh"
        const val TERMUX_HOME = "/data/data/com.termux/files/home"
        const val REQUEST_CODE = 4107

        const val CHECK_AND_INSTALL =
            "if command -v opencode >/dev/null 2>&1; then echo AURA_OPENCODE=present; exit 0; fi; " +
                "pkg update -y >/dev/null 2>&1; pkg install -y opencode; " +
                "if command -v opencode >/dev/null 2>&1; then echo AURA_OPENCODE=installed; " +
                "else echo AURA_OPENCODE=failed; exit 1; fi"
    }
}
