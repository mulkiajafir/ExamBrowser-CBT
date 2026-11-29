package com.sekolah.exambrowser

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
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
    private var currentUrl = ""
    private var toneGenerator: ToneGenerator? = null

    private val examUrls = mapOf(
        7 to "https://srv2192285.hstgr.cloud/abt7/",
        8 to "https://srv2192285.hstgr.cloud/abt8/",
        9 to "https://srv2192285.hstgr.cloud/abt9/"
    )

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. BLOKIR SCREENSHOT & SCREEN RECORDING DI TINGKAT OS ANDROID
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        // Jaga layar tetap menyala
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Inisialisasi suara peringatan
        toneGenerator = ToneGenerator(AudioManager.STREAM_ALARM, 100)

        // Bangun Antarmuka UI secara programatik agar langsung jalan tanpa XML tambahan
        setupUI()
        enableImmersiveFullscreen()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupUI() {
        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0F172A"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }

        // ================= LOBBY PILIH KELAS =================
        lobbyLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(60, 60, 60, 60)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }

        val title = TextView(this).apply {
            text = "PORTAL UJIAN TERKUNCI\nEXAMBROWSER CBT"
            textSize = 22f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 24)
        }

        val subtitle = TextView(this).apply {
            text = "Pilih kelas Anda untuk memulai.\nSistem akan mengunci HP secara otomatis."
            textSize = 14f
            setTextColor(Color.parseColor("#94A3B8"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 64)
        }

        lobbyLayout.addView(title)
        lobbyLayout.addView(subtitle)

        // Tambahkan tombol Kelas 7, 8, 9
        listOf(7, 8, 9).forEach { grade ->
            val btn = Button(this).apply {
                text = "MASUK UJIAN KELAS $grade"
                textSize = 16f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor("#2563EB"))
                setPadding(40, 45, 40, 45)
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 0, 0, 32)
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

        // Header Bar (Judul, Tombol Refresh, Tombol Keluar)
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#1E293B"))
            setPadding(32, 24, 32, 24)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        tvHeaderTitle = TextView(this).apply {
            text = "UJIAN KELAS -"
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val btnRefresh = Button(this).apply {
            text = "REFRESH"
            textSize = 12f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#0284C7"))
            setPadding(24, 12, 24, 12)
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 16, 0) }
            layoutParams = params
            setOnClickListener {
                webView.reload()
                Toast.makeText(this@MainActivity, "Memuat ulang soal...", Toast.LENGTH_SHORT).show()
            }
        }

        val btnExit = Button(this).apply {
            text = "KELUAR"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#DC2626"))
            setPadding(24, 12, 24, 12)
            setOnClickListener { showExitDialog() }
        }

        topBar.addView(tvHeaderTitle)
        topBar.addView(btnRefresh)
        topBar.addView(btnExit)

        // WebView Ujian
        webView = WebView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                cacheMode = WebSettings.LOAD_DEFAULT
                setSupportZoom(false)
                builtInZoomControls = false
            }
            // Blokir klik tahan (Copy / Paste / Open in New Tab)
            setOnLongClickListener { true }
            isLongClickable = false

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val url = request?.url.toString()
                    // Kunci agar siswa tidak bisa keluar ke Google atau situs lain dari dalam link
                    return if (url.startsWith("https://srv2192285.hstgr.cloud/")) {
                        false
                    } else {
                        Toast.makeText(this@MainActivity, "Akses situs luar diblokir!", Toast.LENGTH_SHORT).show()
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
        currentUrl = url
        isExamActive = true

        tvHeaderTitle.text = "UJIAN KELAS $grade (TERKUNCI)"
        lobbyLayout.visibility = View.GONE
        examLayout.visibility = View.VISIBLE

        webView.loadUrl(url)
        enableImmersiveFullscreen()

        // AKTIFKAN LOCK TASK MODE (SCREEN PINNING) ANDROID
        // Mengunci tombol Home, Recent Apps, dan Bilah Notifikasi
        try {
            startLockTask()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun showExitDialog() {
        val input = EditText(this).apply {
            hint = "Ketik SELESAI"
            gravity = Gravity.CENTER
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
            // Otomatis mengubah semua ketikan huruf kecil menjadi KAPITAL
            filters = arrayOf(InputFilter.AllCaps())
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 30, 50, 10)
            addView(input)
        }

        AlertDialog.Builder(this)
            .setTitle("Konfirmasi Keluar Ujian")
            .setMessage("Ketik kata SELESAI (huruf kapital otomatis) untuk mengakhiri sesi ujian:")
            .setView(container)
            .setCancelable(false)
            .setPositiveButton("KELUAR") { _, _ ->
                if (input.text.toString().trim() == "SELESAI") {
                    exitExamSession()
                } else {
                    toneGenerator?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 500)
                    Toast.makeText(this, "Gagal! Anda wajib mengetik kata SELESAI", Toast.LENGTH_LONG).show()
                }
            }
            .setNegativeButton("BATAL", null)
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

    // Blokir tombol Back fisik/gestur Android selama ujian
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (isExamActive) {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP2, 300)
            Toast.makeText(this, "Tombol Kembali dikunci selama ujian!", Toast.LENGTH_SHORT).show()
        } else {
            super.onBackPressed()
        }
    }

    // Deteksi jika siswa mencoba keluar atau menarik panel notifikasi
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            enableImmersiveFullscreen()
        } else if (isExamActive) {
            // Bunyikan alarm jika fokus jendela hilang
            toneGenerator?.startTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 800)
        }
    }

    // Deteksi jika aplikasi masuk mode Multi-Window / Split Screen
    override fun onMultiWindowModeChanged(isInMultiWindowMode: Boolean) {
        super.onMultiWindowModeChanged(isInMultiWindowMode)
        if (isExamActive && isInMultiWindowMode) {
            toneGenerator?.startTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 1000)
            Toast.makeText(this, "PELANGGARAN: Layar belah dilarang keras!", Toast.LENGTH_LONG).show()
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
