package com.myownai.mobile

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.LogSeverity
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.runBlocking
import java.io.File
import java.util.concurrent.Executors

/**
 * Local-only chat. Model files are imported by the user and inference runs on this device.
 * This screen deliberately contains no network client or AI-server endpoint.
 */
class LocalChatActivity : Activity() {
    private val bg = Color.rgb(8, 9, 13)
    private val panel = Color.rgb(20, 23, 32)
    private val gold = Color.rgb(255, 200, 87)
    private val muted = Color.rgb(154, 163, 178)
    private val worker = Executors.newSingleThreadExecutor()
    private var engine: Engine? = null
    private var conversation: Conversation? = null
    private lateinit var transcript: TextView
    private lateinit var status: TextView
    private lateinit var input: EditText
    private lateinit var sendButton: Button
    private lateinit var importButton: Button
    private var busy = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        val saved = File(filesDir, "models/assistant.litertlm")
        if (saved.isFile && saved.length() > 0L) initializeModel(saved)
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(16))
            setBackgroundColor(bg)
        }
        val title = TextView(this).apply {
            text = "LOCAL AI CHAT"
            textSize = 22f
            setTextColor(Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        root.addView(title)
        val subtitle = TextView(this).apply {
            text = "On-device inference · No AI server · No external AI API"
            textSize = 12f
            setTextColor(gold)
            setPadding(0, dp(5), 0, dp(12))
        }
        root.addView(subtitle)
        status = TextView(this).apply {
            text = "Import a compatible .litertlm model to begin."
            textSize = 13f
            setTextColor(muted)
            setPadding(0, dp(4), 0, dp(10))
        }
        root.addView(status)
        importButton = Button(this).apply {
            text = "IMPORT LOCAL MODEL"
            isAllCaps = false
            setOnClickListener { chooseModel() }
        }
        root.addView(importButton, LinearLayout.LayoutParams(-1, dp(48)))
        val scroll = ScrollView(this).apply {
            setBackgroundColor(panel)
            isFillViewport = true
        }
        transcript = TextView(this).apply {
            text = "MY OWN AI\nYour messages and model responses stay on this phone.\n"
            textSize = 15f
            setTextColor(Color.WHITE)
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }
        scroll.addView(transcript)
        val scrollParams = LinearLayout.LayoutParams(-1, 0, 1f)
        scrollParams.topMargin = dp(12)
        root.addView(scroll, scrollParams)
        input = EditText(this).apply {
            hint = "Write your message…"
            setHintTextColor(muted)
            setTextColor(Color.WHITE)
            textSize = 15f
            setPadding(dp(14), dp(10), dp(14), dp(10))
            setBackgroundColor(panel)
        }
        val inputParams = LinearLayout.LayoutParams(-1, dp(54))
        inputParams.topMargin = dp(12)
        root.addView(input, inputParams)
        sendButton = Button(this).apply {
            text = "SEND TO LOCAL AI"
            isAllCaps = false
            isEnabled = false
            setOnClickListener { sendMessage() }
        }
        val sendParams = LinearLayout.LayoutParams(-1, dp(50))
        sendParams.topMargin = dp(8)
        root.addView(sendButton, sendParams)
        setContentView(root)
    }

    private fun chooseModel() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/octet-stream", "application/x-binary"))
        }
        startActivityForResult(intent, REQUEST_MODEL)
    }

    @Deprecated("Uses the platform document picker for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_MODEL || resultCode != RESULT_OK) return
        val uri: Uri = data?.data ?: return
        status.text = "Copying model into private app storage…"
        sendButton.isEnabled = false
        worker.execute {
            try {
                val dir = File(filesDir, "models").apply { mkdirs() }
                val target = File(dir, "assistant.litertlm")
                contentResolver.openInputStream(uri).use { source ->
                    requireNotNull(source) { "Could not read the selected model file." }
                    target.outputStream().use { destination -> source.copyTo(destination) }
                }
                if (target.length() == 0L) throw IllegalStateException("The selected model file is empty.")
                runOnUiThread { initializeModel(target) }
            } catch (error: Exception) {
                runOnUiThread {
                    status.text = "Model import failed: ${error.message ?: "unknown error"}"
                }
            }
        }
    }

    private fun initializeModel(modelFile: File) {
        status.text = "Loading model on this phone. First load may take time…"
        importButton.isEnabled = false
        sendButton.isEnabled = false
        worker.execute {
            try {
                Engine.setNativeMinLogSeverity(LogSeverity.ERROR)
                val newEngine = Engine(
                    EngineConfig(
                        modelPath = modelFile.absolutePath,
                        backend = Backend.CPU(),
                        cacheDir = cacheDir.absolutePath
                    )
                )
                newEngine.initialize()
                val newConversation = newEngine.createConversation(
                    ConversationConfig(
                        systemInstruction = Contents.of(
                            "You are MY OWN AI, a helpful, honest, privacy-focused assistant. " +
                            "Answer clearly and safely. Do not claim internet access when offline."
                        )
                    )
                )
                engine?.close()
                engine = newEngine
                conversation = newConversation
                runOnUiThread {
                    status.text = "Model ready · Running locally on this phone"
                    sendButton.isEnabled = true
                    importButton.isEnabled = true
                    appendText("\n[System] Local model loaded successfully.\n")
                }
            } catch (error: Exception) {
                runOnUiThread {
                    status.text = "Could not load this model: ${error.message ?: "unknown error"}. Try a supported LiteRT-LM model."
                    importButton.isEnabled = true
                }
            }
        }
    }

    private fun sendMessage() {
        val prompt = input.text.toString().trim()
        val activeConversation = conversation
        if (prompt.isEmpty() || activeConversation == null || busy) return
        input.text.clear()
        busy = true
        sendButton.isEnabled = false
        appendText("\nYou: $prompt\nMY OWN AI: ")
        worker.execute {
            try {
                runBlocking {
                    activeConversation.sendMessageAsync(prompt).collect { message ->
                        val chunk = message.toString()
                        runOnUiThread { appendText(chunk) }
                    }
                }
                runOnUiThread {
                    appendText("\n")
                    busy = false
                    sendButton.isEnabled = true
                }
            } catch (error: Exception) {
                runOnUiThread {
                    appendText("\n[Local model error: ${error.message ?: "unknown error"}]\n")
                    busy = false
                    sendButton.isEnabled = true
                }
            }
        }
    }

    private fun appendText(value: String) {
        transcript.append(value)
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()

    override fun onDestroy() {
        worker.execute {
            try { conversation?.close() } catch (_: Exception) { }
            try { engine?.close() } catch (_: Exception) { }
        }
        worker.shutdown()
        super.onDestroy()
    }

    companion object {
        private const val REQUEST_MODEL = 710
    }
}
