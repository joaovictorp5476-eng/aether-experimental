package com.zhousl.aether.overlay

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.zhousl.aether.MainActivity
import com.zhousl.aether.R

/**
 * FloatingBubbleService
 *
 * Exibe uma bolinha flutuante sobre outras apps (requer SYSTEM_ALERT_WINDOW).
 * Referencia: capsula flutuante do Mika / janela flutuante do agent vScreen.
 */
class FloatingBubbleService : Service() {

    private var windowManager: WindowManager? = null
    private var bubbleView: View? = null
    private var bubbleParams: WindowManager.LayoutParams? = null

    private var initialX = 0
    private var initialY = 0
    private var initialTouchX = 0f
    private var initialTouchY = 0f

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        createBubbleView()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        removeBubbleView()
    }

    private fun createBubbleView() {
        val context = this
        val inflater = LayoutInflater.from(context)
        bubbleView = inflater.inflate(R.layout.floating_bubble, null) ?: LinearLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(80, 80)
            setBackgroundColor(ContextCompat.getColor(context, android.R.color.holo_blue_dark))
        }

        val label = bubbleView?.findViewById<TextView>(R.id.bubble_label)
        label?.text = "Aether"

        bubbleParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        )
        bubbleParams?.gravity = Gravity.TOP or Gravity.START
        bubbleParams?.x = 20
        bubbleParams?.y = 200

        // Toque: abrir o Aether / trazer agente para frente
        bubbleView?.setOnClickListener { v ->
            val launch = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            context.startActivity(launch)
            v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
        }

        // Arrastar a bolinha
        bubbleView?.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = bubbleParams?.x ?: 0
                    initialY = bubbleParams?.y ?: 0
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    bubbleParams?.x = (initialX + event.rawX - initialTouchX).toInt()
                    bubbleParams?.y = (initialY + event.rawY - initialTouchY).toInt()
                    windowManager?.updateViewLayout(bubbleView, bubbleParams)
                    true
                }
                MotionEvent.ACTION_UP -> false
                else -> false
            }
        }

        windowManager?.addView(bubbleView, bubbleParams)
    }

    private fun removeBubbleView() {
        bubbleView?.let { view ->
            windowManager?.removeViewImmediate(view)
            bubbleView = null
        }
    }

    /** Verifica se a permissao de sobreposicao (SYSTEM_ALERT_WINDOW) esta concedida. */
    fun canDrawOverlays(context: Context): Boolean {
        return android.provider.Settings.canDrawOverlays(context)
    }

    /** Abre a tela do sistema para conceder SYSTEM_ALERT_WINDOW. */
    fun openOverlaySettings(context: Context) {
        val intent = Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
            .setData(android.net.Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}

/** Verifica se a permissao de sobreposicao (SYSTEM_ALERT_WINDOW) esta concedida. */
fun canDrawOverlays(context: Context): Boolean {
    return android.provider.Settings.canDrawOverlays(context)
}

/** Abre a tela do sistema para conceder SYSTEM_ALERT_WINDOW. */
fun openOverlaySettings(context: Context) {
    FloatingBubbleService().openOverlaySettings(context)
}
