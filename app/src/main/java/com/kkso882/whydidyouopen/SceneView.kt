package com.kkso882.whydidyouopen

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** Animated background: aurora, stars, floating dust, glowing orb, shockwaves and confetti. */
class SceneView(context: Context) : View(context) {

    private val d = resources.displayMetrics.density
    private fun dp(v: Float) = v * d
    private val rnd = Random(11)
    private val tau = (PI * 2).toFloat()

    private class Star(val x: Float, val y: Float, val r: Float, val phase: Float, val speed: Float)
    private class Floater(var y: Float, val x: Float, val speed: Float, val size: Float, val phase: Float)
    private class Blob(
        val ax: Float, val ay: Float, val fx: Float, val fy: Float,
        val px: Float, val py: Float, val radius: Float, val paint: Paint
    )
    private class Spark(
        var x: Float, var y: Float, var vx: Float, var vy: Float,
        var life: Float, val decay: Float, val color: Int, val size: Float,
        val confetti: Boolean, var rot: Float, val vr: Float, val gravity: Float
    )

    private val palette = intArrayOf(
        Color.parseColor("#F0ABFC"), Color.parseColor("#A78BFA"), Color.parseColor("#67E8F9"),
        Color.parseColor("#FDE68A"), Color.parseColor("#FFFFFF"), Color.parseColor("#F472B6")
    )

    private val stars = List(90) {
        Star(rnd.nextFloat(), rnd.nextFloat(), 0.6f + rnd.nextFloat() * 1.6f,
            rnd.nextFloat() * tau, 0.8f + rnd.nextFloat() * 2.2f)
    }
    private val floaters = List(34) {
        Floater(rnd.nextFloat(), rnd.nextFloat(), 0.015f + rnd.nextFloat() * 0.04f,
            1f + rnd.nextFloat() * 2.6f, rnd.nextFloat() * tau)
    }

