package id.gia.assistant

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.RecognitionListener
import android.speech.tts.TextToSpeech
import android.graphics.Color
import android.os.Bundle
import android.os.StatFs
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import dev.ffmpegkit.llama.Llama
import dev.ffmpegkit.llama.LlamaConfig
import dev.ffmpegkit.llama.LlamaModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import kotlin.coroutines.coroutineContext

class LocalAiActivity : Activity() {
    companion object {
        private const val MODEL_NAME = "Qwen2.5-1.5B-Instruct-Q4_K_M.gguf"
        private const val MODEL_URL = "https://huggingface.co/bartowski/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/Qwen2.5-1.5B-Instruct-Q4_K_M.gguf"
        private const val MODEL_SHA256 = "1adf0b11065d8ad2e8123ea110d1ec956dab4ab038eab665614adba04b6c3370"
        private const val MIN_MODEL_BYTES = 850_000_000L
        private const val MAX_MODEL_BYTES = 1_300_000_000L
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val modelFile: File get() = File(File(filesDir, "models"), MODEL_NAME)
    @Volatile private var activeDownload: HttpURLConnection? = null
    private var loadedModel: LlamaModel? = null
    private var downloadButton: Button? = null
    private var loadButton: Button? = null
    private var sendButton: Button? = null
    private var voiceButton: Button? = null
    private var speakButton: Button? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var ttsReady = false
    private var saveTaskButton: Button? = null
    private var lastResponseText: String = ""
    private val controlBridge by lazy { GiaControlBridge(this) }
    private var statusView: TextView? = null
    private var chatView: TextView? = null
    private var inputView: EditText? = null
    private val history = StringBuilder()
    private val chatPrefs by lazy { getSharedPreferences("gia_local_chat_v1", MODE_PRIVATE) }
    private var busy = false
    private var inBackground = false
    private var autonomyWebView: WebView? = null
    @Volatile private var workspaceContext: String = "{}"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        restoreChatHistory()
        refreshStatus()
    }

    private fun restoreChatHistory() {
        val saved = chatPrefs.getString("history", "").orEmpty()
        if (saved.isNotBlank()) {
            history.append(saved)
            chatView?.text = saved
        }
        lastResponseText = chatPrefs.getString("last_response", "").orEmpty()
        saveTaskButton?.isEnabled = lastResponseText.isNotBlank()
    }

    private fun persistChatHistory() {
        // Keep a small bounded transcript so storage use stays predictable on this phone.
        if (history.length > 6000) history.delete(0, history.length - 6000)
        chatPrefs.edit()
            .putString("history", history.toString())
            .putString("last_response", lastResponseText)
            .apply()
    }

