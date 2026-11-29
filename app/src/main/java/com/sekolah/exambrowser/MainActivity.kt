package com.yaspi.smarttest

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.text.InputFilter
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var lobbyLayout: LinearLayout
    private lateinit var examLayout: LinearLayout
    private lateinit var webView: WebView
    private lateinit var tvHeaderTitle: TextView

    private var isExamActive = false
    private var isExitDialogOpen = false
    private var toneGenerator: ToneGenerator? = null

    private val examUrls = mapOf(
        7 to "https://srv2192285.hstgr.cloud/abt7/",
        8 to "https://srv2192285.hstgr.cloud/abt8/",
        9 to "https://srv2192285.hstgr.cloud/abt9/"
    )

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. BLOKIR TOTAL SCREENSHOT (3 JARI, TOMBOL, REKAM LAYAR) DI TINGKAT OS
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        toneGenerator = ToneGenerator(AudioManager.STREAM_ALARM, 100)

        setupUI()
        enableImmersiveFullscreen()
    }

    // Helper membuat latar gradasi Biru - Ungu
    private fun createGradientDrawable(
        startColor: String,
        endColor: String,
        cornerRadiusDp: Float = 0f,
        strokeColor: String? = null
    ): GradientDrawable {
        val density = resources.displayMetrics.density
        return GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.parseColor(startColor), Color.parseColor(endColor))
        ).apply {
            cornerRadius = cornerRadiusDp * density
            if (strokeColor != null) {
                setStroke((1.5f * density).toInt(), Color.parseColor(strokeColor))
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupUI() {
        val density = resources.displayMetrics.density

        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createGradientDrawable("#0F172A", "#1E1B4B")
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }

        // ================= LOBBY PILIH KELAS (NUANSA BIRU - UNGU) =================
        lobbyLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding((28 * density).toInt(), (32 * density).toInt(), (28 * density).toInt(), (32 * density).toInt())
            background = createGradientDrawable("#1E3A8A", "#4C1D95")
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }

        // Logo Sekolah Yaspi
        val logoView = ImageView(this).apply {
            setImageResource(R.drawable.app_logo)
            val size = (96 * density).toInt()
            layoutParams = LinearLayout.LayoutParams(size, size).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                setMargins(0, 0, 0, (16 * density).toInt())
            }
        }

        val badge = TextView(this).apply {
            text = "  SISTEM UJIAN TERKUNCI  "
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#E0E7FF"))
            background = createGradientDrawable("#3B82F6", "#8B5CF6", 50f)
            setPadding((14 * density).toInt(), (6 * density).toInt(), (14 * density).toInt(), (6 * density).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                setMargins(0, 0, 0, (12 * density).toInt())
            }
        }

        val title = TextView(this).apply {
            text = "YASPI SMART TEST"
            textSize = 26f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, (8 * density).toInt())
        }

        val subtitle = TextView(this).apply {
            text = "Silakan pilih kelas Anda untuk masuk ke ruang ujian.\nSistem otomatis mengunci layar, notifikasi, dan screenshot."
            textSize = 13.5f
            setTextColor(Color.parseColor("#C7D2FE"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, (32 * density).toInt())
        }

        lobbyLayout.addView(logoView)
        lobbyLayout.addView(badge)
        lobbyLayout.addView(title)
        lobbyLayout.addView(subtitle)

        // Tombol Kelas 7, 8, 9 dengan Gradasi Biru - Ungu
        val buttonGradients = mapOf(
            7 to Pair("#2563EB", "#6D28D9"),
            8 to Pair("#1D4ED8", "#7C3AED"),
            9 to Pair("#3B82F6", "#9333EA")
        )

        listOf(7, 8, 9).forEach { grade ->
            val colors = buttonGradients[grade]!!
            val btn = Button(this).apply {
                text = "MASUK UJIAN KELAS $grade"
                textSize = 16f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                background = createGradientDrawable(colors.first, colors.second, 18f, "#93C5FD")
                elevation = 8 * density
                setPadding((24 * density).toInt(), (18 * density).toInt(), (24 * density).toInt(), (18 * density).toInt())
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 0, 0, (16 * density).toInt())
                }
                layoutParams = params
                setOnClickListener { startExam(grade) }
            }
            lobbyLayout.addView(btn)
        }

        // ================= LAYAR UJIAN AKTIF =================
        examLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }

        // Header Bar Gradasi Biru - Ungu
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = createGradientDrawable("#1E3A8A", "#5B21B6")
            setPadding((16 * density).toInt(), (12 * density).toInt(), (16 * density).toInt(), (12 * density).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        tvHeaderTitle = TextView(this).apply {
            text = "YASPI SMART TEST"
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val btnRefresh = Button(this).apply {
            text = "REFRESH"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            background = createGradientDrawable("#0284C7", "#2563EB", 12f, "#7DD3FC")
            setPadding((14 * density).toInt(), (8 * density).toInt(), (14 * density).toInt(), (8 * density).toInt())
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, (10 * density).toInt(), 0) }
            layoutParams = params
            setOnClickListener {
                webView.reload()
                Toast.makeText(this@MainActivity, "Menyegarkan halaman ujian...", Toast.LENGTH_SHORT).show()
            }
        }

        val btnExit = Button(this).apply {
            text = "KELUAR"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            background = createGradientDrawable("#DC2626", "#991B1B", 12f, "#FCA5A5")
            setPadding((14 * density).toInt(), (8 * density).toInt(), (14 * density).toInt(), (8 * density).toInt())
            setOnClickListener { showExitDialog() }
        }

        topBar.addView(tvHeaderTitle)
        topBar.addView(btnRefresh)
        topBar.addView(btnExit)

        // WebView Ujian (Mendukung penuh keyboard untuk input Username & Password)
        webView = WebView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            isFocusable = true
            isFocusableInTouchMode = true
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                cacheMode = WebSettings.LOAD_DEFAULT
                setSupportZoom(false)
                builtInZoomControls = false
            }
            // Blokir klik tahan (mencegah salin teks atau buka tab baru)
            setOnLongClickListener { true }
            isLongClickable = false

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val url = request?.url.toString()
                    return if (url.startsWith("https://srv2192285.hstgr.cloud/")) {
                        false
                    } else {
                        Toast.makeText(this@MainActivity, "Akses halaman luar diblokir!", Toast.LENGTH_SHORT).show()
                        true
                    }
                }
            }
            webChromeClient = WebChromeClient()
        }

        examLayout.addView(topBar)
        examLayout.addView(webView)

        rootLayout.addView(lobbyLayout)
        rootLayout.addView(examLayout)
        setContentView(rootLayout)
    }

    private fun startExam(grade: Int) {
        val url = examUrls[grade] ?: return
        isExamActive = true

        tvHeaderTitle.text = "YASPI TEST • KELAS $grade"
        lobbyLayout.visibility = View.GONE
        examLayout.visibility = View.VISIBLE

        webView.loadUrl(url)
        webView.requestFocus()
        enableImmersiveFullscreen()

        // Mengunci tombol Home, Recent Apps, dan Panel Notifikasi
        try {
            startLockTask()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun showExitDialog() {
        isExitDialogOpen = true
        val input = EditText(this).apply {
            hint = "Ketik SELESAI"
            gravity = Gravity.CENTER
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
            // Otomatis mengubah ketikan huruf kecil menjadi KAPITAL
            filters = arrayOf(InputFilter.AllCaps())
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 30, 50, 10)
            addView(input)
        }

        AlertDialog.Builder(this)
            .setTitle("Konfirmasi Keluar Ujian")
            .setMessage("Ketik kata SELESAI untuk keluar dari Yaspi Smart Test:")
            .setView(container)
            .setCancelable(false)
            .setPositiveButton("KELUAR") { _, _ ->
                isExitDialogOpen = false
                if (input.text.toString().trim() == "SELESAI") {
                    exitExamSession()
                } else {
                    toneGenerator?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 500)
                    Toast.makeText(this, "Kata kunci salah! Ketik SELESAI", Toast.LENGTH_LONG).show()
                    enableImmersiveFullscreen()
                }
            }
            .setNegativeButton("BATAL") { _, _ ->
                isExitDialogOpen = false
                enableImmersiveFullscreen()
            }
            .show()
    }

    private fun exitExamSession() {
        isExamActive = false
        try {
            stopLockTask()
        } catch (e: Exception) {
            e.printStackTrace()
        }

        webView.loadUrl("about:blank")
        examLayout.visibility = View.GONE
        lobbyLayout.visibility = View.VISIBLE
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (isExamActive) {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP2, 300)
            Toast.makeText(this, "Tombol Kembali dikunci selama ujian!", Toast.LENGTH_SHORT).show()
        } else {
            super.onBackPressed()
        }
    }

    // Pengecualian Keyboard: Munculnya keyboard tidak memicu alarm,
    // tetapi menarik panel notifikasi atau berpindah aplikasi tetap memicu alarm & mengunci layar kembali.
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            enableImmersiveFullscreen()
        } else if (isExamActive && !isExitDialogOpen) {
            toneGenerator?.startTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 700)
            enableImmersiveFullscreen()
        }
    }

    override fun onMultiWindowModeChanged(isInMultiWindowMode: Boolean) {
        super.onMultiWindowModeChanged(isInMultiWindowMode)
        if (isExamActive && isInMultiWindowMode) {
            toneGenerator?.startTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 1000)
            Toast.makeText(this, "DILARANG: Layar belah / jendela mengambang diblokir!", Toast.LENGTH_LONG).show()
        }
    }

    private fun enableImmersiveFullscreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.let {
                it.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_FULLSCREEN
            )
        }
    }
}
