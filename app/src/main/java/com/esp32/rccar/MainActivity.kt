package com.esp32.rccar

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var webView: WebView
    private val prefsName = "esp32_rc_prefs"
    private val keyUrl = "esp32_url"
    private val keyOrientation = "screen_orientation"
    private val defaultUrl = "http://192.168.4.1"

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        applySavedOrientation()

        val root = FrameLayout(this)
        root.setBackgroundColor(Color.parseColor("#0F172A"))

        webView = WebView(this)
        webView.layoutParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        )
        webView.setBackgroundColor(Color.parseColor("#0F172A"))

        val settings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.cacheMode = WebSettings.LOAD_NO_CACHE
        settings.setSupportZoom(false)
        settings.builtInZoomControls = false
        settings.displayZoomControls = false
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true

        webView.webChromeClient = WebChromeClient()
        webView.webViewClient = object : WebViewClient() {
            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                if (request?.isForMainFrame == true) {
                    showOfflinePage(getSavedUrl())
                }
            }
        }

        val controlsBar = LinearLayout(this)
        controlsBar.orientation = LinearLayout.HORIZONTAL
        val barParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.END
        )
        val margin = dp(10)
        barParams.setMargins(margin, margin, margin, margin)
        controlsBar.layoutParams = barParams

        val btnReload = createFloatingButton("↻") {
            loadSavedUrl()
        }
        val btnConfig = createFloatingButton("⚙") {
            showConfigDialog()
        }

        val btnSpacing = LinearLayout.LayoutParams(dp(40), dp(40))
        btnSpacing.setMargins(dp(6), 0, 0, 0)
        btnReload.layoutParams = LinearLayout.LayoutParams(dp(40), dp(40))
        btnConfig.layoutParams = btnSpacing

        controlsBar.addView(btnReload)
        controlsBar.addView(btnConfig)

        root.addView(webView)
        root.addView(controlsBar)
        setContentView(root)

        loadSavedUrl()
    }

    private fun createFloatingButton(symbol: String, onClick: () -> Unit): TextView {
        val bg = GradientDrawable()
        bg.shape = GradientDrawable.OVAL
        bg.setColor(Color.argb(150, 15, 23, 42))
        bg.setStroke(dp(1), Color.argb(120, 255, 255, 255))

        return TextView(this).apply {
            text = symbol
            textSize = 18f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = bg
            setOnClickListener { onClick() }
        }
    }

    private fun getSavedUrl(): String {
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        return prefs.getString(keyUrl, defaultUrl) ?: defaultUrl
    }

    private fun saveUrl(rawInput: String) {
        var clean = rawInput.trim()
        if (clean.isEmpty()) clean = defaultUrl
        if (!clean.startsWith("http://") && !clean.startsWith("https://")) {
            clean = "http://$clean"
        }
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        prefs.edit().putString(keyUrl, clean).apply()
    }

    private fun loadSavedUrl() {
        webView.loadUrl(getSavedUrl())
    }

    private fun applySavedOrientation() {
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val mode = prefs.getInt(keyOrientation, 0)
        requestedOrientation = when (mode) {
            1 -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            2 -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    private fun showConfigDialog() {
        val container = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL
        val pad = dp(20)
        container.setPadding(pad, dp(12), pad, 0)

        val input = EditText(this)
        input.setText(getSavedUrl())
        input.hint = "Ej: 192.168.4.1"
        input.setSingleLine(true)
        container.addView(input)

        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val currentMode = prefs.getInt(keyOrientation, 0)
        val modes = arrayOf("Orientación: Automática", "Orientación: Horizontal", "Orientación: Vertical")
        var selectedMode = currentMode

        val modeBtn = TextView(this).apply {
            text = modes[selectedMode]
            textSize = 15f
            setTextColor(Color.parseColor("#3B82F6"))
            setPadding(0, dp(16), 0, dp(8))
            setOnClickListener {
                selectedMode = (selectedMode + 1) % modes.size
                text = modes[selectedMode]
            }
        }
        container.addView(modeBtn)

        AlertDialog.Builder(this)
            .setTitle("Configurar ESP32")
            .setMessage("Ingresa la IP del ESP32 (toca la orientación para cambiarla):")
            .setView(container)
            .setPositiveButton("Conectar") { _, _ ->
                saveUrl(input.text.toString())
                prefs.edit().putInt(keyOrientation, selectedMode).apply()
                applySavedOrientation()
                loadSavedUrl()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun showOfflinePage(url: String) {
        val html = """
            <html>
            <body style="background:#0F172A;color:#F8FAFC;font-family:sans-serif;display:flex;flex-direction:column;align-items:center;justify-content:center;height:90vh;text-align:center;margin:0;padding:20px;">
                <h2 style="color:#EF4444;margin-bottom:8px;">Sin conexión con el ESP32</h2>
                <p style="color:#CBD5E1;margin:4px 0;">No se pudo abrir: <b>$url</b></p>
                <p style="color:#94A3B8;font-size:14px;max-width:320px;">
                    Verifica que estés conectado al Wi-Fi del carro (desactiva datos móviles si es AP) o pulsa ⚙ arriba para cambiar la IP.
                </p>
            </body>
            </html>
        """.trimIndent()
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
