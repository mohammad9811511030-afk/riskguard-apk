package com.riskguard.command

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat

class FloatingOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private var bubbleView: View? = null
    private var panelView: View? = null
    private var isPanelOpen = false

    private var initialX = 0
    private var initialY = 0
    private var initialTouchX = 0f
    private var initialTouchY = 0f

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        startForegroundNotification()
        createFloatingBubble()
    }

    private fun startForegroundNotification() {
        val channelId = "riskguard_overlay_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "RiskGuard Overlay Service",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }

        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("RiskGuard Command فعال است")
            .setContentText("پنجره شناور مدیریت ریسک روی صفحه فعال است")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build()

        startForeground(2001, notification)
    }

    private fun overlayLayoutParams(width: Int, height: Int, x: Int, y: Int): WindowManager.LayoutParams {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        return WindowManager.LayoutParams(
            width,
            height,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            this.x = x
            this.y = y
        }
    }

    private fun createFloatingBubble() {
        val bubble = TextView(this).apply {
            text = "RG"
            setTextColor(Color.WHITE)
            textSize = 14f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#1E293B"))
                setStroke(3, Color.parseColor("#10B981"))
            }
        }

        val params = overlayLayoutParams(130, 130, 30, 250)

        bubble.setOnTouchListener { v, event ->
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
                    windowManager.updateViewLayout(v, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val moved = Math.abs(event.rawX - initialTouchX) > 10 ||
                        Math.abs(event.rawY - initialTouchY) > 10
                    if (!moved) {
                        togglePanel(params.x, params.y + 140)
                    }
                    true
                }
                else -> false
            }
        }

        bubbleView = bubble
        windowManager.addView(bubble, params)
    }

    private fun togglePanel(x: Int, y: Int) {
        if (isPanelOpen) {
            panelView?.let { windowManager.removeView(it) }
            panelView = null
            isPanelOpen = false
            return
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
            background = GradientDrawable().apply {
                cornerRadius = 24f
                setColor(Color.parseColor("#0F172A"))
                setStroke(2, Color.parseColor("#334155"))
            }
        }

        val title = TextView(this).apply {
            text = "RiskGuard Quick Panel"
            setTextColor(Color.parseColor("#38BDF8"))
            textSize = 14f
        }

        val status = TextView(this).apply {
            text = "Overlay Active • Ready"
            setTextColor(Color.parseColor("#E2E8F0"))
            textSize = 12f
        }

        val closeBtn = TextView(this).apply {
            text = "بستن پنل"
            setTextColor(Color.parseColor("#F87171"))
            textSize = 12f
            setPadding(0, 16, 0, 0)
            setOnClickListener {
                togglePanel(x, y)
            }
        }

        container.addView(title)
        container.addView(status)
        container.addView(closeBtn)

        val panelParams = overlayLayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            x.coerceAtLeast(20),
            y.coerceAtLeast(80)
        )

        panelView = container
        windowManager.addView(container, panelParams)
        isPanelOpen = true
    }

    override fun onDestroy() {
        super.onDestroy()
        bubbleView?.let { windowManager.removeView(it) }
        panelView?.let { windowManager.removeView(it) }
    }
}
