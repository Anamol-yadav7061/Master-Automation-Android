package com.example.overlay

import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.example.AnamolApp
import com.example.MainActivity
import com.example.R
import com.example.automation.swipeengine.SwipeEngine
import com.example.core.model.AutomationStatus
import com.example.core.model.FloatingPanelConfig
import com.example.core.model.ProfileType
import com.example.core.model.SafetyLimitsConfig
import com.example.domain.model.ClickPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Foreground overlay service providing the draggable Floating Control Panel
 * and on-screen point marker selector using Android WindowManager overlay APIs.
 */
class FloatingPanelService : Service() {

    companion object {
        const val ACTION_START = "com.example.overlay.START"
        const val ACTION_STOP = "com.example.overlay.STOP"
        const val ACTION_EMERGENCY_STOP = "com.example.overlay.EMERGENCY_STOP"
        const val ACTION_TOGGLE_PICKER = "com.example.overlay.TOGGLE_PICKER"
        const val NOTIFICATION_ID = 4102

        fun start(context: Context): Boolean {
            if (!Settings.canDrawOverlays(context)) return false
            val intent = Intent(context, FloatingPanelService::class.java).apply {
                action = ACTION_START
            }
            return runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                true
            }.getOrDefault(false)
        }

        fun stop(context: Context) {
            val intent = Intent(context, FloatingPanelService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.stopService(intent) }
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager

    private var panelView: View? = null
    private var panelParams: WindowManager.LayoutParams? = null
    private var targetMarkerView: View? = null
    private var targetMarkerParams: WindowManager.LayoutParams? = null

    private var isMinimized = false
    private var isTargetVisible = false
    private var currentConfig = FloatingPanelConfig()
    private var currentSafety = SafetyLimitsConfig()
    private var currentStatus = AutomationStatus.IDLE

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                cleanupAndStop()
                return START_NOT_STICKY
            }
            ACTION_EMERGENCY_STOP -> {
                (application as? AnamolApp)?.automationController?.emergencyStop()
                OverlayStateHolder.emitStatus("Emergency Stop triggered from notification.")
                return START_NOT_STICKY
            }
            ACTION_TOGGLE_PICKER -> {
                toggleTargetMarker()
                return START_STICKY
            }
        }

        if (!Settings.canDrawOverlays(this)) {
            OverlayStateHolder.emitStatus("Overlay permission denied. Enable in Permission Center.")
            stopSelf()
            return START_NOT_STICKY
        }

        startForegroundSafely()
        OverlayStateHolder.setPanelRunning(true)

        val app = application as AnamolApp
        serviceScope.launch {
            val initial = app.settingsRepository.settingsFlow.first()
            currentConfig = initial.floatingPanel
            currentSafety = initial.safety
            isMinimized = initial.floatingPanel.compactMode
            attachOrRefreshPanel()

            launch {
                app.settingsRepository.settingsFlow.collect { settings ->
                    currentConfig = settings.floatingPanel
                    currentSafety = settings.safety
                    attachOrRefreshPanel()
                }
            }
            launch {
                app.automationController.telemetry.collect { telemetry ->
                    currentStatus = telemetry.status
                    updateNotification(telemetry.statusMessage)
                    attachOrRefreshPanel()
                }
            }
        }

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        removeOverlays()
        OverlayStateHolder.setPanelRunning(false)
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startForegroundSafely() {
        val notification = buildNotification("Floating panel ready")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(statusText: String) {
        val nm = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(statusText))
    }

    private fun buildNotification(statusText: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val openPending = PendingIntent.getActivity(
            this,
            10,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, FloatingPanelService::class.java).apply {
            action = ACTION_EMERGENCY_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            11,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val closeIntent = Intent(this, FloatingPanelService::class.java).apply {
            action = ACTION_STOP
        }
        val closePending = PendingIntent.getService(
            this,
            12,
            closeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, AnamolApp.CONTROL_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(statusText)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPending)
            .addAction(0, "E-Stop", stopPending)
            .addAction(0, "Close", closePending)
            .build()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachOrRefreshPanel() {
        if (!Settings.canDrawOverlays(this)) {
            cleanupAndStop()
            return
        }

        val existingX = panelParams?.x ?: currentConfig.xOffset
        val existingY = panelParams?.y ?: currentConfig.yOffset
        removePanelOnly()

        val scale = currentConfig.sizeScale.coerceIn(0.75f, 1.35f)
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            val padH = dp(8, scale)
            val padV = dp(8, scale)
            setPadding(padH, padV, padH, padV)
            alpha = currentConfig.alpha.coerceIn(0.45f, 1.0f)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#22262B"))
                cornerRadius = dp(18, scale).toFloat()
                setStroke(dp(1, scale), Color.parseColor("#373D44"))
            }
        }

        val dragHeader = TextView(this).apply {
            text = if (isMinimized) "MA" else "MASTER"
            setTextColor(Color.parseColor("#8BA99A"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f * scale)
            gravity = Gravity.CENTER
            setPadding(dp(6, scale), dp(2, scale), dp(6, scale), dp(4, scale))
        }
        container.addView(dragHeader)

        if (!isMinimized) {
            if (currentConfig.showStartPause) {
                val isActive = currentStatus == AutomationStatus.RUNNING ||
                    currentStatus == AutomationStatus.COUNTDOWN
                val label = when {
                    isActive -> "PAUSE"
                    currentStatus == AutomationStatus.PAUSED -> "RESUME"
                    else -> "START"
                }
                val color = when {
                    isActive -> "#C49A62"
                    currentStatus == AutomationStatus.PAUSED -> "#8BA99A"
                    else -> "#8BA99A"
                }
                container.addView(makePanelButton(label, color, scale) {
                    handleStartPauseResume()
                })
            }

            if (currentConfig.showStop) {
                container.addView(makePanelButton("STOP", "#C97570", scale) {
                    (application as AnamolApp).automationController.emergencyStop()
                })
            }

            if (currentConfig.showAddPoint) {
                container.addView(makePanelButton("+ POINT", "#788FA5", scale) {
                    toggleTargetMarker()
                })
            }

            if (currentConfig.showAddSwipe) {
                container.addView(makePanelButton("+ SWIPE", "#788FA5", scale) {
                    addQuickSwipeSegment()
                })
            }
        } else {
            container.addView(makePanelButton(
                label = if (currentStatus == AutomationStatus.RUNNING) "II" else "▶",
                accentHex = "#8BA99A",
                scale = scale
            ) { handleStartPauseResume() })
        }

        if (currentConfig.showMinimize) {
            container.addView(
                makePanelButton(if (isMinimized) "EXPAND" else "MIN", "#858D96", scale) {
                    isMinimized = !isMinimized
                    attachOrRefreshPanel()
                }
            )
        }

        container.addView(makePanelButton("CLOSE", "#858D96", scale) {
            cleanupAndStop()
        })

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = existingX.coerceAtLeast(0)
            y = existingY.coerceAtLeast(80)
        }

        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        dragHeader.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = (initialX + (event.rawX - touchX)).toInt().coerceAtLeast(0)
                    params.y = (initialY + (event.rawY - touchY)).toInt().coerceAtLeast(40)
                    runCatching { windowManager.updateViewLayout(container, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    OverlayStateHolder.emitPositionChanged(params.x, params.y)
                    true
                }
                else -> false
            }
        }

        panelView = container
        panelParams = params
        runCatching { windowManager.addView(container, params) }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun toggleTargetMarker() {
        if (isTargetVisible && targetMarkerView != null) {
            val loc = IntArray(2)
            targetMarkerView?.getLocationOnScreen(loc)
            val centerX = loc[0] + (targetMarkerView?.width ?: 96) / 2f
            val centerY = loc[1] + (targetMarkerView?.height ?: 96) / 2f
            val point = ClickPoint(
                id = System.currentTimeMillis(),
                x = centerX,
                y = centerY,
                delayAfterMs = 300L,
                holdDurationMs = 50L,
                label = "Picked Point"
            )
            OverlayStateHolder.emitPointAdded(point)
            removeTargetMarker()
            isTargetVisible = false
            OverlayStateHolder.emitStatus("Saved point (${centerX.toInt()}, ${centerY.toInt()})")
            return
        }

        val markerSize = dp(64, 1f)
        val marker = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#5522262B"))
                setStroke(dp(2, 1f), Color.parseColor("#C49A62"))
            }
        }
        val dot = TextView(this).apply {
            text = "+"
            setTextColor(Color.parseColor("#C49A62"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            gravity = Gravity.CENTER
        }
        marker.addView(dot)

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            markerSize,
            markerSize,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 460
            y = 1000
        }

        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        marker.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = (initialX + (event.rawX - touchX)).toInt().coerceAtLeast(0)
                    params.y = (initialY + (event.rawY - touchY)).toInt().coerceAtLeast(0)
                    runCatching { windowManager.updateViewLayout(marker, params) }
                    true
                }
                else -> false
            }
        }

        targetMarkerView = marker
        targetMarkerParams = params
        isTargetVisible = true
        runCatching { windowManager.addView(marker, params) }
        OverlayStateHolder.emitStatus("Drag reticle to target, then tap + POINT again to save.")
    }

    private fun handleStartPauseResume() {
        val controller = (application as AnamolApp).automationController
        when (currentStatus) {
            AutomationStatus.RUNNING, AutomationStatus.COUNTDOWN -> controller.pause()
            AutomationStatus.PAUSED -> controller.resume()
            else -> {
                if (OverlayStateHolder.activeMode.value == ProfileType.CLICK) {
                    controller.startClickSession(
                        title = "Overlay Click Session",
                        config = OverlayStateHolder.clickConfig.value,
                        safetyLimits = currentSafety
                    )
                } else {
                    controller.startSwipeSession(
                        title = "Overlay Swipe Session",
                        config = OverlayStateHolder.swipeConfig.value,
                        safetyLimits = currentSafety
                    )
                }
            }
        }
    }

    private fun addQuickSwipeSegment() {
        val dm = resources.displayMetrics
        val seg = SwipeEngine.buildPresetSegment(
            id = System.currentTimeMillis(),
            direction = OverlayStateHolder.swipeConfig.value.direction,
            screenWidth = dm.widthPixels.toFloat(),
            screenHeight = dm.heightPixels.toFloat()
        )
        OverlayStateHolder.emitSwipeAdded(seg)
        OverlayStateHolder.emitStatus("Added swipe preset from floating panel.")
    }

    private fun makePanelButton(
        label: String,
        accentHex: String,
        scale: Float,
        onClick: () -> Unit
    ): TextView {
        return TextView(this).apply {
            text = label
            setTextColor(Color.parseColor(accentHex))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f * scale)
            gravity = Gravity.CENTER
            minWidth = dp(64, scale)
            minHeight = dp(36, scale)
            setPadding(dp(8, scale), dp(6, scale), dp(8, scale), dp(6, scale))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#2C3137"))
                cornerRadius = dp(10, scale).toFloat()
                setStroke(dp(1, scale), Color.parseColor("#373D44"))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(5, scale)
            }
            setOnClickListener { onClick() }
        }
    }

    private fun removePanelOnly() {
        panelView?.let { runCatching { windowManager.removeView(it) } }
        panelView = null
    }

    private fun removeTargetMarker() {
        targetMarkerView?.let { runCatching { windowManager.removeView(it) } }
        targetMarkerView = null
        targetMarkerParams = null
    }

    private fun removeOverlays() {
        removePanelOnly()
        removeTargetMarker()
        isTargetVisible = false
    }

    private fun cleanupAndStop() {
        removeOverlays()
        OverlayStateHolder.setPanelRunning(false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun dp(value: Int, scale: Float): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value * scale,
            resources.displayMetrics
        ).toInt()
}
