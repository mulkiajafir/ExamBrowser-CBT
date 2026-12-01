package com.sekolah.exambrowser

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.RelativeLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    companion object {
        // Konfigurasi URL Ujian per Jenjang Kelas SMK
        private const val URL_KELAS_10 = "https://srv2218920.hstgr.cloud/abt10/"
        private const val URL_KELAS_11 = "https://srv2218920.hstgr.cloud/abt11/"
        private const val URL_KELAS_12 = "https://srv2218920.hstgr.cloud/abt12/"

        // Whitelist Host / Domain yang diizinkan di dalam WebView CBT
        private val ALLOWED_DOMAINS = listOf(
            "srv2218920.hstgr.cloud"
        )

        // PIN Pengawas untuk keluar dari sesi ujian (dapat disesuaikan)
        private const val EXIT_PIN = "123456"

        // URL Instagram Developer pada Footer
        private const val DEVELOPER_INSTAGRAM_URL = "https://www.instagram.com/mulkiifirmansyah/"
    }

    // Komponen UI Utama
    private lateinit var rootContainer: FrameLayout
    private lateinit var homeLayout: RelativeLayout
    private lateinit var examLayout: LinearLayout
    private lateinit var webView: WebView
    private lateinit var progressBar: ProgressBar
    private lateinit var tvHeaderTitle: TextView
    private lateinit var tvConnectionStatus: TextView

    // State Keamanan & Sesi Ujian
    private var isExamActive = false
    private var currentExamTitle = ""
    private var currentExamUrl = ""
    private var violationCount = 0
    private val securityHandler = Handler(Looper.getMainLooper())

    // Runnable untuk menjaga mode Imersive Fullscreen tetap aktif secara berkala
    private val fullscreenEnforcer = object : Runnable {
        override fun run() {
            if (isExamActive) {
                enableImmersiveMode()
            }
            securityHandler.postDelayed(this, 1500)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. Aktifkan keamanan layar (Blokir Screenshot & Screen Recording)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // 2. Bangun antarmuka pengguna secara terprogram
        setupUserInterface()

        // 3. Konfigurasi WebView & Keamanan Navigasi
        setupSecureWebView()

        // 4. Tangani tombol Back sistem agar tidak keluar sembarangan saat ujian
        setupBackNavigationHandler()

        // 5. Terapkan mode layar penuh
        enableImmersiveMode()
    }

    /**
     * Membangun tampilan Halaman Awal (Beranda Pemilihan Kelas) dan Halaman Ujian (WebView).
     */
    private fun setupUserInterface() {
        rootContainer = FrameLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(Color.parseColor("#F4F6F9"))
        }

        // ====================================================================
        // BAGIAN A: HALAMAN AWAL (HOME SCREEN)
        // ====================================================================
        homeLayout = RelativeLayout(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            setPadding(40, 48, 40, 28)
        }

        // --- Footer Kecil & Jelas di Bagian Bawah Halaman Awal ---
        val footerTextView = TextView(this).apply {
            id = View.generateViewId()
            layoutParams = RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.MATCH_PARENT,
                RelativeLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                addRule(RelativeLayout.ALIGN_PARENT_BOTTOM)
                topMargin = 16
            }
            gravity = Gravity.CENTER
            textSize = 12f
            setTextColor(Color.parseColor("#64748B"))

            val fullFooterText = "© 2026 | Developed by Mulki Firmansah"
            val targetName = "Mulki Firmansah"
            val spannable = SpannableString(fullFooterText)
            val startIndex = fullFooterText.indexOf(targetName)
            val endIndex = startIndex + targetName.length

            if (startIndex >= 0) {
                val clickableSpan = object : ClickableSpan() {
                    override fun onClick(widget: View) {
                        openDeveloperInstagram()
                    }

                    override fun updateDrawState(ds: TextPaint) {
                        super.updateDrawState(ds)
                        ds.color = Color.parseColor("#1D4ED8")
                        ds.isUnderlineText = true
                        ds.isFakeBoldText = true
                    }
                }
                spannable.setSpan(
                    clickableSpan,
                    startIndex,
                    endIndex,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }

            text = spannable
            movementMethod = LinkMovementMethod.getInstance()
            highlightColor = Color.TRANSPARENT
        }
        homeLayout.addView(footerTextView)

        // --- Konten Utama (ScrollView di atas Footer) ---
        val scrollView = ScrollView(this).apply {
            layoutParams = RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.MATCH_PARENT,
                RelativeLayout.LayoutParams.MATCH_PARENT
            ).apply {
                addRule(RelativeLayout.ABOVE, footerTextView.id)
            }
            isFillViewport = true
            isVerticalScrollBarEnabled = false
        }

        val centerContainer = LinearLayout(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(8, 24, 8, 24)
        }

        // Logo Sekolah (diambil dari smk.webp -> res/drawable/logo_sekolah.webp)
        val ivLogo = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(230, 230).apply {
                bottomMargin = 20
            }
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Logo SMK"
            try {
                setImageResource(R.drawable.logo_sekolah)
            } catch (e: Exception) {
                setImageResource(android.R.drawable.sym_def_app_icon)
            }
        }
        centerContainer.addView(ivLogo)

        // Judul Utama Aplikasi
        val tvAppTitle = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 6
            }
            text = "EXAM BROWSER CBT SMK"
            textSize = 21f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#0F172A"))
            gravity = Gravity.CENTER
        }
        centerContainer.addView(tvAppTitle)

        // Subjudul Petunjuk
        val tvSubtitle = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 28
            }
            text = "Silakan pilih jenjang kelas untuk memulai ujian"
            textSize = 14f
            setTextColor(Color.parseColor("#475569"))
            gravity = Gravity.CENTER
        }
        centerContainer.addView(tvSubtitle)

        // Kartu Pilihan Kelas
        val cardContainer = LinearLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 20
            }
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = 28f
                setStroke(2, Color.parseColor("#E2E8F0"))
            }
            elevation = 6f
        }

        // Tombol Kelas 10
        cardContainer.addView(
            createClassButton(
                title = "UJIAN KELAS 10",
                subtitle = "Server CBT Tingkat X",
                primaryColor = "#1E40AF"
            ) {
                startExamSession("Ujian CBT - Kelas 10", URL_KELAS_10)
            }
        )

        // Tombol Kelas 11
        cardContainer.addView(
            createClassButton(
                title = "UJIAN KELAS 11",
                subtitle = "Server CBT Tingkat XI",
                primaryColor = "#0F766E"
            ) {
                startExamSession("Ujian CBT - Kelas 11", URL_KELAS_11)
            }
        )

        // Tombol Kelas 12
        cardContainer.addView(
            createClassButton(
                title = "UJIAN KELAS 12",
                subtitle = "Server CBT Tingkat XII",
                primaryColor = "#B45309",
                isLast = true
            ) {
                startExamSession("Ujian CBT - Kelas 12", URL_KELAS_12)
            }
        )

        centerContainer.addView(cardContainer)

        // Informasi Status Keamanan Perangkat
        val tvSecurityNotice = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            text = "Mode Keamanan Aktif: Layar terkunci selama ujian berlangsung. Dilarang membuka aplikasi lain atau mengambil tangkapan layar."
            textSize = 12f
            setTextColor(Color.parseColor("#64748B"))
            gravity = Gravity.CENTER
            setPadding(16, 4, 16, 8)
        }
        centerContainer.addView(tvSecurityNotice)

        scrollView.addView(centerContainer)
        homeLayout.addView(scrollView)

        // ====================================================================
        // BAGIAN B: HALAMAN UJIAN (WEBVIEW CBT SCREEN)
        // ====================================================================
        examLayout = LinearLayout(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setBackgroundColor(Color.WHITE)
        }

        // Toolbar Atas saat Ujian Berlangsung
        val topBar = LinearLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#0F172A"))
            setPadding(24, 18, 24, 18)
        }

        val infoColumn = LinearLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
            orientation = LinearLayout.VERTICAL
        }

        tvHeaderTitle = TextView(this).apply {
            text = "Ujian CBT SMK"
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
        }

        tvConnectionStatus = TextView(this).apply {
            text = "Koneksi Terenkripsi • Mode Ujian"
            textSize = 11f
            setTextColor(Color.parseColor("#94A3B8"))
        }

        infoColumn.addView(tvHeaderTitle)
        infoColumn.addView(tvConnectionStatus)
        topBar.addView(infoColumn)

        // Tombol Muat Ulang Halaman Ujian
        val btnReload = Button(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                84
            ).apply {
                marginEnd = 12
            }
            text = "Refresh"
            textSize = 12f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#334155"))
                cornerRadius = 14f
            }
            setPadding(24, 0, 24, 0)
            setOnClickListener {
                if (isNetworkAvailable()) {
                    webView.reload()
                } else {
                    Toast.makeText(this@MainActivity, "Tidak ada koneksi internet!", Toast.LENGTH_SHORT).show()
                }
            }
        }
        topBar.addView(btnReload)

        // Tombol Keluar Ujian (Memerlukan PIN Pengawas)
        val btnExitExam = Button(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                84
            )
            text = "Keluar"
            textSize = 12f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#DC2626"))
                cornerRadius = 14f
            }
            setPadding(24, 0, 24, 0)
            setOnClickListener {
                showExitPinDialog()
            }
        }
        topBar.addView(btnExitExam)

        examLayout.addView(topBar)

        // Progress Bar Pemuatan Halaman Web
        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                8
            )
            max = 100
            visibility = View.GONE
        }
        examLayout.addView(progressBar)

        // Komponen WebView
        webView = WebView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }
        examLayout.addView(webView)

        rootContainer.addView(homeLayout)
        rootContainer.addView(examLayout)
        setContentView(rootContainer)
    }

    /**
     * Helper untuk membuat tombol pilihan kelas yang rapi dan responsif.
     */
    private fun createClassButton(
        title: String,
        subtitle: String,
        primaryColor: String,
        isLast: Boolean = false,
        onClick: () -> Unit
    ): LinearLayout {
        return LinearLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                if (!isLast) bottomMargin = 20
            }
            orientation = LinearLayout.VERTICAL
            setPadding(28, 24, 28, 24)
            isClickable = true
            isFocusable = true
            background = GradientDrawable().apply {
                setColor(Color.parseColor(primaryColor))
                cornerRadius = 20f
            }
            elevation = 4f

            val tvTitle = TextView(this@MainActivity).apply {
                text = title
                textSize = 16f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
            }

            val tvSub = TextView(this@MainActivity).apply {
                text = subtitle
                textSize = 12f
                setTextColor(Color.parseColor("#E2E8F0"))
                setPadding(0, 4, 0, 0)
            }

            addView(tvTitle)
            addView(tvSub)
            setOnClickListener { onClick() }
        }
    }

    /**
     * Membuka profil Instagram Developer melalui browser eksternal / aplikasi Instagram
     * khusus saat berada di halaman awal sebelum ujian dimulai.
     */
    private fun openDeveloperInstagram() {
        if (isExamActive) return
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(DEVELOPER_INSTAGRAM_URL))
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Tidak dapat membuka tautan Instagram.", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Mengatur konfigurasi WebView agar aman, mendukung CBT modern, dan memblokir
     * navigasi ke luar whitelist domain.
     */
    @SuppressLint("SetJavaScriptEnabled")
    private fun setupSecureWebView() {
        val settings: WebSettings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.databaseEnabled = true
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true
        settings.setSupportZoom(true)
        settings.builtInZoomControls = true
        settings.displayZoomControls = false
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        settings.javaScriptCanOpenWindowsAutomatically = false
        settings.setSupportMultipleWindows(false)
        settings.cacheMode = WebSettings.LOAD_DEFAULT
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE

        // Nonaktifkan fitur long-click (copy/paste/share teks soal)
        webView.setOnLongClickListener { true }
        webView.isLongClickable = false
        webView.isHapticFeedbackEnabled = false

        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(webView, true)

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val targetUri = request?.url ?: return true
                return handleUrlNavigation(targetUri)
            }

            @Deprecated("Deprecated in Java")
            override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                if (url.isNullOrEmpty()) return true
                return handleUrlNavigation(Uri.parse(url))
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                progressBar.visibility = View.VISIBLE
                tvConnectionStatus.text = "Memuat halaman ujian..."
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                progressBar.visibility = View.GONE
                tvConnectionStatus.text = "Terhubung • $currentExamTitle"
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame == true) {
                    progressBar.visibility = View.GONE
                    tvConnectionStatus.text = "Gagal memuat halaman. Periksa koneksi."
                }
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progressBar.progress = newProgress
                if (newProgress == 100) {
                    progressBar.visibility = View.GONE
                }
            }

            override fun onJsAlert(
                view: WebView?,
                url: String?,
                message: String?,
                result: JsResult?
            ): Boolean {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Informasi Ujian")
                    .setMessage(message ?: "")
                    .setPositiveButton("OK") { _, _ -> result?.confirm() }
                    .setCancelable(false)
                    .show()
                return true
            }

            override fun onJsConfirm(
                view: WebView?,
                url: String?,
                message: String?,
                result: JsResult?
            ): Boolean {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Konfirmasi Ujian")
                    .setMessage(message ?: "")
                    .setPositiveButton("Ya") { _, _ -> result?.confirm() }
                    .setNegativeButton("Batal") { _, _ -> result?.cancel() }
                    .setCancelable(false)
                    .show()
                return true
            }
        }
    }

    /**
     * Memvalidasi setiap URL yang dibuka di dalam WebView terhadap whitelist domain.
     */
    private fun handleUrlNavigation(uri: Uri): Boolean {
        val scheme = uri.scheme?.lowercase() ?: ""
        val host = uri.host?.lowercase() ?: ""

        if (scheme != "http" && scheme != "https") {
            Toast.makeText(this, "Skema tautan diblokir demi keamanan ujian.", Toast.LENGTH_SHORT).show()
            return true
        }

        val isWhitelisted = ALLOWED_DOMAINS.any { allowed ->
            host == allowed || host.endsWith(".$allowed")
        }

        return if (isWhitelisted) {
            false // Izinkan WebView memuat URL
        } else {
            Toast.makeText(
                this,
                "Akses diblokir! Domain ($host) tidak terdaftar dalam whitelist ujian.",
                Toast.LENGTH_LONG
            ).show()
            true // Blokir navigasi ke luar domain ujian
        }
    }

    /**
     * Memulai sesi ujian untuk kelas yang dipilih.
     */
    private fun startExamSession(examTitle: String, examUrl: String) {
        if (!isNetworkAvailable()) {
            AlertDialog.Builder(this)
                .setTitle("Koneksi Internet Terputus")
                .setMessage("Pastikan perangkat terhubung ke jaringan Wi-Fi atau data seluler sekolah sebelum memulai ujian.")
                .setPositiveButton("Coba Lagi", null)
                .show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Konfirmasi Mulai Ujian")
            .setMessage("Anda akan memasuki sesi $examTitle.\n\nSelama ujian berlangsung:\n• Aplikasi akan dikunci dalam mode layar penuh.\n• Keluar dari aplikasi tanpa izin pengawas akan tercatat sebagai pelanggaran.\n\nLanjutkan?")
            .setPositiveButton("Mulai Ujian") { _, _ ->
                activateExamMode(examTitle, examUrl)
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun activateExamMode(examTitle: String, examUrl: String) {
        isExamActive = true
        violationCount = 0
        currentExamTitle = examTitle
        currentExamUrl = examUrl

        tvHeaderTitle.text = examTitle
        homeLayout.visibility = View.GONE
        examLayout.visibility = View.VISIBLE

        // Bersihkan cache & riwayat sesi sebelumnya agar bersih
        webView.clearCache(true)
        webView.clearHistory()
        webView.loadUrl(examUrl)

        // Aktifkan Screen Pinning / Lock Task Mode jika didukung sistem
        try {
            startLockTask()
        } catch (_: Exception) {
            // Tetap berjalan aman jika perangkat tidak mengizinkan LockTask otomatis
        }

        enableImmersiveMode()
        securityHandler.removeCallbacks(fullscreenEnforcer)
        securityHandler.post(fullscreenEnforcer)
    }

    /**
     * Mengakhiri sesi ujian dan kembali ke halaman awal setelah verifikasi PIN.
     */
    private fun endExamSession() {
        isExamActive = false
        securityHandler.removeCallbacks(fullscreenEnforcer)

        try {
            stopLockTask()
        } catch (_: Exception) {
        }

        webView.stopLoading()
        webView.loadUrl("about:blank")
        webView.clearHistory()

        examLayout.visibility = View.GONE
        homeLayout.visibility = View.VISIBLE
        enableImmersiveMode()
    }

    /**
     * Dialog konfirmasi keluar ujian menggunakan PIN Pengawas.
     */
    private fun showExitPinDialog() {
        val pinInput = EditText(this).apply {
            hint = "Masukkan PIN Keluar"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            gravity = Gravity.CENTER
            setPadding(32, 24, 32, 24)
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 8)
            addView(pinInput)
        }

        AlertDialog.Builder(this)
            .setTitle("Keluar dari Sesi Ujian")
            .setMessage("Masukkan PIN Pengawas untuk mengakhiri ujian dan kembali ke menu utama.")
            .setView(container)
            .setPositiveButton("Verifikasi & Keluar") { _, _ ->
                val enteredPin = pinInput.text.toString().trim()
                if (enteredPin == EXIT_PIN) {
                    endExamSession()
                } else {
                    Toast.makeText(this, "PIN salah! Anda tetap berada di halaman ujian.", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    /**
     * Mencegah tombol Back menutup aplikasi secara tidak sengaja.
     */
    private fun setupBackNavigationHandler() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (isExamActive) {
                    if (webView.canGoBack()) {
                        webView.goBack()
                    } else {
                        showExitPinDialog()
                    }
                } else {
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("Keluar Aplikasi")
                        .setMessage("Apakah Anda yakin ingin menutup ExamBrowser CBT SMK?")
                        .setPositiveButton("Keluar") { _, _ -> finish() }
                        .setNegativeButton("Batal", null)
                        .show()
                }
            }
        })
    }

    /**
     * Menjaga mode layar penuh (Immersive Sticky Fullscreen) untuk menyembunyikan
     * status bar dan navigation bar Android.
     */
    private fun enableImmersiveMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.let { controller ->
                controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                controller.systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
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

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            enableImmersiveMode()
        } else if (isExamActive) {
            // Deteksi jika siswa mencoba menarik notification shade atau dialog sistem
            violationCount++
        }
    }

    override fun onPause() {
        super.onPause()
        if (isExamActive) {
            violationCount++
            // Coba tarik kembali tugas ke depan jika siswa menekan tombol Home / Recent Apps
            try {
                val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                activityManager.moveTaskToFront(taskId, 0)
            } catch (_: Exception) {
            }
        }
    }

    override fun onResume() {
        super.onResume()
        enableImmersiveMode()
        if (isExamActive && violationCount > 0) {
            AlertDialog.Builder(this)
                .setTitle("Peringatan Keamanan Ujian")
                .setMessage("Terdeteksi upaya meninggalkan layar ujian (Pelanggaran ke-$violationCount). Harap tetap berada di dalam aplikasi ujian!")
                .setPositiveButton("Mengerti", null)
                .setCancelable(false)
                .show()
        }
    }

    override fun onMultiWindowModeChanged(isInMultiWindowMode: Boolean) {
        super.onMultiWindowModeChanged(isInMultiWindowMode)
        if (isInMultiWindowMode && isExamActive) {
            Toast.makeText(
                this,
                "Mode Split-Screen tidak diizinkan selama ujian berlangsung!",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        // Blokir tombol Recent Apps / Menu / Search saat ujian berlangsung
        if (isExamActive && (keyCode == KeyEvent.KEYCODE_APP_SWITCH || keyCode == KeyEvent.KEYCODE_SEARCH)) {
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun isNetworkAvailable(): Boolean {
        val connectivityManager =
            getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    override fun onDestroy() {
        securityHandler.removeCallbacks(fullscreenEnforcer)
        webView.destroy()
        super.onDestroy()
    }
}
