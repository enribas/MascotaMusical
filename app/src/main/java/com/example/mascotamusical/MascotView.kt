package com.example.mascotamusical

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.core.graphics.ColorUtils
import kotlin.math.abs
import kotlin.math.sin

/**
 * La mascota, dibujada con código (no usa imágenes).
 * Rebota, parpadea, baila con la música y cambia de cara según su humor.
 * El color y el accesorio se pueden personalizar.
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
    private val accentP = paint(0xFFFF6E9C.toInt())
    private val heartP = paint(0xFFFF4F7B.toInt())
    private val tearP = paint(0xFF4FC3F7.toInt())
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
    private var mood: Mood? = null
    private var accessory = MascotPrefs.Accessory.AURICULARES
    private val rect = RectF()
    private val path = Path()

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

    fun setMood(value: Mood?) {
        if (mood != value) {
            mood = value
            invalidate()
        }
    }

    fun setStyle(color: Int, acc: MascotPrefs.Accessory) {
        bodyP.color = color
        bellyP.color = ColorUtils.blendARGB(color, Color.WHITE, 0.45f)
        accessory = acc
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        animator.start()
    }

    override fun onDetachedFromWindow() {
        animator.cancel()
        super.onDetachedFromWindow()
    }

    private fun drawHeart(canvas: Canvas, cx: Float, cy: Float, s: Float, p: Paint) {
        path.reset()
        path.moveTo(cx, cy + s * 0.55f)
        path.cubicTo(cx - s * 1.2f, cy - s * 0.1f, cx - s * 0.6f, cy - s * 0.95f, cx, cy - s * 0.35f)
        path.cubicTo(cx + s * 0.6f, cy - s * 0.95f, cx + s * 1.2f, cy - s * 0.1f, cx, cy + s * 0.55f)
        path.close()
        canvas.drawPath(path, p)
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val r = w * 0.34f
        val m = mood

        val amp = when {
            m == Mood.TRANQUILO -> 0.012f
            playing -> 0.045f
            else -> 0.02f
        }
        val bob = sin(phase) * h * amp
        val cx = w / 2f
        val cy = h * 0.56f + bob

        canvas.save()
        when {
            m == Mood.ENOJADO -> canvas.rotate(sin(phase * 8f) * 2.5f, cx, h * 0.92f)
            playing && m != Mood.TRANQUILO -> canvas.rotate(sin(phase * 2f) * 4f, cx, h * 0.92f)
        }

        // cuerpo y pancita
        canvas.drawCircle(cx, cy, r, bodyP)
        rect.set(cx - r * 0.55f, cy + r * 0.05f, cx + r * 0.55f, cy + r * 0.95f)
        canvas.drawOval(rect, bellyP)

        // ojos
        val blink = (System.currentTimeMillis() % 3500L) < 160L
        val er = r * 0.2f
        val ey = cy - r * 0.12f
        lineP.strokeWidth = r * 0.07f
        val pulse = 1f + 0.12f * sin(phase * 2f)
        for (side in intArrayOf(-1, 1)) {
            val x = cx + side * r * 0.4f
            when {
                m == Mood.ENAMORADO -> drawHeart(canvas, x, ey, er * 1.15f * pulse, heartP)
                m == Mood.TRANQUILO && !blink -> {
                    rect.set(x - er * 0.8f, ey - er * 0.5f, x + er * 0.8f, ey + er * 0.7f)
                    canvas.drawArc(rect, 200f, 140f, false, lineP)
                }
                blink -> canvas.drawLine(x - er * 0.8f, ey, x + er * 0.8f, ey, lineP)
                else -> {
                    val down = if (m == Mood.TRISTE) er * 0.25f else 0f
                    canvas.drawCircle(x, ey, er, whiteP)
                    canvas.drawCircle(x + r * 0.03f, ey + r * 0.02f + down, er * 0.55f, darkP)
                    canvas.drawCircle(x + r * 0.07f, ey - r * 0.03f + down, er * 0.18f, whiteP)
                }
            }

            // cejas
            val outerX = x + side * er
            val innerX = x - side * er
            val by = ey - er * 1.5f
            when (m) {
                Mood.TRISTE ->
                    canvas.drawLine(outerX, by + er * 0.4f, innerX, by - er * 0.3f, lineP)
                Mood.ENOJADO ->
                    canvas.drawLine(outerX, by - er * 0.4f, innerX, by + er * 0.4f, lineP)
                else -> {}
            }

            // cachetes
            cheekP.alpha = if (m == Mood.ENAMORADO || m == Mood.ENOJADO) 0xAA else 0x66
            canvas.drawCircle(x + side * r * 0.12f, cy + r * 0.3f, r * 0.11f, cheekP)
        }

        // lágrima
        if (m == Mood.TRISTE) {
            val p = phase / (2f * Math.PI.toFloat())
            tearP.alpha = ((1f - p) * 255).toInt().coerceIn(0, 255)
            canvas.drawCircle(cx + r * 0.4f, ey + er * 0.9f + p * r * 0.6f, r * 0.06f, tearP)
        }

        // boca
        when {
            m == Mood.TRISTE -> {
                rect.set(cx - r * 0.18f, cy + r * 0.32f, cx + r * 0.18f, cy + r * 0.6f)
                canvas.drawArc(rect, 200f, 140f, false, lineP)
            }
            m == Mood.ENOJADO ->
                canvas.drawLine(cx - r * 0.16f, cy + r * 0.34f, cx + r * 0.16f, cy + r * 0.34f, lineP)
            playing && m != Mood.TRANQUILO -> {
                val open = 0.6f + 0.4f * abs(sin(phase * 2f))
                rect.set(cx - r * 0.14f, cy + r * 0.18f, cx + r * 0.14f, cy + r * 0.18f + r * 0.22f * open)
                canvas.drawOval(rect, darkP)
            }
            else -> {
                rect.set(cx - r * 0.18f, cy + r * 0.12f, cx + r * 0.18f, cy + r * 0.42f)
                canvas.drawArc(rect, 20f, 140f, false, lineP)
            }
        }

        drawAccessory(canvas, cx, cy, r, ey, er)
        canvas.restore()
    }

    private fun drawAccessory(canvas: Canvas, cx: Float, cy: Float, r: Float, ey: Float, er: Float) {
        when (accessory) {
            MascotPrefs.Accessory.AURICULARES -> {
                bandP.strokeWidth = r * 0.14f
                rect.set(cx - r * 1.02f, cy - r * 1.12f, cx + r * 1.02f, cy + r * 0.9f)
                canvas.drawArc(rect, 180f, 180f, false, bandP)
                for (side in intArrayOf(-1, 1)) {
                    val mid = cx + side * r * 1.02f
                    rect.set(mid - r * 0.15f, cy - r * 0.4f, mid + r * 0.15f, cy + r * 0.2f)
                    canvas.drawRoundRect(rect, r * 0.12f, r * 0.12f, accentP)
                }
            }
            MascotPrefs.Accessory.GORRA -> {
                rect.set(cx - r * 0.95f, cy - r * 1.15f, cx + r * 0.95f, cy + r * 0.35f)
                canvas.drawArc(rect, 180f, 180f, true, accentP)
                rect.set(cx - r * 0.1f, cy - r * 0.5f, cx + r * 1.2f, cy - r * 0.32f)
                canvas.drawRoundRect(rect, r * 0.09f, r * 0.09f, accentP)
                canvas.drawCircle(cx, cy - r * 1.1f, r * 0.07f, whiteP)
            }
            MascotPrefs.Accessory.ANTEOJOS -> {
                lineP.strokeWidth = r * 0.07f
                val gr = er * 1.45f
                val lx = cx - r * 0.4f
                val rx = cx + r * 0.4f
                canvas.drawCircle(lx, ey, gr, lineP)
                canvas.drawCircle(rx, ey, gr, lineP)
                canvas.drawLine(lx + gr, ey, rx - gr, ey, lineP)
            }
            MascotPrefs.Accessory.MONIO -> {
                val bx = cx + r * 0.55f
                val by = cy - r * 0.95f
                for (side in intArrayOf(-1, 1)) {
                    path.reset()
                    path.moveTo(bx, by)
                    path.lineTo(bx + side * r * 0.4f, by - r * 0.22f)
                    path.lineTo(bx + side * r * 0.4f, by + r * 0.22f)
                    path.close()
                    canvas.drawPath(path, accentP)
                }
                canvas.drawCircle(bx, by, r * 0.1f, whiteP)
            }
            MascotPrefs.Accessory.NINGUNO -> {}
        }
    }
}
