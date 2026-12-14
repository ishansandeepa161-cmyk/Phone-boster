package com.ultraboost.pro

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Choreographer
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import androidx.core.app.NotificationCompat

class FloatingHudService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var hudView: TextView
    private lateinit var optimizer: SystemOptimizer
    private val handler = Handler(Looper.getMainLooper())
    private var frameCount = 0
    private var lastFpsTime = System.nanoTime()
    private var currentFps = 60

    companion object {
        var isRunning = false
    }

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            frameCount++
            val elapsed = frameTimeNanos - lastFpsTime
            if (elapsed >= 1_000_000_000L) {
                currentFps = ((frameCount * 1_000_000_000L) / elapsed).toInt().coerceIn(1, 144)
                frameCount = 0
                lastFpsTime = frameTimeNanos
            }
            if (isRunning) {
                Choreographer.getInstance().postFrameCallback(this)
            }
        }
    }

    private val updateRunnable = object : Runnable {
        override fun run() {
            if (!isRunning) return
            val stats = optimizer.getSystemStats()
            hudView.text = "⚡ ${currentFps} FPS  |  RAM ${stats.ramPercent}%  |  ${stats.batteryTemp}°C"
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate() {
        super.onCreate()
        optimizer = SystemOptimizer(this)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel("hud_channel", "Gaming HUD", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
            val notif = NotificationCompat.Builder(this, "hud_channel")
                .setContentTitle("UltraBoost Gaming HUD Active")
                .setSmallIcon(android.R.drawable.ic_media_play)
                .build()
            startForeground(101, notif)
        }

        hudView = TextView(this).apply {
            setTextColor(Color.parseColor("#00FFCC"))
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setPadding(28, 12, 28, 12)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#DD0D1117"))
                cornerRadius = 40f
                setStroke(2, Color.parseColor("#00FFCC"))
            }
            text = "⚡ 60 FPS  |  RAM --%  |  --°C"
        }

        val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 120
        }

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f

        hudView.setOnTouchListener { _: View, event: MotionEvent ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - initialTouchX).toInt()
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    windowManager.updateViewLayout(hudView, params)
                    true
                }
                else -> false
            }
        }

        windowManager.addView(hudView, params)
        isRunning = true
        Choreographer.getInstance().postFrameCallback(frameCallback)
        handler.post(updateRunnable)
    }

    override fun onDestroy() {
        isRunning = false
        handler.removeCallbacks(updateRunnable)
        try {
            windowManager.removeView(hudView)
        } catch (_: Exception) {}
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
