package com.priyocodex.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {
    private lateinit var input: EditText
    private lateinit var messages: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var welcome: View
    private lateinit var tts: TextToSpeech
    private val speechRequest = 501
    private val audioRequest = 502

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        input = findViewById(R.id.input)
        messages = findViewById(R.id.messages)
        scroll = findViewById(R.id.scroll)
        welcome = findViewById(R.id.welcome)
        tts = TextToSpeech(this, this)

        val splash = findViewById<View>(R.id.splash)
        val logo = findViewById<ImageView>(R.id.splashLogo)
        logo.startAnimation(android.view.animation.AnimationUtils.loadAnimation(this, R.anim.logo_in))
        splash.postDelayed({
            splash.animate().alpha(0f).setDuration(350).withEndAction { splash.visibility = View.GONE }.start()
        }, 1100)

        findViewById<ImageButton>(R.id.send).setOnClickListener { sendMessage() }
        findViewById<ImageButton>(R.id.voice).setOnClickListener { startVoiceInput() }
        findViewById<ImageButton>(R.id.clearChat).setOnClickListener { clearChat() }
        findViewById<ImageButton>(R.id.newChat).setOnClickListener { clearChat(); input.requestFocus(); showKeyboard() }
        findViewById<ImageButton>(R.id.settings).setOnClickListener {
            Toast.makeText(this, "Backend URL is configured in BuildConfig.BACKEND_URL", Toast.LENGTH_LONG).show()
        }
    }

    private fun showKeyboard() {
        input.post { (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
            .showSoftInput(input, InputMethodManager.SHOW_IMPLICIT) }
    }

    private fun clearChat() {
        messages.removeViews(1, messages.childCount - 1)
        welcome.visibility = View.VISIBLE
        input.setText("")
    }

    private fun addBubble(text: String, user: Boolean) {
        welcome.visibility = View.GONE
        val tv = TextView(this)
        tv.text = text
        tv.textSize = 16f
        tv.setTextColor(ContextCompat.getColor(this, R.color.pc_text))
        tv.setPadding(18, 14, 18, 14)
        val lp = LinearLayout.LayoutParams(
            (resources.displayMetrics.widthPixels * 0.82f).toInt(),
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.gravity = if (user) android.view.Gravity.END else android.view.Gravity.START
        lp.setMargins(4, 8, 4, 8)
        tv.layoutParams = lp
        tv.setBackgroundResource(R.drawable.composer_bg)
        messages.addView(tv)
        tv.setOnLongClickListener {
            if (!user) { tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "pc_tts"); true } else false
        }
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun sendMessage() {
        val text = input.text.toString().trim()
        if (text.isEmpty()) return
        addBubble(text, true)
        input.setText("")
        val loading = "…"
        addBubble(loading, false)
        val loadingView = messages.getChildAt(messages.childCount - 1) as TextView

        thread {
            val reply = callBackend(text)
            runOnUiThread {
                messages.removeView(loadingView)
                addBubble(reply, false)
            }
        }
    }

    private fun callBackend(text: String): String {
        return try {
            val url = URL(BuildConfig.BACKEND_URL)
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.connectTimeout = 15000
            conn.readTimeout = 30000
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            val body = JSONObject().put("message", text).toString()
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val response = stream.bufferedReader().use { it.readText() }
            if (code !in 200..299) "Backend error ($code): $response"
            else JSONObject(response).optString("reply", response)
        } catch (e: Exception) {
            "সংযোগ করা যায়নি। BuildConfig.BACKEND_URL-এ আপনার backend URL বসান।"
        }
    }

    private fun startVoiceInput() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), audioRequest)
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to PRIYO_CODEX")
        startActivityForResult(intent, speechRequest)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == speechRequest && resultCode == Activity.RESULT_OK) {
            val result = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!result.isNullOrBlank()) { input.setText(result); sendMessage() }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) tts.language = Locale.getDefault()
    }

    override fun onDestroy() {
        tts.stop(); tts.shutdown()
        super.onDestroy()
    }
}
