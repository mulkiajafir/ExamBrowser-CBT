package com.yaspi.smarttest

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputFilter
import android.text.InputType
import android.text.SpannableString
import android.text.Spanned
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.text.style.ForegroundColorSpan
import android.text.style.UnderlineSpan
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
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.Calendar

class MainActivity : AppCompatActivity() {

    private lateinit var lobbyLayout: LinearLayout
    private lateinit var examLayout: LinearLayout
    private lateinit var webView: WebView
    private lateinit var tvHeaderTitle: TextView
    private lateinit var tvViolationStatus: TextView

    private var isExamActive = false
    private var isExitDialogOpen = false
    private var isNavigatingPage = false
    private var isExitingApp = false
    private var isAppInForeground = true
    private var violationCount = 0
    private var toneGenerator: ToneGenerator? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private val grades = listOf(10, 11, 12)

    private val examUrls = mapOf(
        10 to "https://srv2218920.hstgr.cloud/abt10/",
        11 to "https://srv2218920.hstgr.cloud/abt11/",
        12 to "https://srv2218920.hstgr.cloud/abt12/"
    )

    private val allowedDomainPrefix = "https://srv2218920.hstgr.cloud/"
    private val developerInstagramUrl = "https://www.instagram.com/mulkiifirmansyah/"

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Blokir screenshot & rekam layar di tingkat OS Android
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        toneGenerator = ToneGenerator(AudioManager.STREAM_ALARM, 100)

