package com.launchpad.notepad

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.provider.Settings
import android.view.*
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import kotlin.math.hypot
import kotlin.math.roundToInt

class LaunchpadOverlayService : Service() {
    private lateinit var windowManager: WindowManager
    private var bubbleView: FrameLayout? = null
    private lateinit var layoutParams: WindowManager.LayoutParams

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()
        if (Settings.canDrawOverlays(this)) showFloatingBubble() else stopSelf()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_ENABLED, false).apply()
                stopSelf(); return START_NOT_STICKY
            }
            ACTION_REFRESH -> if (Settings.canDrawOverlays(this)) showFloatingBubble()
        }
        return START_STICKY
    }

    private fun startForegroundNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel(CHANNEL_ID, "Launchpad Floating Bubble", NotificationManager.IMPORTANCE_LOW))
        val openPi = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val stopPi = PendingIntent.getService(this, 1, Intent(this, LaunchpadOverlayService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notif = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_edit).setContentTitle("Launchpad Active")
            .setContentText("Drag anywhere over icons. Tap to open.").setContentIntent(openPi)
            .addAction(0, "Hide Bubble", stopPi).setOngoing(true).build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(NOTIF_ID, notif)
    }

    private fun showFloatingBubble() {
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        bubbleView?.let { runCatching { windowManager.removeView(it) }; bubbleView = null }
        val dm = resources.displayMetrics
        val bs = BubblePrefs.load(this)
        val sizePx = (bs.sizeDp * dm.density).roundToInt()
        val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val savedX = prefs.getInt(KEY_BUBBLE_X, dm.widthPixels - sizePx - (16 * dm.density).roundToInt())
        val savedY = prefs.getInt(KEY_BUBBLE_Y, (dm.heightPixels * 0.38f).roundToInt())
        val container = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL; setColor(Color.parseColor("#E6D4942A"))
                setStroke((2 * dm.density).roundToInt(), Color.parseColor("#CCFFF8EA"))
            }
            alpha = bs.opacityPct / 100f; elevation = 8 * dm.density
        }
        container.addView(TextView(this).apply {
            text = "L"; setTextColor(Color.WHITE); textSize = (bs.sizeDp * 0.4f).coerceIn(15f, 26f)
            typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
        }, FrameLayout.LayoutParams(-1, -1))
        layoutParams = WindowManager.LayoutParams(
            sizePx, sizePx, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = savedX.coerceIn(0, (dm.widthPixels - sizePx).coerceAtLeast(0))
            y = savedY.coerceIn(0, (dm.heightPixels - sizePx).coerceAtLeast(0))
        }
        val slop = ViewConfiguration.get(this).scaledTouchSlop
        var sx = 0; var sy = 0; var dx0 = 0f; var dy0 = 0f; var dragging = false
        container.setOnTouchListener { _, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> { sx = layoutParams.x; sy = layoutParams.y; dx0 = ev.rawX; dy0 = ev.rawY; dragging = false; true }
                MotionEvent.ACTION_MOVE -> {
                    val dx = ev.rawX - dx0; val dy = ev.rawY - dy0
                    if (!dragging && hypot(dx.toDouble(), dy.toDouble()) > slop) dragging = true
                    if (dragging) {
                        val maxX = (resources.displayMetrics.widthPixels - sizePx).coerceAtLeast(0)
                        val maxY = (resources.displayMetrics.heightPixels - sizePx).coerceAtLeast(0)
                        layoutParams.x = (sx + dx.roundToInt()).coerceIn(0, maxX)
                        layoutParams.y = (sy + dy.roundToInt()).coerceIn(0, maxY)
                        runCatching { windowManager.updateViewLayout(container, layoutParams) }
                    }; true
                }
                MotionEvent.ACTION_UP -> {
                    if (dragging) {
                        if (bs.snapEdge) {
                            val maxX = (resources.displayMetrics.widthPixels - sizePx).coerceAtLeast(0)
                            layoutParams.x = if (layoutParams.x + sizePx / 2 < resources.displayMetrics.widthPixels / 2) 0 else maxX
                            runCatching { windowManager.updateViewLayout(container, layoutParams) }
                        }
                        prefs.edit().putInt(KEY_BUBBLE_X, layoutParams.x).putInt(KEY_BUBBLE_Y, layoutParams.y).apply()
                    } else startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP))
                    true
                }
                else -> false
            }
        }
        bubbleView = container
        runCatching { windowManager.addView(container, layoutParams); prefs.edit().putBoolean(KEY_ENABLED, true).apply() }.onFailure { stopSelf() }
    }

    override fun onDestroy() {
        if (::windowManager.isInitialized) bubbleView?.let { runCatching { windowManager.removeView(it) } }
        bubbleView = null; super.onDestroy()
    }

    companion object {
        const val PREFS = "launchpad_overlay_prefs"
        const val KEY_ENABLED = "bubble_enabled"
        const val KEY_BUBBLE_X = "bubble_x"
        const val KEY_BUBBLE_Y = "bubble_y"
        const val ACTION_STOP = "com.launchpad.notepad.STOP_BUBBLE"
        const val ACTION_REFRESH = "com.launchpad.notepad.REFRESH_BUBBLE"
        private const val CHANNEL_ID = "launchpad_overlay_channel"
        private const val NOTIF_ID = 401
    }
}