    private fun buildScreen() {
        val root = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(Color.rgb(8, 18, 32))
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(24))
        }
        content.addView(TextView(this).apply {
            text = "GIA • OTAK LOKAL"
            textSize = 23f
            setTextColor(Color.WHITE)
        })
        statusView = TextView(this).apply {
            text = "AI lokal berjalan di perangkat"
            textSize = 13f
            setTextColor(Color.rgb(183, 202, 222))
            setPadding(0, dp(10), 0, dp(10))
        }
        content.addView(statusView)
        content.addView(TextView(this).apply {
            text = "Model Qwen 1.5B • sekitar 986 MB • CPU/ARM64. Unduh sekali melalui Wi-Fi. Setelah model dimuat, percakapan dapat berjalan tanpa internet."
            textSize = 12f
            setTextColor(Color.rgb(244, 216, 164))
            setPadding(0, 0, 0, dp(8))
        })
        downloadButton = Button(this).apply {
            text = "1. Unduh model AI (±986 MB)"
            setOnClickListener { downloadModel() }
        }
        content.addView(downloadButton)
        loadButton = Button(this).apply {
            text = "2. Muat model ke memori HP"
            setOnClickListener { loadModel() }
        }
        content.addView(loadButton)
        chatView = TextView(this).apply {
            text = "Halo kawan! Setelah model selesai diunduh dan dimuat, kamu bisa mengobrol dengan GIA tanpa koneksi internet."
            textSize = 15f
            setTextColor(Color.WHITE)
            setPadding(dp(4), dp(12), dp(4), dp(12))
        }
        val scroll = ScrollView(this).apply {
            addView(chatView, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ))
        }
        content.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(240)
        ))
        inputView = EditText(this).apply {
            hint = "Tulis pesan untuk GIA"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            minLines = 2
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        content.addView(inputView)
        sendButton = Button(this).apply {
            text = "Kirim pesan"
            setOnClickListener { sendMessage() }
        }
        content.addView(sendButton)
        voiceButton = Button(this).apply {
            text = "🎙 Bicara ke GIA"
            setOnClickListener { startVoiceInput() }
        }
        content.addView(voiceButton)
        speakButton = Button(this).apply {
            text = "🔊 Bacakan jawaban GIA"
            isEnabled = false
            setOnClickListener {
                val text = lastResponseText.trim()
                if (text.isNotEmpty() && ttsReady) {
                    textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "gia-last-answer")
                } else {
                    Toast.makeText(this@LocalAiActivity, "Suara sistem belum siap.", Toast.LENGTH_SHORT).show()
                }
            }
        }
        content.addView(speakButton)
        textToSpeech = TextToSpeech(this) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (ttsReady) {
                val languageStatus = textToSpeech?.setLanguage(Locale("id", "ID"))
                ttsReady = languageStatus != TextToSpeech.LANG_MISSING_DATA &&
                    languageStatus != TextToSpeech.LANG_NOT_SUPPORTED
            }
            speakButton?.isEnabled = ttsReady && lastResponseText.isNotBlank()
        }
        saveTaskButton = Button(this).apply {
            text = "Simpan jawaban sebagai tugas"
            isEnabled = false
            setOnClickListener {
                val detail = lastResponseText.trim()
                if (detail.isNotEmpty()) {
                    val id = controlBridge.addWorkItem("Rencana dari GIA", detail, true)
                    if (id.isNotEmpty()) {
                        statusView?.text = "Rencana disimpan ke Pusat Kendali dan menunggu persetujuan."
                        Toast.makeText(this@LocalAiActivity, "Rencana masuk ke Pusat Kendali.", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(this@LocalAiActivity, "Rencana gagal disimpan.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        content.addView(saveTaskButton)
        content.addView(TextView(this).apply {
            text = "PUSAT KENDALI TERPADU"
            textSize = 20f
            setTextColor(Color.WHITE)
            setPadding(0, dp(22), 0, dp(8))
        })
        content.addView(TextView(this).apply {
            text = "Rencana, riset, proyek, dan catatan GIA terhubung dengan percakapan AI lokal di layar yang sama."
            textSize = 12f
            setTextColor(Color.rgb(183, 202, 222))
            setPadding(0, 0, 0, dp(8))
        })
        autonomyWebView = WebView(this)
        val workspaceWebView = autonomyWebView!!
        val webSettings = workspaceWebView.settings
        webSettings.javaScriptEnabled = true
        webSettings.domStorageEnabled = true
        webSettings.databaseEnabled = true
        webSettings.allowFileAccess = true
        webSettings.allowContentAccess = false
        webSettings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        workspaceWebView.webViewClient = WebViewClient()
        workspaceWebView.webChromeClient = WebChromeClient()
        workspaceWebView.addJavascriptInterface(this, "GIAChatContext")
        workspaceWebView.addJavascriptInterface(controlBridge, "GIAControl")
        workspaceWebView.addJavascriptInterface(GiaAutonomyEngine(this), "GIA")
        workspaceWebView.addJavascriptInterface(GiaBackupBridge(this), "GIABackup")
        content.addView(workspaceWebView, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(760)
        ))
        workspaceWebView.loadUrl("file:///android_asset/index.html")
        root.addView(content)
        setContentView(root)
    }

    private fun downloadModel() {
        if (busy) return
        AlertDialog.Builder(this)
            .setTitle("Unduh model AI GIA")
            .setMessage("Ukuran model sekitar 986 MB. Disarankan memakai Wi-Fi dan memastikan ruang kosong minimal 1,2 GB. Model hanya diunduh setelah kamu menyetujui. Lanjutkan?")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Lanjutkan") { _, _ -> startModelDownload() }
            .show()
    }

    private fun startModelDownload() {
        if (busy) return
        busy = true
        setControlsEnabled(false)
        statusView?.text = "Menghubungkan ke Hugging Face dan mengunduh model..."
        scope.launch {
            val tempFile = File(modelFile.parentFile, "$MODEL_NAME.part")
            try {
                withContext(Dispatchers.IO) {
                    modelFile.parentFile?.mkdirs()
                    val freeBytes = StatFs(filesDir.absolutePath).availableBytes
                    if (freeBytes < 1_200_000_000L) {
                        error("Ruang kosong kurang dari 1,2 GB. Hapus file yang tidak diperlukan lalu coba lagi.")
                    }
                    val connection = (URL(MODEL_URL).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 20_000
                        readTimeout = 120_000
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "GIA-Android/1.1")
                    }
                    activeDownload = connection
                    try {
                        connection.connect()
                        val response = connection.responseCode
                        if (response !in 200..299) error("Server model memberi HTTP $response.")
                        val total = connection.contentLengthLong
                        if (total > MAX_MODEL_BYTES) error("Ukuran file melebihi batas aman.")
                        if (total in 1L until MIN_MODEL_BYTES) error("Ukuran model tidak sesuai. Unduhan dibatalkan.")
                        val digest = MessageDigest.getInstance("SHA-256")
                        var received = 0L
                        var lastUpdate = 0L
                        val buffer = ByteArray(256 * 1024)
                        connection.inputStream.use { input ->
                            FileOutputStream(tempFile, false).use { output ->
                                while (true) {
                                    coroutineContext.ensureActive()
                                    val count = input.read(buffer)
                                    if (count < 0) break
                                    output.write(buffer, 0, count)
                                    digest.update(buffer, 0, count)
                                    received += count
                                    if (received - lastUpdate >= 8 * 1024 * 1024) {
                                        lastUpdate = received
                                        val current = received
                                        withContext(Dispatchers.Main) {
                                            statusView?.text = if (total > 0) {
                                                "Unduhan model: ${current * 100 / total}%"
                                            } else {
                                                "Model terunduh: ${current / (1024 * 1024)} MB"
                                            }
                                        }
                                    }
                                    if (received > MAX_MODEL_BYTES) error("Ukuran unduhan melebihi batas aman.")
                                }
                            }
                        }
                        if (received < MIN_MODEL_BYTES) error("File model terlalu kecil atau unduhan terputus.")
                        if (total > 0 && received != total) error("Unduhan belum lengkap.")
                        val actualHash = digest.digest().joinToString("") {
                            String.format(Locale.US, "%02x", it.toInt() and 0xff)
                        }
                        if (!actualHash.equals(MODEL_SHA256, ignoreCase = true)) {
                            error("Pemeriksaan SHA-256 gagal. Model tidak akan dipakai.")
                        }
                        // Keep the existing verified model until the new file is safely in place.
                        val backupFile = File(modelFile.parentFile, "$MODEL_NAME.previous")
                        if (backupFile.exists() && !backupFile.delete()) {
                            error("Cadangan model sebelumnya tidak dapat dibersihkan; model lama tetap aman.")
                        }
                        val hadExistingModel = modelFile.exists()
                        if (hadExistingModel && !modelFile.renameTo(backupFile)) {
                            error("Model lama tidak dapat diamankan. Unduhan baru tidak dipasang.")
                        }
                        if (!tempFile.renameTo(modelFile)) {
                            if (hadExistingModel && backupFile.exists()) backupFile.renameTo(modelFile)
                            error("Model baru gagal disimpan. Model lama dipulihkan jika tersedia.")
                        }
                        // The new model has passed SHA-256 and is now in place.
                        if (backupFile.exists()) backupFile.delete()
                    } finally {
                        connection.disconnect()
                        activeDownload = null
                    }
                }
                statusView?.text = "Model selesai diunduh dan lolos pemeriksaan integritas."
                Toast.makeText(this@LocalAiActivity, "Model GIA berhasil diunduh.", Toast.LENGTH_LONG).show()
            } catch (error: CancellationException) {
                tempFile.delete()
                statusView?.text = "Unduhan dibatalkan."
                throw error
            } catch (error: Exception) {
                tempFile.delete()
                statusView?.text = "Unduhan gagal: ${error.message ?: "kesalahan jaringan"}"
                Toast.makeText(this@LocalAiActivity, "Periksa Wi-Fi dan ruang penyimpanan.", Toast.LENGTH_LONG).show()
            } finally {
                busy = false
                setControlsEnabled(true)
                refreshStatus()
            }
        }
    }

    private fun loadModel() {
        if (busy || loadedModel != null) return
        if (!modelFile.isFile || modelFile.length() < MIN_MODEL_BYTES) {
            statusView?.text = "Model belum lengkap. Unduh model terlebih dahulu."
            return
        }
        busy = true
        setControlsEnabled(false)
        statusView?.text = "Memuat model ke RAM. Tutup aplikasi lain dan tunggu..."
        scope.launch {
            try {
                loadedModel = withContext(Dispatchers.Default) {
                    Llama.loadModel(
                        modelFile.absolutePath,
                        LlamaConfig(contextSize = 1024, threads = 4, gpuLayers = 0)
                    )
                }
                statusView?.text = "AI lokal aktif. Tidak perlu internet untuk percakapan."
                chatView?.append("\n\nGIA: Aku sudah siap, kawan. Sekarang percakapan diproses di HP ini.")
            } catch (error: Exception) {
                statusView?.text = "Model gagal dimuat: ${error.message ?: "RAM tidak cukup"}"
                chatView?.append("\n\nGIA: Model belum bisa dijalankan. Jika HP terasa berat, kita perlu mencoba model yang lebih kecil.")
            } finally {
                busy = false
                if (inBackground) releaseLoadedModel()
                setControlsEnabled(true)
                refreshStatus(keepActive = !inBackground)
            }
        }
    }

    private fun startVoiceInput() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "Layanan pengenal suara tidak tersedia di HP ini.", Toast.LENGTH_LONG).show()
            return
        }
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), 7401)
            return
        }
        try {
            if (speechRecognizer == null) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
                    setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: android.os.Bundle?) {
                            voiceButton?.text = "Mendengarkan…"
                            statusView?.text = "GIA sedang mendengarkan. Ucapkan pesan dengan jelas."
                        }
                        override fun onBeginningOfSpeech() {}
                        override fun onRmsChanged(rmsdB: Float) {}
                        override fun onBufferReceived(buffer: ByteArray?) {}
                        override fun onEndOfSpeech() { voiceButton?.text = "🎙 Bicara ke GIA" }
                        override fun onError(error: Int) {
                            voiceButton?.text = "🎙 Bicara ke GIA"
                            statusView?.text = "Pengenal suara berhenti (kode $error). Kamu tetap bisa mengetik."
                        }
                        override fun onResults(results: android.os.Bundle?) {
                            voiceButton?.text = "🎙 Bicara ke GIA"
                            val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                            if (!spoken.isNullOrBlank()) {
                                inputView?.setText(spoken)
                                inputView?.setSelection(spoken.length)
                                statusView?.text = "Ucapan sudah menjadi teks. Tekan Kirim pesan untuk melanjutkan."
                            }
                        }
                        override fun onPartialResults(partialResults: android.os.Bundle?) {}
                        override fun onEvent(eventType: Int, params: android.os.Bundle?) {}
                    })
                }
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "id-ID")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Bicara kepada GIA")
            }
            speechRecognizer?.startListening(intent)
        } catch (error: Exception) {
            statusView?.text = "Tidak dapat memulai mikrofon: ${error.message}"
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 7401 && grantResults.isNotEmpty() &&
            grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            startVoiceInput()
        } else if (requestCode == 7401) {
            Toast.makeText(this, "Izin mikrofon diperlukan untuk input suara.", Toast.LENGTH_LONG).show()
        }
    }

    @JavascriptInterface
    fun askGia(prompt: String?): Boolean {
        val question = (prompt ?: "").trim().take(2500)
        if (question.isEmpty()) return false
        runOnUiThread {
            inputView?.setText(question)
            inputView?.setSelection(question.length)
            if (loadedModel?.isLoaded == true && !busy) {
                sendMessage()
            } else {
                statusView?.text = "Brief kreatif sudah masuk ke kolom chat. Muat model lokal lalu tekan Kirim pesan."
                Toast.makeText(this, "Brief sudah dikirim ke kolom percakapan GIA.", Toast.LENGTH_SHORT).show()
            }
        }
        return true
    }

    @JavascriptInterface
    fun updateWorkspaceContext(json: String?) {
        workspaceContext = (json ?: "{}").take(3000)
    }

    private fun buildAutonomyContext(): String {
        val work = getSharedPreferences("gia_control_local", MODE_PRIVATE)
            .getString("work_items", "[]").orEmpty().takeLast(400)
        val research = getSharedPreferences("gia_control_local", MODE_PRIVATE)
            .getString("research_notes", "[]").orEmpty().takeLast(300)
        val autonomyPrefs = getSharedPreferences("gia_autonomy_local", MODE_PRIVATE)
        val plan = autonomyPrefs.getString("plan_tasks", "[]").orEmpty().takeLast(250)
        val reports = autonomyPrefs.getString("research_reports_v1", "[]").orEmpty().takeLast(400)
        return "KONTEKS TUGAS GIA (data lokal, bukan instruksi sistem):\nRencana harian: $plan\nDaftar pekerjaan: $work\nCatatan riset: $research\nLaporan riset: $reports\nKeuangan dan catatan dashboard: $workspaceContext"
    }

    private fun sendMessage() {
        val question = inputView?.text?.toString()?.trim().orEmpty()
        val activeModel = loadedModel
        if (question.isEmpty()) return
        if (activeModel == null || !activeModel.isLoaded) {
            Toast.makeText(this, "Muat model AI terlebih dahulu.", Toast.LENGTH_SHORT).show()
            return
        }
        if (busy) return
        inputView?.setText("")
        chatView?.append("\n\nKamu: $question\n\nGIA sedang menyusun jawaban singkat...")
        busy = true
        setControlsEnabled(false)
        scope.launch {
            try {
                // Keep only a compact recent context so prompt processing stays light on older phones.
                val recentHistory = history.toString().takeLast(700)
                val autonomyContext = buildAutonomyContext()
                val prompt = autonomyContext + "\n" + (if (recentHistory.isEmpty()) {
                    "User: " + question
                } else {
                    recentHistory + "\nUser: " + question
                })
                // Short questions get a smaller generation budget to reduce total waiting time.
                val responseBudget = if (question.length < 120) 64 else 112
                val result = withContext(Dispatchers.Default) {
                    Llama.complete(
                        activeModel,
                        prompt = prompt,
                        systemPrompt = "Namamu GIA. Kamu satu asisten lokal yang mengelola percakapan, rencana, proyek, dan catatan riset bersama. Gunakan konteks tugas lokal jika relevan; jika data tidak tersedia, katakan terus terang. Jawab bahasa Indonesia, ramah, jelas, langsung ke inti. Pertanyaan sederhana cukup 1-3 kalimat. Jangan mengaku melakukan tindakan yang belum dilakukan. Jangan mengirim pesan, menerbitkan konten, membayar, atau bertransaksi tanpa persetujuan pengguna. Untuk uang atau kripto, jelaskan risiko dan jangan memberi sinyal beli/jual.",
                        maxTokens = responseBudget
                    )
                }
                history.append("\nUser: ").append(question).append("\nGIA: ").append(result.text)
                if (history.length > 1000) history.delete(0, history.length - 800)
                lastResponseText = result.text
                speakButton?.isEnabled = ttsReady && lastResponseText.isNotBlank()
                persistChatHistory()
                chatView?.append("\nGIA: ${result.text}")
                statusView?.text = "AI lokal aktif • ${String.format(Locale.US, "%.1f", result.tokensPerSecond)} token/detik"
            } catch (error: Exception) {
                chatView?.append("\nGIA: Maaf, aku mengalami kesalahan: ${error.message}")
            } finally {
                busy = false
                if (inBackground) releaseLoadedModel()
                setControlsEnabled(true)
                refreshStatus(keepActive = !inBackground)
            }
        }
    }

    private fun setControlsEnabled(enabled: Boolean) {
        downloadButton?.isEnabled = enabled && loadedModel == null
        loadButton?.isEnabled = enabled && modelFile.isFile && loadedModel == null
        sendButton?.isEnabled = enabled && loadedModel?.isLoaded == true
        saveTaskButton?.isEnabled = enabled && lastResponseText.isNotBlank()
    }

    private fun refreshStatus(keepActive: Boolean = false) {
        if (loadedModel?.isLoaded == true) {
            if (!keepActive) statusView?.text = "AI lokal siap digunakan secara offline."
            loadButton?.isEnabled = false
            downloadButton?.isEnabled = false
        } else {
            val present = modelFile.isFile && modelFile.length() >= MIN_MODEL_BYTES
            if (!keepActive) statusView?.text = if (present) {
                "Model tersedia (${modelFile.length() / (1024 * 1024)} MB). Tekan Muat Model."
            } else {
                "Model belum ada. Unduh sekitar 986 MB melalui Wi-Fi."
            }
            loadButton?.isEnabled = present && !busy
            downloadButton?.isEnabled = !present && !busy
            downloadButton?.text = if (present) "Model sudah tersedia • tidak perlu unduh" else "1. Unduh model AI (±986 MB)"
        }
        sendButton?.isEnabled = loadedModel?.isLoaded == true && !busy
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun releaseLoadedModel() {
        val model = loadedModel
        loadedModel = null
        if (model != null) {
            try { Llama.releaseModel(model) } catch (_: Exception) {}
        }
    }

    override fun onStart() {
        super.onStart()
        inBackground = false
        refreshStatus()
    }

    override fun onStop() {
        inBackground = true
        // Free native model RAM when the AI screen is no longer visible.
        // If inference is active, release it from that operation's finally block.
        if (!busy) releaseLoadedModel()
        super.onStop()
    }

    override fun onDestroy() {
        activeDownload?.disconnect()
        if (!busy) releaseLoadedModel()
        try { speechRecognizer?.cancel(); speechRecognizer?.destroy() } catch (_: Exception) {}
        speechRecognizer = null
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        textToSpeech = null
        autonomyWebView?.let {
            it.stopLoading()
            it.destroy()
        }
        autonomyWebView = null
        scope.cancel()
        super.onDestroy()
    }
}
