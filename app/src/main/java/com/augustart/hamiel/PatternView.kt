package com.augustart.hamiel

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import java.util.Random
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Fond d'écran intégré : motifs géométriques, naturels ou religieux, fixes ou animés. */
class PatternView(context: Context) : View(context) {
    private var theme = 0
    private var animated = true
    private var border = true
    private var running = false
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rnd = Random(42)
    private val n = 40
    private val px = FloatArray(n) { rnd.nextFloat() }
    private val py = FloatArray(n) { rnd.nextFloat() }
    private val ps = FloatArray(n) { 0.5f + rnd.nextFloat() }
    private var t = 0f
    private val d = context.resources.displayMetrics.density

    private val frameLoop = object : Runnable {
        override fun run() {
            if (!running) return
            t += 0.02f
            invalidate()
            postOnAnimation(this)
        }
    }

    fun setStyle(th: Int, anim: Boolean, bord: Boolean) {
        theme = th
        animated = anim
        border = bord
        stop()
        if (anim) resume() else invalidate()
    }

    fun resume() {
        if (animated && !running) {
            running = true
            postOnAnimation(frameLoop)
        }
    }

    fun stop() {
        running = false
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        resume()
    }

    override fun onDetachedFromWindow() {
        stop()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val p = Style.palette(theme)
        canvas.drawColor(p[0])
        when (theme) {
            0 -> geometric(canvas, p[1])
            1 -> nature(canvas, p[1])
            else -> religious(canvas, p[1])
        }
        if (border) drawBorder(canvas, p[1])
    }

    private fun geometric(c: Canvas, col: Int) {
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f * d
        paint.color = col
        paint.alpha = 70
        val step = 140f * d
        val off = (t * 20f * d) % step
        var y = -step
        while (y < height + step) {
            var x = -step
            while (x < width + step) {
                drawDiamond(c, x + off, y + off, step * 0.42f)
                x += step
            }
            y += step
        }
    }

    private fun nature(c: Canvas, col: Int) {
        paint.style = Paint.Style.FILL
        paint.color = col
        for (i in 0 until n) {
            val y = ((py[i] + t * 0.05f * ps[i]) % 1f) * height
            val x = px[i] * width + sin(t * ps[i] + i) * 30f * d
            paint.alpha = (60 + 60 * ps[i]).toInt().coerceIn(0, 255)
            c.save()
            c.rotate(t * 40f * ps[i] + i * 20f, x, y)
            c.drawOval(RectF(x - 10f * d, y - 5f * d, x + 10f * d, y + 5f * d), paint)
            c.restore()
        }
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 4f * d
        for (k in 0 until 3) {
            val base = height * (0.8f + k * 0.06f)
            val path = Path()
            path.moveTo(0f, base)
            var x = 0f
            while (x <= width) {
                path.lineTo(x, base + sin((x / width) * 4f * PI.toFloat() + t + k) * 18f * d)
                x += 8f
            }
            paint.alpha = 50 - k * 10
            c.drawPath(path, paint)
        }
    }

    private fun religious(c: Canvas, col: Int) {
        val cx = width / 2f
        val cy = height * 0.38f
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f * d
        paint.color = col
        paint.alpha = 45
        val rays = 36
        for (i in 0 until rays) {
            val a = (i * 2.0 * PI / rays + t * 0.02).toFloat()
            c.drawLine(cx, cy, cx + cos(a) * width * 1.5f, cy + sin(a) * width * 1.5f, paint)
        }
        paint.style = Paint.Style.FILL
        paint.alpha = 90
        drawCross(c, cx, cy, 40f * d)
        val step = 110f * d
        var y = step / 2
        while (y < height) {
            var x = step / 2
            while (x < width) {
                drawCross(c, x, y, 10f * d)
                x += step
            }
            y += step
        }
    }

    private fun drawBorder(c: Canvas, col: Int) {
        paint.style = Paint.Style.FILL
        paint.color = col
        paint.alpha = 200
        val s = 5f * d
        val top = s + 4f * d
        val bottom = height - s - 4f * d
        val step = 22f * d
        var x = s
        while (x < width) {
            when (theme) {
                0 -> {
                    drawDiamond(c, x, top, s)
                    drawDiamond(c, x, bottom, s)
                }
                1 -> {
                    c.drawCircle(x, top, s / 1.5f, paint)
                    c.drawCircle(x, bottom, s / 1.5f, paint)
                }
                else -> {
                    drawCross(c, x, top, s)
                    drawCross(c, x, bottom, s)
                }
            }
            x += step
        }
    }

    private fun drawDiamond(c: Canvas, cx: Float, cy: Float, r: Float) {
        val path = Path()
        path.moveTo(cx, cy - r)
        path.lineTo(cx + r, cy)
        path.lineTo(cx, cy + r)
        path.lineTo(cx - r, cy)
        path.close()
        c.drawPath(path, paint)
    }

    private fun drawCross(c: Canvas, cx: Float, cy: Float, r: Float) {
        val w = r / 3f
        c.drawRect(cx - w, cy - r, cx + w, cy + r, paint)
        c.drawRect(cx - r, cy - w, cx + r, cy + w, paint)
    }
}