    private fun blob(color: String, ax: Float, ay: Float, fx: Float, fy: Float, px: Float, py: Float, r: Float): Blob {
        val c = Color.parseColor(color)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                0f, 0f, 1f,
                intArrayOf(Color.argb(150, Color.red(c), Color.green(c), Color.blue(c)),
                    Color.argb(0, Color.red(c), Color.green(c), Color.blue(c))),
                null, Shader.TileMode.CLAMP
            )
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
        }
        return Blob(ax, ay, fx, fy, px, py, r, p)
    }

    private val blobs = listOf(
        blob("#7C3AED", 0.30f, 0.18f, 0.23f, 0.17f, 0.0f, 1.0f, 0.80f),
        blob("#EC4899", 0.34f, 0.22f, 0.19f, 0.26f, 2.0f, 0.4f, 0.62f),
        blob("#22D3EE", 0.28f, 0.28f, 0.27f, 0.21f, 4.1f, 2.2f, 0.58f),
        blob("#6366F1", 0.22f, 0.20f, 0.16f, 0.24f, 5.3f, 3.0f, 0.70f)
    )

    private val bgPaint = Paint()
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dustPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sparkPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            0f, 0f, 1f,
            intArrayOf(Color.parseColor("#AAC084FC"), Color.parseColor("#44A855F7"), Color.parseColor("#00A855F7")),
            floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP
        )
    }
    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            -0.3f, -0.35f, 1.5f,
            intArrayOf(Color.parseColor("#FFF5E1FF"), Color.parseColor("#FFC4A1FF"),
                Color.parseColor("#FF8B3FEF"), Color.parseColor("#FF3B0F8C")),
            floatArrayOf(0f, 0.3f, 0.65f, 1f), Shader.TileMode.CLAMP
        )
    }
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(1.5f)
        color = Color.parseColor("#66FFFFFF")
    }
    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(3.5f)
        strokeCap = Paint.Cap.ROUND
        shader = SweepGradient(
            0f, 0f,
            intArrayOf(Color.parseColor("#00F0ABFC"), Color.parseColor("#FFF0ABFC"),
                Color.parseColor("#00F0ABFC"), Color.parseColor("#0067E8F9")),
            floatArrayOf(0f, 0.28f, 0.5f, 1f)
        )
    }
    private val dotRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(3f)
        strokeCap = Paint.Cap.ROUND
        color = Color.parseColor("#77FFFFFF")
        pathEffect = DashPathEffect(floatArrayOf(0.1f, dp(11f)), 0f)
    }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(1.6f)
    }
    private val qPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val sparks = ArrayList<Spark>()
    private val shocks = ArrayList<Float>()
    private var time = 0f
    private var last = 0L
    private var pulseV = 0f

    var orbX = 0f
        private set
    var orbY = 0f
        private set

    fun pulse(strength: Float) {
        pulseV = max(pulseV, strength)
        shocks.add(0f)
    }

    fun burstFromOrb(count: Int) = burst(orbX, orbY, count)

    fun burst(x: Float, y: Float, count: Int) {
        repeat(count) {
            val ang = rnd.nextFloat() * tau
            val sp = dp(90f) + rnd.nextFloat() * dp(380f)
            val confetti = it % 2 == 0
            sparks.add(
                Spark(
                    x, y, cos(ang) * sp, sin(ang) * sp - dp(80f),
                    1f, 0.35f + rnd.nextFloat() * 0.5f,
                    palette[rnd.nextInt(palette.size)],
                    dp(2f) + rnd.nextFloat() * dp(3.5f), confetti,
                    rnd.nextFloat() * 360f, (rnd.nextFloat() - 0.5f) * 720f, dp(420f)
                )
            )
        }
        if (sparks.size > 600) repeat(sparks.size - 600) { sparks.removeAt(0) }
    }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        bgPaint.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            intArrayOf(Color.parseColor("#0B0620"), Color.parseColor("#1A0B3B"), Color.parseColor("#090E2E")),
            floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
        )
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        last = 0L
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_DOWN || e.actionMasked == MotionEvent.ACTION_MOVE) {
            if (e.actionMasked == MotionEvent.ACTION_DOWN) pulse(0.35f)
            burst(e.x, e.y, if (e.actionMasked == MotionEvent.ACTION_DOWN) 12 else 2)
            return true
        }
        return super.onTouchEvent(e)
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val now = System.nanoTime()
        var dt = if (last == 0L) 0.016f else (now - last) / 1e9f
        last = now
        if (dt > 0.05f) dt = 0.05f
        time += dt
        pulseV = max(0f, pulseV - dt * 1.7f)

        canvas.drawRect(0f, 0f, w, h, bgPaint)

        // aurora
        val m = min(w, h)
        for (b in blobs) {
            val cx = w * (0.5f + b.ax * sin(time * b.fx + b.px))
            val cy = h * (0.5f + b.ay * cos(time * b.fy + b.py))
            canvas.save()
            canvas.translate(cx, cy)
            val r = m * b.radius * (1f + 0.08f * sin(time * 0.7f + b.px))
            canvas.scale(r, r)
            canvas.drawCircle(0f, 0f, 1f, b.paint)
            canvas.restore()
        }

        // stars
        for (s in stars) {
            val a = 0.25f + 0.75f * (0.5f + 0.5f * sin(time * s.speed + s.phase))
            starPaint.color = Color.argb((a * 255).toInt(), 255, 255, 255)
            canvas.drawCircle(s.x * w, s.y * h, dp(s.r * 0.6f), starPaint)
        }

        // dust rising
        for (f in floaters) {
            f.y -= f.speed * dt
            if (f.y < -0.05f) f.y = 1.05f
            val x = (f.x + sin(time * 0.6f + f.phase) * 0.02f) * w
            val a = (0.15f + 0.35f * (0.5f + 0.5f * sin(time * 1.3f + f.phase)))
            dustPaint.color = Color.argb((a * 255).toInt(), 240, 171, 252)
            canvas.drawCircle(x, f.y * h, dp(f.size), dustPaint)
        }

        // orb
        val baseR = m * 0.17f
        val cx = w / 2f
        val cy = h * 0.25f + sin(time * 1.2f) * dp(7f)
        orbX = cx
        orbY = cy
        val r = baseR * (1f + 0.04f * sin(time * 1.6f) + 0.14f * pulseV)

        canvas.save()
        canvas.translate(cx, cy)
        canvas.scale(r * 2.5f, r * 2.5f)
        canvas.drawCircle(0f, 0f, 1f, glowPaint)
        canvas.restore()

        // breathing rings
        for (i in 0 until 3) {
            val p = ((time * 0.3f) + i / 3f) % 1f
            ringPaint.color = Color.argb(((1f - p) * 110).toInt(), 216, 180, 254)
            canvas.drawCircle(cx, cy, r * (1.1f + p * 1.3f), ringPaint)
        }
        // shockwaves
        val it = shocks.listIterator()
        while (it.hasNext()) {
            val p = it.next() + dt * 1.3f
            if (p >= 1f) {
                it.remove()
            } else {
                it.set(p)
                ringPaint.color = Color.argb(((1f - p) * 200).toInt(), 255, 255, 255)
                ringPaint.strokeWidth = dp(3f) * (1f - p) + dp(0.5f)
                canvas.drawCircle(cx, cy, r * (1f + p * 2.2f), ringPaint)
            }
        }
        ringPaint.strokeWidth = dp(1.6f)

        // body
        canvas.save()
        canvas.translate(cx, cy)
        canvas.save()
        canvas.scale(r, r)
        canvas.drawCircle(0f, 0f, 1f, bodyPaint)
        canvas.restore()
        canvas.drawCircle(0f, 0f, r, rimPaint)

        canvas.save()
        canvas.rotate(time * 70f)
        canvas.drawCircle(0f, 0f, r * 1.18f, arcPaint)
        canvas.restore()

        canvas.save()
        canvas.rotate(-time * 22f)
        canvas.drawCircle(0f, 0f, r * 1.42f, dotRingPaint)
        canvas.restore()

        // question mark
        qPaint.textSize = r * 1.15f * (1f + 0.12f * pulseV)
        qPaint.alpha = (215 + 40 * sin(time * 2f)).toInt().coerceIn(0, 255)
        canvas.save()
        canvas.rotate(sin(time * 1.4f) * 9f + pulseV * 18f)
        val fm = qPaint.fontMetrics
        canvas.drawText("?", 0f, -(fm.ascent + fm.descent) / 2f, qPaint)
        canvas.restore()
        canvas.restore()

        // sparks / confetti
        val si = sparks.iterator()
        while (si.hasNext()) {
            val s = si.next()
            s.x += s.vx * dt
            s.y += s.vy * dt
            s.vy += s.gravity * dt
            s.vx *= 0.992f
            s.rot += s.vr * dt
            s.life -= s.decay * dt
            if (s.life <= 0f) {
                si.remove()
                continue
            }
            sparkPaint.color = s.color
            sparkPaint.alpha = (min(1f, s.life * 1.6f) * 255).toInt()
            if (s.confetti) {
                canvas.save()
                canvas.translate(s.x, s.y)
                canvas.rotate(s.rot)
                canvas.drawRect(-s.size, -s.size * 0.5f, s.size, s.size * 0.5f, sparkPaint)
                canvas.restore()
            } else {
                canvas.drawCircle(s.x, s.y, s.size, sparkPaint)
            }
        }

        postInvalidateOnAnimation()
    }
}
