package com.example.mascotamusical

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.abs
import kotlin.math.sin

/**
 * La mascota: un bichito violeta con auriculares, dibujado con código
 * (no usa imágenes). Rebota suavemente, parpadea y baila cuando suena música.
 */
class MascotView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private fun paint(c: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c }

    private val bodyP = paint(0xFF7C4DFF.toInt())
    private val bellyP = paint(0xFFB39DFF.toInt())
    private val whiteP = paint(0xFFFFFFFF.toInt())
    private val darkP = paint(0xFF1B1B2F.toInt())
    private val cupP = paint(0xFFFF6E9C.toInt())
    private val cheekP = paint(0x66FF6E9C)
    private val bandP = paint(0xFFFF6E9C.toInt()).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val lineP = paint(0xFF1B1B2F.toInt()).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private var phase = 0f
    private var playing = false
    private val rect = RectF()

    private val animator = ValueAnimator.ofFloat(0f, (2 * Math.PI).toFloat()).apply {
        duration = 1600
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            phase = it.animatedValue as Float
            invalidate()
        }
    }

    fun setPlaying(value: Boolean) {
        if (playing != value) {
            playing = value
            invalidate()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        animator.start()
    }

    override fun onDetachedFromWindow() {
        animator.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val r = w * 0.34f
        val bob = sin(phase) * h * (if (playing) 0.045f else 0.02f)
        val cx = w / 2f
        val cy = h * 0.56f + bob

        canvas.save()
        if (playing) canvas.rotate(sin(phase * 2f) * 4f, cx, h * 0.92f)

        // cuerpo y pancita
        canvas.drawCircle(cx, cy, r, bodyP)
        rect.set(cx - r * 0.55f, cy + r * 0.05f, cx + r * 0.55f, cy + r * 0.95f)
        canvas.drawOval(rect, bellyP)

        // ojos
        val blink = (System.currentTimeMillis() % 3500L) < 160L
        val er = r * 0.2f
        val ey = cy - r * 0.12f
        lineP.strokeWidth = r * 0.07f
        for (side in intArrayOf(-1, 1)) {
            val x = cx + side * r * 0.4f
            if (blink) {
                canvas.drawLine(x - er * 0.8f, ey, x + er * 0.8f, ey, lineP)
            } else {
                canvas.drawCircle(x, ey, er, whiteP)
                canvas.drawCircle(x + r * 0.03f, ey + r * 0.02f, er * 0.55f, darkP)
                canvas.drawCircle(x + r * 0.07f, ey - r * 0.03f, er * 0.18f, whiteP)
            }
            canvas.drawCircle(x + side * r * 0.12f, cy + r * 0.3f, r * 0.11f, cheekP)
        }

        // boca: abierta cuando suena música, sonrisa cuando no
        if (playing) {
            val open = 0.6f + 0.4f * abs(sin(phase * 2f))
            rect.set(cx - r * 0.14f, cy + r * 0.18f, cx + r * 0.14f, cy + r * 0.18f + r * 0.22f * open)
            canvas.drawOval(rect, darkP)
        } else {
            rect.set(cx - r * 0.18f, cy + r * 0.12f, cx + r * 0.18f, cy + r * 0.42f)
            canvas.drawArc(rect, 20f, 140f, false, lineP)
        }

        // auriculares
        bandP.strokeWidth = r * 0.14f
        rect.set(cx - r * 1.02f, cy - r * 1.12f, cx + r * 1.02f, cy + r * 0.9f)
        canvas.drawArc(rect, 180f, 180f, false, bandP)
        for (side in intArrayOf(-1, 1)) {
            val mid = cx + side * r * 1.02f
            rect.set(mid - r * 0.15f, cy - r * 0.4f, mid + r * 0.15f, cy + r * 0.2f)
            canvas.drawRoundRect(rect, r * 0.12f, r * 0.12f, cupP)
        }

        canvas.restore()
    }
}