        setupUI()
        enableImmersiveFullscreen()
    }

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

        val lobbyScroll = ScrollView(this).apply {
            isFillViewport = true
            background = createGradientDrawable("#1E3A8A", "#4C1D95")
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }

        // Lobby pilih kelas dengan nuansa gradasi biru - ungu
        lobbyLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding((28 * density).toInt(), (28 * density).toInt(), (28 * density).toInt(), (20 * density).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }

        // Logo sekolah SMK di bagian atas lobby
        val logoView = ImageView(this).apply {
            setImageResource(R.drawable.smk)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            val size = (130 * density).toInt()
            layoutParams = LinearLayout.LayoutParams(size, size).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                setMargins(0, 0, 0, (16 * density).toInt())
            }
        }

        val badge = TextView(this).apply {
            text = "  KEAMANAN PINTAR AKTIF  "
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#E0E7FF"))
            background = createGradientDrawable("#2563EB", "#7C3AED", 50f)
            setPadding((14 * density).toInt(), (6 * density).toInt(), (14 * density).toInt(), (6 * density).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                setMargins(0, 0, 0, (10 * density).toInt())
            }
        }

        val title = TextView(this).apply {
            text = "YASPI SMART TEST"
            textSize = 26f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, (6 * density).toInt())
        }

        val subtitle = TextView(this).apply {
            text = "Pilih kelas untuk memulai ujian.\nMengetik password & pindah soal aman tanpa alarm."
            textSize = 13f
            setTextColor(Color.parseColor("#C7D2FE"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, (28 * density).toInt())
        }

        lobbyLayout.addView(logoView)
        lobbyLayout.addView(badge)
        lobbyLayout.addView(title)
        lobbyLayout.addView(subtitle)

        val buttonGradients = mapOf(
            10 to Pair("#2563EB", "#6D28D9"),
            11 to Pair("#1D4ED8", "#7C3AED"),
            12 to Pair("#3B82F6", "#9333EA")
        )

        grades.forEach { grade ->
            val colors = buttonGradients[grade]!!
            val btn = Button(this).apply {
                text = "MASUK UJIAN KELAS $grade"
                textSize = 15.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                background = createGradientDrawable(colors.first, colors.second, 18f, "#93C5FD")
                elevation = 8 * density
                setPadding((22 * density).toInt(), (17 * density).toInt(), (22 * density).toInt(), (17 * density).toInt())
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 0, 0, (14 * density).toInt())
                }
                layoutParams = params
                setOnClickListener { startExam(grade) }
            }
            lobbyLayout.addView(btn)
        }

        val footerSpacer = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            ).apply {
                minimumHeight = (20 * density).toInt()
            }
        }
        lobbyLayout.addView(footerSpacer)

        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val prefix = "© $currentYear | Developed by "
        val developerName = "Mulki Firmansah"
        val fullFooter = prefix + developerName

        val spannableFooter = SpannableString(fullFooter).apply {
            val start = prefix.length
            val end = fullFooter.length
            val span = object : ClickableSpan() {
                override fun onClick(widget: View) {
                    openDeveloperInstagram()
                }
            }
            setSpan(span, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(
                ForegroundColorSpan(Color.parseColor("#E0E7FF")),
                start,
                end,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            setSpan(UnderlineSpan(), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        val tvFooter = TextView(this).apply {
            text = spannableFooter
            textSize = 11.5f
            setTextColor(Color.parseColor("#C7D2FE"))
            movementMethod = LinkMovementMethod.getInstance()
            highlightColor = Color.TRANSPARENT
            gravity = Gravity.CENTER
            setPadding(0, (8 * density).toInt(), 0, (4 * density).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        lobbyLayout.addView(tvFooter)

        lobbyScroll.addView(lobbyLayout)

        // Layar ujian aktif
        examLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = createGradientDrawable("#1E3A8A", "#5B21B6")
            setPadding((14 * density).toInt(), (10 * density).toInt(), (14 * density).toInt(), (10 * density).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val infoContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        tvHeaderTitle = TextView(this).apply {
            text = "YASPI SMART TEST"
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
        }

        tvViolationStatus = TextView(this).apply {
            text = "Aman (0 Pelanggaran)"
            textSize = 11f
            setTextColor(Color.parseColor("#6EE7B7"))
        }

        infoContainer.addView(tvHeaderTitle)
        infoContainer.addView(tvViolationStatus)

        val btnRefresh = Button(this).apply {
            text = "REFRESH"
            textSize = 11.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            background = createGradientDrawable("#0284C7", "#2563EB", 12f, "#7DD3FC")
            setPadding((12 * density).toInt(), (8 * density).toInt(), (12 * density).toInt(), (8 * density).toInt())
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, (8 * density).toInt(), 0) }
            layoutParams = params
            setOnClickListener {
                markSafeNavigation()
                webView.reload()
                Toast.makeText(this@MainActivity, "Menyegarkan halaman soal...", Toast.LENGTH_SHORT).show()
            }
        }

        val btnExit = Button(this).apply {
            text = "KELUAR"
            textSize = 11.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            background = createGradientDrawable("#DC2626", "#991B1B", 12f, "#FCA5A5")
            setPadding((12 * density).toInt(), (8 * density).toInt(), (12 * density).toInt(), (8 * density).toInt())
            setOnClickListener { showExitDialog() }
        }

        topBar.addView(infoContainer)
        topBar.addView(btnRefresh)
        topBar.addView(btnExit)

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
            setOnLongClickListener { true }
            isLongClickable = false

            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    // Berpindah soal atau halaman dalam ujian dianggap aman
                    markSafeNavigation()
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    markSafeNavigation()
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val url = request?.url.toString()
                    return if (url.startsWith(allowedDomainPrefix)) {
                        markSafeNavigation()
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

        rootLayout.addView(lobbyScroll)
        rootLayout.addView(examLayout)
        setContentView(rootLayout)
    }

    private fun openDeveloperInstagram() {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(developerInstagramUrl))
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, "Tidak dapat membuka tautan Instagram.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun markSafeNavigation() {
        isNavigatingPage = true
        mainHandler.removeCallbacks(resetNavigationRunnable)
        mainHandler.postDelayed(resetNavigationRunnable, 1500)
    }

    private val resetNavigationRunnable = Runnable {
        isNavigatingPage = false
    }

    private fun startExam(grade: Int) {
        val url = examUrls[grade] ?: return
        isExamActive = true
        isExitingApp = false
        isAppInForeground = true
        violationCount = 0
        updateViolationLabel()

        markSafeNavigation()
        tvHeaderTitle.text = "YASPI SMART TEST • KELAS $grade"
        lobbyLayout.parent?.let { (it as? View)?.visibility = View.GONE }
        examLayout.visibility = View.VISIBLE

        webView.loadUrl(url)
        webView.requestFocus()
        enableImmersiveFullscreen()

        try {
            startLockTask()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun recordViolation(reason: String) {
        if (!isExamActive || isExitDialogOpen || isExitingApp || isNavigatingPage) return

        violationCount++
        updateViolationLabel()
        toneGenerator?.startTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 900)
        Toast.makeText(this, "PELANGGARAN ($violationCount): $reason", Toast.LENGTH_LONG).show()
        enableImmersiveFullscreen()
    }

    private fun updateViolationLabel() {
        if (violationCount == 0) {
            tvViolationStatus.text = "Aman (0 Pelanggaran)"
            tvViolationStatus.setTextColor(Color.parseColor("#6EE7B7"))
        } else {
            tvViolationStatus.text = "Terdeteksi: $violationCount Pelanggaran"
            tvViolationStatus.setTextColor(Color.parseColor("#FCA5A5"))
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
            filters = arrayOf(InputFilter.AllCaps())
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 30, 50, 10)
            addView(input)
        }

        AlertDialog.Builder(this)
            .setTitle("Konfirmasi Keluar Ujian")
            .setMessage("Ketik kata SELESAI untuk keluar dan menutup aplikasi:")
            .setView(container)
            .setCancelable(false)
            .setPositiveButton("KELUAR") { _, _ ->
                if (input.text.toString().trim() == "SELESAI") {
                    exitAndCloseAppCompletely()
                } else {
                    isExitDialogOpen = false
                    toneGenerator?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 400)
                    Toast.makeText(this, "Ketik SELESAI dengan tepat untuk keluar", Toast.LENGTH_SHORT).show()
                    enableImmersiveFullscreen()
                }
            }
            .setNegativeButton("BATAL") { _, _ ->
                isExitDialogOpen = false
                enableImmersiveFullscreen()
            }
            .show()
    }

    // Menutup aplikasi sepenuhnya agar tidak muncul lagi saat HP dibuka ulang
    private fun exitAndCloseAppCompletely() {
        isExitingApp = true
        isExamActive = false
        isExitDialogOpen = false
        mainHandler.removeCallbacksAndMessages(null)

        try {
            stopLockTask()
        } catch (_: Exception) {
        }

        try {
            webView.loadUrl("about:blank")
            webView.destroy()
        } catch (_: Exception) {
        }

        try {
            toneGenerator?.release()
            toneGenerator = null
        } catch (_: Exception) {
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            finishAndRemoveTask()
        } else {
            finishAffinity()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (isExamActive) {
            markSafeNavigation()
            if (webView.canGoBack()) {
                webView.goBack()
            } else {
                toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP2, 250)
                Toast.makeText(this, "Tombol Kembali dikunci saat ujian", Toast.LENGTH_SHORT).show()
            }
        } else {
            super.onBackPressed()
        }
    }

    // Deteksi keluar aplikasi / minimize (tidak terpicu saat muncul keyboard angka/huruf)
    override fun onStop() {
        super.onStop()
        if (isExamActive && !isExitDialogOpen && !isExitingApp && !isNavigatingPage) {
            isAppInForeground = false
            recordViolation("Keluar dari aplikasi ujian")
        }
    }

    override fun onResume() {
        super.onResume()
        if (isExitingApp) return
        isAppInForeground = true
        enableImmersiveFullscreen()
        if (isExamActive) {
            try {
                startLockTask()
            } catch (_: Exception) {
            }
        }
    }

    // Fokus jendela hanya memicu pelanggaran bila aplikasi sudah berada di luar foreground
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (isExitingApp) return
        if (hasFocus) {
            enableImmersiveFullscreen()
        } else if (isExamActive && !isExitDialogOpen && !isNavigatingPage && !isAppInForeground) {
            recordViolation("Panel notifikasi / jendela lain aktif")
        }
    }

    // Deteksi layar belah / aplikasi mengambang (multi-window)
    override fun onMultiWindowModeChanged(isInMultiWindowMode: Boolean) {
        super.onMultiWindowModeChanged(isInMultiWindowMode)
        if (!isExitingApp && isExamActive && isInMultiWindowMode) {
            recordViolation("Layar belah / aplikasi mengambang dilarang")
        }
    }

    // Deteksi Picture-in-Picture / jendela mengambang
    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode)
        if (!isExitingApp && isExamActive && isInPictureInPictureMode) {
            recordViolation("Mode jendela mengambang dilarang")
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
