package ai.aura.app

import ai.aura.app.ai.Provider
import ai.aura.app.ai.TextProviders
import ai.aura.app.brain.AuraBrain
import ai.aura.app.memory.AuraMemory
import ai.aura.app.opencode.OpenCodeManager
import ai.aura.app.pixel.CANVAS_SIZE
import ai.aura.app.pixel.PixelEngine
import ai.aura.app.pixel.PixelRenderer
import ai.aura.app.ui.PixelCanvasView
import android.app.Activity
import android.app.AlertDialog
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

private val COLOR_BG = 0xFF10131D.toInt()
private val COLOR_ACCENT = 0xFF8DEBFF.toInt()
private val COLOR_TEXT = 0xFFE6ECFF.toInt()
private val COLOR_MUTED = 0xFF8A93AD.toInt()
private val COLOR_BUBBLE_AURA = 0xFF1E2538.toInt()
private val COLOR_BUBBLE_USER = 0xFF8DEBFF.toInt()
private val COLOR_INK = 0xFF0B1020.toInt()

class MainActivity : Activity() {

    private val worker: ExecutorService = Executors.newSingleThreadExecutor()
    private val buttons = mutableListOf<Button>()
    private var busy = false
    private var lastPrompt: String? = null

    private lateinit var settings: AuraSettings
    private lateinit var memory: AuraMemory
    private lateinit var engine: PixelEngine
    private lateinit var brain: AuraBrain
    private lateinit var opencode: OpenCodeManager
    private lateinit var canvas: PixelCanvasView
    private lateinit var chatBox: LinearLayout
    private lateinit var chatScroll: ScrollView
    private lateinit var input: EditText
    private lateinit var sendButton: Button
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        settings = AuraSettings(this)
        memory = AuraMemory(this)
        engine = PixelEngine()
        brain = AuraBrain(memory, engine, settings)
        opencode = OpenCodeManager(this, settings)
        buildUi()
        canvas.show(engine.snapshot(), CANVAS_SIZE)
        if (!settings.setupDone) showSettings(firstRun = true)
    }

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(COLOR_BG)
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        root.addView(TextView(this).apply {
            text = "AURA"
            textSize = 24f
            setTextColor(COLOR_ACCENT)
            gravity = Gravity.CENTER
        })
        status = TextView(this).apply {
            text = "Lienzo 128 × 128 · dibujo píxel a píxel"
            textSize = 12f
            setTextColor(COLOR_MUTED)
            gravity = Gravity.CENTER
        }
        root.addView(status)

        canvas = PixelCanvasView(this)
        root.addView(
            canvas,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.2f).apply {
                topMargin = dp(8)
                bottomMargin = dp(8)
            }
        )

        chatBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        chatScroll = ScrollView(this).apply { addView(chatBox) }
        root.addView(chatScroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        val inputRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        input = EditText(this).apply {
            hint = "¿Qué quieres dibujar?"
            setTextColor(COLOR_TEXT)
            setHintTextColor(COLOR_MUTED)
            maxLines = 3
        }
        sendButton = Button(this).apply {
            text = "Enviar"
            setOnClickListener { send() }
        }
        inputRow.addView(input, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        inputRow.addView(sendButton, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        root.addView(inputRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        root.addView(
            buttonRow(
                "Deshacer" to { undo() },
                "Corregir" to { correct() },
                "Continuar" to { continueDrawing() },
                "Zoom +" to { canvas.zoomBy(1.25f) },
                "Zoom −" to { canvas.zoomBy(0.8f) },
            )
        )
        root.addView(
            buttonRow(
                "Historial" to { showHistory() },
                "OpenCode" to { openCodeDialog() },
                "Ajustes" to { showSettings(firstRun = false) },
            )
        )
        setContentView(root)
    }

    private fun buttonRow(vararg actions: Pair<String, () -> Unit>): LinearLayout {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for ((label, action) in actions) {
            val button = Button(this).apply {
                text = label
                textSize = 11f
                minWidth = 0
                setOnClickListener { action() }
            }
            buttons += button
            row.addView(button, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        return row
    }

    private fun send() {
        val text = input.text.toString().trim()
        if (text.isEmpty() || !hasKey()) return
        input.setText("")
        lastPrompt = text
        addBubble(text, mine = true)
        runBackground("Dibujando…") { brain.draw(text).message }
    }

    private fun correct() {
        val prompt = lastPrompt
        if (prompt == null) {
            status.text = "Primero dibuja algo."
            return
        }
        if (!hasKey()) return
        val field = EditText(this).apply {
            hint = "Ej.: el sol debe estar arriba a la derecha"
            setTextColor(COLOR_TEXT)
            setHintTextColor(COLOR_MUTED)
        }
        AlertDialog.Builder(this)
            .setTitle("Corregir el último dibujo")
            .setView(field)
            .setPositiveButton("Corregir") { _, _ ->
                val correction = field.text.toString().trim()
                if (correction.isEmpty()) return@setPositiveButton
                addBubble(correction, mine = true)
                runBackground("Corrigiendo…") {
                    memory.addCorrection(correction)
                    brain.draw(prompt, correction).message
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun continueDrawing() {
        if (!hasKey()) return
        val base = lastPrompt ?: "dibujo actual"
        addBubble("Continuar: $base", mine = true)
        runBackground("Continuando…") {
            brain.draw("Continúa el dibujo actual (\"$base\") añadiendo detalles coherentes, sin borrarlo.").message
        }
    }

    private fun undo() {
        status.text = if (engine.undo()) "Último cambio deshecho." else "No hay cambios que deshacer."
        canvas.show(engine.snapshot(), CANVAS_SIZE)
    }

    private fun showHistory() {
        val entries = memory.drawings()
        if (entries.isEmpty()) {
            status.text = "Aún no hay dibujos guardados."
            return
        }
        val labels: Array<CharSequence> = Array(entries.size) { i ->
            "${entries[i].prompt.take(60)}  ·  ${entries[i].applied} px"
        }
        AlertDialog.Builder(this)
            .setTitle("Historial (${entries.size})")
            .setItems(labels) { _, which ->
                val entry = entries[which]
                val pixels = PixelRenderer.readPng(entry.png, CANVAS_SIZE)
                if (pixels == null) {
                    status.text = "No se pudo cargar ese dibujo."
                    return@setItems
                }
                engine.replace(pixels)
                lastPrompt = entry.prompt
                canvas.show(engine.snapshot(), CANVAS_SIZE)
                status.text = "Dibujo restaurado."
            }
            .setNegativeButton("Cerrar", null)
            .show()
    }

    private fun openCodeDialog() {
        AlertDialog.Builder(this)
            .setTitle("OpenCode")
            .setMessage(opencode.describeState())
            .setPositiveButton("Comprobar / instalar") { _, _ -> status.text = opencode.ensureInstalled() }
            .setNegativeButton("Cerrar", null)
            .show()
    }

    private fun showSettings(firstRun: Boolean) {
        var selected = settings.provider
        // Borradores por proveedor: cambiar de proveedor no pierde lo escrito hasta guardar.
        val drafts = mutableMapOf<Provider, Pair<String, String>>()

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
        }
        val providerButton = Button(this).apply { text = "Proveedor: ${selected.label}" }
        val keyField = EditText(this).apply {
            hint = "API Key"
            setText(settings.apiKey(selected))
            setTextColor(COLOR_TEXT)
            setHintTextColor(COLOR_MUTED)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val modelField = EditText(this).apply {
            hint = "Modelo"
            setText(settings.model(selected))
            setTextColor(COLOR_TEXT)
            setHintTextColor(COLOR_MUTED)
        }
        val loadModels = Button(this).apply { text = "Cargar modelos disponibles" }
        val note = TextView(this).apply {
            textSize = 12f
            setTextColor(COLOR_MUTED)
        }
        fun refreshNote() {
            note.text = if (selected == Provider.OPENAI) {
                "OpenAI: la clave se envía solo a api.openai.com y se guarda en este dispositivo."
            } else {
                "Google AI Studio: la clave se envía solo a generativelanguage.googleapis.com y se guarda en este dispositivo."
            }
        }
        refreshNote()
        box.addView(providerButton)
        box.addView(note)
        box.addView(keyField)
        box.addView(modelField)
        box.addView(loadModels)

        providerButton.setOnClickListener {
            drafts[selected] = keyField.text.toString() to modelField.text.toString()
            selected = if (selected == Provider.OPENAI) Provider.GOOGLE else Provider.OPENAI
            providerButton.text = "Proveedor: ${selected.label}"
            val draft = drafts[selected]
            keyField.setText(draft?.first ?: settings.apiKey(selected))
            modelField.setText(draft?.second ?: settings.model(selected))
            refreshNote()
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle(if (firstRun) "Configuración inicial" else "Ajustes")
            .setView(box)
            .setPositiveButton("Guardar") { _, _ ->
                drafts[selected] = keyField.text.toString() to modelField.text.toString()
                for ((provider, draft) in drafts) {
                    settings.setApiKey(provider, draft.first)
                    settings.setModel(provider, draft.second)
                }
                settings.provider = selected
                settings.setupDone = true
                status.text = "Ajustes guardados (${selected.label})."
                // Primera ejecución: instalar/comprobar OpenCode una vez, sin pedirlo dos veces.
                if (firstRun) status.text = opencode.ensureInstalled()
            }
            .setNegativeButton("Cancelar", null)
            .create()
        loadModels.setOnClickListener {
            fetchModels(selected, keyField.text.toString().trim(), modelField)
        }
        dialog.show()
    }

    private fun fetchModels(provider: Provider, key: String, field: EditText) {
        if (key.isBlank()) {
            status.text = "Escribe la API Key de ${provider.label} primero."
            return
        }
        status.text = "Cargando modelos de ${provider.label}…"
        worker.execute {
            // No se lee el EditText aquí: solo se usa la clave ya copiada en el hilo principal.
            val result = runCatching { TextProviders.create(provider, key, settings.model(provider)).listModels() }
            runOnUiThread {
                val models = result.getOrNull()
                if (models == null) {
                    status.text = "No se pudieron cargar los modelos: ${result.exceptionOrNull()?.message}"
                    return@runOnUiThread
                }
                status.text = "${models.size} modelos disponibles."
                val labels: Array<CharSequence> = Array(models.size) { models[it] }
                AlertDialog.Builder(this)
                    .setTitle("Elige un modelo")
                    .setItems(labels) { _, which -> field.setText(models[which]) }
                    .setNegativeButton("Cerrar", null)
                    .show()
            }
        }
    }

    private fun hasKey(): Boolean {
        if (settings.activeKey.isNotBlank()) return true
        status.text = "Configura tu API Key de ${settings.provider.label} en Ajustes."
        showSettings(firstRun = false)
        return false
    }

    /** Ejecuta trabajo de IA fuera del hilo principal; una operación a la vez. */
    private fun runBackground(label: String, job: () -> String) {
        if (busy) {
            status.text = "Espera: hay una operación en curso."
            return
        }
        busy = true
        setBusy(true)
        status.text = label
        worker.execute {
            val reply = try {
                job()
            } catch (e: Exception) {
                "⚠ " + (e.message ?: e.javaClass.simpleName)
            }
            runOnUiThread {
                busy = false
                setBusy(false)
                addBubble(reply, mine = false)
                canvas.show(engine.snapshot(), CANVAS_SIZE)
                status.text = if (reply.startsWith("⚠")) "Error" else "Listo"
            }
        }
    }

    private fun setBusy(on: Boolean) {
        sendButton.isEnabled = !on
        buttons.forEach { it.isEnabled = !on }
    }

    private fun addBubble(message: String, mine: Boolean) {
        val bubble = TextView(this).apply {
            text = message
            textSize = 15f
            setTextColor(if (mine) COLOR_INK else COLOR_TEXT)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = GradientDrawable().apply {
                cornerRadius = dp(14).toFloat()
                setColor(if (mine) COLOR_BUBBLE_USER else COLOR_BUBBLE_AURA)
            }
        }
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = if (mine) Gravity.END else Gravity.START
            topMargin = dp(6)
        }
        chatBox.addView(bubble, params)
        chatScroll.post { chatScroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
