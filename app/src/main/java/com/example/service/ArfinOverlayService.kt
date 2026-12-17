package com.example.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.text.TextUtils
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.core.ArfinRuntimeContainer
import com.example.core.SecureCredentialStore
import com.example.voice.VoiceState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val TAG = "ArfinOverlayService"
private const val CHANNEL_ID = "arfin_overlay_channel"
private const val NOTIF_ID = 4202
private const val ACTION_SHOW = "com.example.action.SHOW_OVERLAY"
private const val ACTION_HIDE = "com.example.action.HIDE_OVERLAY"

class ArfinOverlayService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var runtime: ArfinRuntimeContainer
    private lateinit var windowManager: WindowManager

    private var rootView: LinearLayout? = null
    private var bubbleContainer: LinearLayout? = null
    private var bubbleTitleView: TextView? = null
    private var bubbleDotView: View? = null

    private var cardContainer: LinearLayout? = null
    private var stateBadgeView: TextView? = null
    private var heardTextView: TextView? = null
    private var replyTextView: TextView? = null
    private var autoMicBtn: Button? = null
    private var enableA11yBtn: Button? = null
    private var commandInput: EditText? = null

    private var layoutParams: WindowManager.LayoutParams? = null
    private var isExpanded = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        runtime = ArfinRuntimeContainer.getInstance(this)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        ensureNotificationChannel()
        startForegroundSafely()
        buildOverlayView()
        attachObservers()
        _isShowing.value = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_HIDE) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (runtime.latestSettings.value.autoListening) {
            startHandsFreeIfPermitted()
        }
        return START_STICKY
    }

    private fun startForegroundSafely() {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE
        )
        val closeIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, ArfinOverlayService::class.java).setAction(ACTION_HIDE),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notif: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("ARFIN Overlay Active")
            .setContentText("কথা বলো বা স্ক্রিনের যেকোনো কাজ বলো — ভাসমান ARFIN প্রস্তুত।")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openAppIntent)
            .addAction(0, "Close Overlay", closeIntent)
            .build()

        val hasMic = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val fgType = if (hasMic) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            } else {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            }
            startForeground(NOTIF_ID, notif, fgType)
        } else {
            startForeground(NOTIF_ID, notif)
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    "ARFIN Floating Overlay",
                    NotificationManager.IMPORTANCE_LOW
                )
                nm.createNotificationChannel(ch)
            }
        }
    }

    private fun dp(v: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        v.toFloat(),
        resources.displayMetrics
    ).toInt()

    private fun buildOverlayView() {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(16)
            y = dp(120)
        }
        layoutParams = lp

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        rootView = root

        // 1. Collapsed Floating Bubble Pill
        val bubbleBg = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.parseColor("#0EA5E9"), Color.parseColor("#1D4ED8"))
        ).apply {
            cornerRadius = dp(28).toFloat()
            setStroke(dp(2), Color.parseColor("#BAE6FD"))
        }

        val bubble = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = bubbleBg
            elevation = dp(10).toFloat()
            setPadding(dp(14), dp(10), dp(14), dp(10))
        }
        val dot = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#22C55E"))
            }
        }
        bubbleDotView = dot
        bubble.addView(dot, LinearLayout.LayoutParams(dp(11), dp(11)).apply {
            marginEnd = dp(8)
        })
        val bTitle = TextView(this).apply {
            text = "ARFIN"
            setTextColor(Color.WHITE)
            textSize = 14f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        bubbleTitleView = bTitle
        bubble.addView(bTitle)

        attachDragAndTap(bubble)
        bubbleContainer = bubble
        root.addView(bubble)

        // 2. Expanded Control HUD Card
        val cardBg = GradientDrawable().apply {
            setColor(Color.parseColor("#F5F0F7FF"))
            cornerRadius = dp(22).toFloat()
            setStroke(dp(2), Color.parseColor("#38BDF8"))
        }
        val cardWidth = (resources.displayMetrics.widthPixels * 0.88f).toInt().coerceAtMost(dp(360))
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBg
            elevation = dp(14).toFloat()
            setPadding(dp(14), dp(12), dp(14), dp(12))
            visibility = View.GONE
        }
        cardContainer = card

        // Header Row (Draggable)
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val headerTitle = TextView(this).apply {
            text = "ARFIN Overlay"
            setTextColor(Color.parseColor("#0F172A"))
            textSize = 15f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        val badge = TextView(this).apply {
            text = "Ready"
            setTextColor(Color.parseColor("#0369A1"))
            textSize = 11f
            setPadding(dp(8), dp(2), dp(8), dp(2))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#E0F2FE"))
                cornerRadius = dp(12).toFloat()
            }
        }
        stateBadgeView = badge
        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(headerTitle)
            addView(badge, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(2) })
        }
        header.addView(titleCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        header.addView(makeSmallActionChip("অ্যাপ") {
            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            stopSelf()
        })
        header.addView(makeSmallActionChip("–") { setExpandedMode(false) })
        header.addView(makeSmallActionChip("✕") { stopSelf() })
        attachDragAndTap(header, toggleOnTap = false)
        card.addView(header)

        // Status / Transcript / Reply Output Box
        val heardTv = TextView(this).apply {
            text = ""
            setTextColor(Color.parseColor("#0369A1"))
            textSize = 12f
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            visibility = View.GONE
        }
        heardTextView = heardTv
        card.addView(heardTv, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(8) })

        val replyScroll = ScrollView(this)
        val replyTv = TextView(this).apply {
            text = "কথা বলো বা নিচে কাজের নির্দেশ লেখো!"
            setTextColor(Color.parseColor("#1E293B"))
            textSize = 13f
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), Color.parseColor("#CBD5E1"))
            }
        }
        replyTextView = replyTv
        replyScroll.addView(replyTv)
        card.addView(replyScroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(96)
        ).apply { topMargin = dp(6) })

        // Quick Controls Scroll Strip
        val actionsScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
        }
        val actionsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        val micBtn = makeSmallActionChip("Auto Mic: ON") {
            if (runtime.voiceManager.handsFreeEnabled.value) {
                runtime.voiceManager.disableHandsFreeLoop("overlay")
            } else {
                startHandsFreeIfPermitted()
            }
        }
        autoMicBtn = micBtn
        actionsRow.addView(micBtn)

        val a11yBtn = makeSmallActionChip("Accessibility চালু করো") {
            runtime.phoneControl.openAccessibilitySettings()
        }
        enableA11yBtn = a11yBtn
        actionsRow.addView(a11yBtn)

        actionsRow.addView(makeSmallActionChip("স্ক্রল ↓") {
            ArfinAccessibilityService.instance?.performScrollDown()
        })
        actionsRow.addView(makeSmallActionChip("ব্যাক") {
            ArfinAccessibilityService.instance?.navigateBack()
        })
        actionsRow.addView(makeSmallActionChip("হোম") {
            ArfinAccessibilityService.instance?.navigateHome()
        })
        actionsRow.addView(makeSmallActionChip("স্ক্রিনশট") {
            ArfinAccessibilityService.instance?.takeSystemScreenshot()
        })
        actionsScroll.addView(actionsRow)
        card.addView(actionsScroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(8) })

        // Text Command Bar
        val inputRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val et = EditText(this).apply {
            hint = "যেকোনো ২-৩ কাজের নির্দেশ লেখো..."
            setTextColor(Color.parseColor("#0F172A"))
            setHintTextColor(Color.parseColor("#64748B"))
            textSize = 13f
            maxLines = 2
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), Color.parseColor("#94A3B8"))
            }
        }
        commandInput = et
        val sendBtn = Button(this).apply {
            text = "করো"
            textSize = 12f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#0284C7"))
                cornerRadius = dp(14).toFloat()
            }
            setOnClickListener {
                val cmd = et.text?.toString()?.trim().orEmpty()
                if (cmd.isNotEmpty()) {
                    et.setText("")
                    submitCommandFromOverlay(cmd)
                }
            }
        }
        inputRow.addView(et, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginEnd = dp(6)
        })
        inputRow.addView(sendBtn, LinearLayout.LayoutParams(dp(64), dp(42)))
        card.addView(inputRow, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(8) })

        root.addView(card, LinearLayout.LayoutParams(cardWidth, LinearLayout.LayoutParams.WRAP_CONTENT))

        runCatching {
            windowManager.addView(root, lp)
        }.onFailure {
            Log.e(TAG, "Failed to add overlay window", it)
            stopSelf()
        }
    }

    private fun makeSmallActionChip(label: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 11f
            isAllCaps = false
            minHeight = dp(34)
            minimumHeight = dp(34)
            minWidth = dp(40)
            minimumWidth = dp(40)
            setPadding(dp(10), dp(4), dp(10), dp(4))
            setTextColor(Color.parseColor("#0F172A"))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#E0F2FE"))
                cornerRadius = dp(12).toFloat()
            }
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginEnd = dp(6)
            }
            layoutParams = lp
            setOnClickListener { onClick() }
        }
    }

    private fun attachDragAndTap(target: View, toggleOnTap: Boolean = true) {
        var initX = 0
        var initY = 0
        var downRawX = 0f
        var downRawY = 0f

        target.setOnTouchListener { _, event ->
            val lp = layoutParams ?: return@setOnTouchListener false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    initX = lp.x
                    initY = lp.y
                    downRawX = event.rawX
                    downRawY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    lp.x = initX + (event.rawX - downRawX).toInt()
                    lp.y = initY + (event.rawY - downRawY).toInt()
                    runCatching { windowManager.updateViewLayout(rootView, lp) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val dx = abs(event.rawX - downRawX)
                    val dy = abs(event.rawY - downRawY)
                    if (toggleOnTap && dx < dp(8) && dy < dp(8)) {
                        setExpandedMode(true)
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun setExpandedMode(expand: Boolean) {
        isExpanded = expand
        bubbleContainer?.visibility = if (expand) View.GONE else View.VISIBLE
        cardContainer?.visibility = if (expand) View.VISIBLE else View.GONE
        val lp = layoutParams ?: return
        lp.flags = if (expand) {
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        } else {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        }
        runCatching { windowManager.updateViewLayout(rootView, lp) }
    }

    private fun attachObservers() {
        serviceScope.launch {
            combine(
                runtime.voiceManager.voiceState,
                runtime.voiceManager.handsFreeEnabled,
                ArfinAccessibilityService.isConnected
            ) { vState, hfOn, accOn -> Triple(vState, hfOn, accOn) }
                .collect { (vState, hfOn, accOn) ->
                    val statusText = when {
                        vState == VoiceState.LISTENING -> "শুনছি..."
                        vState == VoiceState.PROCESSING -> "কাজ করছি..."
                        vState == VoiceState.SPEAKING -> "কথা বলছি..."
                        vState == VoiceState.SLEEPING -> "Sleeping"
                        hfOn -> "Auto Mic ON"
                        else -> "Paused"
                    }
                    stateBadgeView?.text = statusText
                    bubbleTitleView?.text = if (vState == VoiceState.LISTENING) "ARFIN •" else "ARFIN"
                    val dotColor = when (vState) {
                        VoiceState.LISTENING -> "#22C55E"
                        VoiceState.PROCESSING -> "#F59E0B"
                        VoiceState.SPEAKING -> "#EC4899"
                        else -> if (hfOn) "#38BDF8" else "#94A3B8"
                    }
                    (bubbleDotView?.background as? GradientDrawable)?.setColor(Color.parseColor(dotColor))
                    autoMicBtn?.text = if (hfOn) "Auto Mic: ON" else "Auto Mic: OFF"
                    enableA11yBtn?.visibility = if (accOn) View.GONE else View.VISIBLE
                }
        }

        serviceScope.launch {
            runtime.overlayLastHeard.collect { heard ->
                if (heard.isBlank()) {
                    heardTextView?.visibility = View.GONE
                } else {
                    heardTextView?.visibility = View.VISIBLE
                    heardTextView?.text = "তুমি: $heard"
                }
            }
        }

        serviceScope.launch {
            runtime.overlayReplyText.collect { reply ->
                replyTextView?.text = reply
            }
        }
    }

    private fun startHandsFreeIfPermitted() {
        val hasMic = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (!hasMic) {
            runtime.updateOverlayStatus("মাইক্রোফোন পারমিশন নেই — নিচে লিখে বা অ্যাপে গিয়ে Allow করো।")
            return
        }
        val settings = runtime.latestSettings.value
        val customKey = runtime.credentialStore.getSecret(SecureCredentialStore.KEY_CUSTOM_GEMINI_API_KEY)
        runtime.voiceManager.enableHandsFreeLoop(
            ownerTag = "overlay",
            settings = settings,
            customGeminiApiKey = customKey,
            onResult = { transcript, _ ->
                submitCommandFromOverlay(transcript)
            },
            onError = { err ->
                runtime.updateOverlayStatus(err)
            }
        )
    }

    private fun submitCommandFromOverlay(command: String) {
        serviceScope.launch {
            runtime.handleOverlayCommand(
                rawCommand = command,
                speakReply = true,
                onDoneSpeaking = {
                    if (runtime.voiceManager.handsFreeEnabled.value) {
                        runtime.voiceManager.scheduleHandsFreeRearm(500L)
                    }
                }
            )
        }
    }

    override fun onDestroy() {
        _isShowing.value = false
        if (::runtime.isInitialized) {
            runtime.voiceManager.disableHandsFreeLoop("overlay")
        }
        rootView?.let { v ->
            runCatching { windowManager.removeView(v) }
        }
        rootView = null
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private val _isShowing = MutableStateFlow(false)
        val isShowing: StateFlow<Boolean> = _isShowing.asStateFlow()

        fun show(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, ArfinOverlayService::class.java).setAction(ACTION_SHOW)
            ContextCompat.startForegroundService(context, intent)
        }

        fun hide(context: Context) {
            runCatching {
                context.stopService(Intent(context, ArfinOverlayService::class.java))
            }
        }
    }
}
