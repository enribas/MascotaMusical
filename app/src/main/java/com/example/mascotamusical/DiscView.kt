package com.example.mascotamusical

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.LinearInterpolator
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min

/**
 * Un disco de vinilo con la portada en el centro que gira mientras suena la música.
 * - Tocarlo: pausa / play.
 * - Girarlo con el dedo hacia adelante (sentido del reloj): canción siguiente.
 * - Girarlo hacia atrás: canción anterior.
 */
class DiscView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var onTap: (() -> Unit)? = null
    var onNext: (() -> Unit)? = null
    var onPrevious: (() -> Unit)? = null

    private var angle = 0f
    private var manual = 0f
    private var shader: BitmapShader? = null

    var cover: Bitmap? = null
        set(value) {
            field = value
            shader = null
            invalidate()
        }

    private val vinylP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0E0E16.toInt() }
    private val grooveP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x33FFFFFF
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
    }
    private val coverP = Paint(Paint.ANTI_ALIAS_FLAG)
    private val emptyP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF7C4DFF.toInt() }
    private val holeP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1A1A2E.toInt() }
    private val shineP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x55FFFFFF
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val spinner = ValueAnimator.ofFloat(0f, 360f).apply {
        duration = 5000
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            angle = it.animatedValue as Float
            invalidate()
        }
    }

    fun setSpinning(spin: Boolean) {
        if (spin) {
            if (!spinner.isStarted) spinner.start()
            else if (spinner.isPaused) spinner.resume()
        } else if (spinner.isRunning) {
            spinner.pause()
        }
    }

    override fun onDetachedFromWindow() {
        spinner.cancel()
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        shader = null
    }

    // ---------- Gestos ----------

    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var lastAngle = 0f
    private var accumulated = 0f
    private var moved = false
    private var fired = false

    private fun angleOf(x: Float, y: Float): Float =
        Math.toDegrees(atan2((y - height / 2f).toDouble(), (x - width / 2f).toDouble())).toFloat()

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                downX = e.x
                downY = e.y
                lastAngle = angleOf(e.x, e.y)
                accumulated = 0f
                moved = false
                fired = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val a = angleOf(e.x, e.y)
                var d = a - lastAngle
                if (d > 180f) d -= 360f
                if (d < -180f) d += 360f
                lastAngle = a
                if (hypot(e.x - downX, e.y - downY) > slop) moved = true
                if (moved) {
                    manual += d
                    accumulated += d
                    invalidate()
                    if (!fired && accumulated >= 60f) {
                        fired = true
                        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onNext?.invoke()
                    } else if (!fired && accumulated <= -60f) {
                        fired = true
                        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onPrevious?.invoke()
                    }
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (!moved) {
                    performClick()
                    onTap?.invoke()
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> return true
        }
        return super.onTouchEvent(e)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    // ---------- Dibujo ----------

    private fun buildShader(bmp: Bitmap, cx: Float, cy: Float, coverR: Float): BitmapShader {
        val sh = BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        val scale = (coverR * 2f) / min(bmp.width, bmp.height).toFloat()
        val m = Matrix()
        m.setScale(scale, scale)
        m.postTranslate(cx - bmp.width * scale / 2f, cy - bmp.height * scale / 2f)
        sh.setLocalMatrix(m)
        return sh
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = min(width, height) / 2f - 2f
        val coverR = r * 0.62f

        canvas.save()
        canvas.rotate(angle + manual, cx, cy)

        canvas.drawCircle(cx, cy, r, vinylP)

        // surcos del vinilo
        val step = (r - coverR) * 0.16f
        var g = coverR + (r - coverR) * 0.18f
        while (g < r - 2f) {
            canvas.drawCircle(cx, cy, g, grooveP)
            g += step
        }

        // portada en el centro
        val bmp = cover
        if (bmp != null) {
            val sh = shader ?: buildShader(bmp, cx, cy, coverR).also { shader = it }
            coverP.shader = sh
            canvas.drawCircle(cx, cy, coverR, coverP)
        } else {
            canvas.drawCircle(cx, cy, coverR, emptyP)
        }

        // agujero central
        canvas.drawCircle(cx, cy, r * 0.07f, holeP)
        canvas.restore()

        // brillo (no gira)
        shineP.strokeWidth = r * 0.05f
        val s = r * 0.86f
        canvas.drawArc(cx - s, cy - s, cx + s, cy + s, 205f, 40f, false, shineP)
    }
}
