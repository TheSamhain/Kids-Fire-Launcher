package com.leonoro.kidsfirelauncher.ui

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import com.leonoro.kidsfirelauncher.R

/**
 * Aviso prévio visual (RF-11): uma ampulheta grande no canto da tela, por cima do vídeo,
 * sem texto. Usa a janela de sobreposição do serviço de acessibilidade
 * (TYPE_ACCESSIBILITY_OVERLAY), que não exige a permissão de sobreposição. Comportamento no
 * Fire OS 7.7.1.8: NÃO VERIFICADO antes da v1 (conferir no stick).
 *
 * Uma instância por serviço (vive e morre com ele), para não segurar a View depois.
 */
class WarningOverlay(private val service: AccessibilityService) {

    private val handler = Handler(Looper.getMainLooper())
    private var view: View? = null
    private var windowManager: WindowManager? = null

    fun show() {
        hide()
        val manager = service.getSystemService(WindowManager::class.java) ?: return
        val badge = TextView(service).apply {
            text = service.getString(R.string.warning_icon)
            contentDescription = service.getString(R.string.warning_description)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 64f)
            gravity = Gravity.CENTER
            val padding = (24 * resources.displayMetrics.density).toInt()
            setPadding(padding, padding, padding, padding)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0xCCFFC107.toInt())
            }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            // Não pega foco nem toque: o controle continua indo para o app de vídeo.
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            val margin = (32 * service.resources.displayMetrics.density).toInt()
            x = margin
            y = margin
        }
        try {
            manager.addView(badge, params)
            view = badge
            windowManager = manager
            handler.postDelayed(::hide, VISIBLE_MILLIS)
        } catch (e: RuntimeException) {
            // Sem a sobreposição o aviso só não aparece; o bloqueio continua funcionando.
        }
    }

    fun hide() {
        handler.removeCallbacksAndMessages(null)
        val current = view ?: return
        try {
            windowManager?.removeView(current)
        } catch (e: RuntimeException) {
            // Já removida pelo sistema.
        }
        view = null
        windowManager = null
    }

    private companion object {
        const val VISIBLE_MILLIS = 15_000L
    }
}
