package com.ajit.dynamicisland.ui

import android.animation.TimeInterpolator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewOutlineProvider
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

fun Context.dp(v: Float): Int = (v * resources.displayMetrics.density + 0.5f).toInt()
fun Context.dp(v: Int): Int = dp(v.toFloat())

fun rounded(color: Int, radius: Float) = GradientDrawable().apply {
    setColor(color); cornerRadius = radius
}

fun circle(color: Int) = GradientDrawable().apply {
    shape = GradientDrawable.OVAL; setColor(color)
}

/** Clip a view to a rounded rect (or circle when radius < 0). */
fun View.clipRound(radius: Float) {
    outlineProvider = object : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) {
            if (radius < 0) outline.setOval(0, 0, view.width, view.height)
            else outline.setRoundRect(0, 0, view.width, view.height, radius)
        }
    }
    clipToOutline = true
}

/** Damped spring curve – gives the island its "liquid" overshoot. */
class SpringInterpolator(private val damping: Float = 6.5f, private val frequency: Float = 9f) : TimeInterpolator {
    override fun getInterpolation(t: Float): Float =
        (1 - exp(-damping * t) * cos(frequency * t)).toFloat()
}

fun letterAvatar(name: CharSequence?, color: Int, size: Int): Bitmap {
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
    c.drawCircle(size / 2f, size / 2f, size / 2f, p)
    val letter = name?.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "•"
    p.color = Color.WHITE
    p.textSize = size * 0.45f
    p.typeface = Typeface.DEFAULT_BOLD
    p.textAlign = Paint.Align.CENTER
    val y = size / 2f - (p.descent() + p.ascent()) / 2
    c.drawText(letter, size / 2f, y, p)
    return bmp
}

class ProgressRing(ctx: Context) : View(ctx) {
    private val stroke = ctx.dp(3f).toFloat()
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = stroke }
    private val fg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = stroke; strokeCap = Paint.Cap.ROUND
    }
    private val oval = RectF()
    private var rotation0 = 0f
    private val spin = ValueAnimator.ofFloat(0f, 360f).apply {
        duration = 1000; repeatCount = ValueAnimator.INFINITE; interpolator = LinearInterpolator()
        addUpdateListener { rotation0 = it.animatedValue as Float; invalidate() }
    }

    var color: Int = Color.WHITE
        set(v) { field = v; fg.color = v; bg.color = v; bg.alpha = 70; invalidate() }
    var progress: Float = 0f
        set(v) { field = v; invalidate() }
    var indeterminate: Boolean = false
        set(v) { field = v; if (v && isAttachedToWindow) spin.start() else spin.cancel(); invalidate() }

    init { color = Color.WHITE }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); if (indeterminate) spin.start() }
    override fun onDetachedFromWindow() { super.onDetachedFromWindow(); spin.cancel() }

    override fun onDraw(canvas: Canvas) {
        val s = stroke / 2
        oval.set(s, s, width - s, height - s)
        canvas.drawArc(oval, 0f, 360f, false, bg)
        if (indeterminate) canvas.drawArc(oval, rotation0 - 90f, 100f, false, fg)
        else canvas.drawArc(oval, -90f, 360f * progress.coerceIn(0f, 1f), false, fg)
    }
}

class LineProgress(ctx: Context) : View(ctx) {
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fg = Paint(Paint.ANTI_ALIAS_FLAG)
    private val r = RectF()
    var color: Int = Color.WHITE
        set(v) { field = v; fg.color = v; bg.color = Color.WHITE; bg.alpha = 40; invalidate() }
    var progress: Float = 0f
        set(v) { field = v; invalidate() }

    init { color = Color.WHITE }

    override fun onDraw(canvas: Canvas) {
        val h = height.toFloat()
        r.set(0f, 0f, width.toFloat(), h)
        canvas.drawRoundRect(r, h / 2, h / 2, bg)
        r.set(0f, 0f, width * progress.coerceIn(0f, 1f), h)
        canvas.drawRoundRect(r, h / 2, h / 2, fg)
    }
}

/** Animated "now playing" bars. */
class EqualizerView(ctx: Context) : View(ctx) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private var t = 0f
    private val anim = ValueAnimator.ofFloat(0f, (2 * PI).toFloat()).apply {
        duration = 1100; repeatCount = ValueAnimator.INFINITE; interpolator = LinearInterpolator()
        addUpdateListener { t = it.animatedValue as Float; invalidate() }
    }
    var color: Int = Color.WHITE
        set(v) { field = v; paint.color = v; invalidate() }
    var playing: Boolean = false
        set(v) { field = v; if (v && isAttachedToWindow) anim.start() else anim.cancel(); invalidate() }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); if (playing) anim.start() }
    override fun onDetachedFromWindow() { super.onDetachedFromWindow(); anim.cancel() }

    override fun onDraw(canvas: Canvas) {
        val bars = 4
        val bw = width / (bars * 2f - 1)
        for (i in 0 until bars) {
            val f = if (playing) 0.25f + 0.75f * abs(sin(t * (1 + i * 0.35f) + i * 1.3f)) else 0.2f
            val h = height * f
            val x = i * bw * 2
            rect.set(x, (height - h) / 2, x + bw, (height + h) / 2)
            canvas.drawRoundRect(rect, bw / 2, bw / 2, paint)
        }
    }
}

/**
 * Face-unlock-inspired animated padlock + emerald scan ring (HyperOS + iOS Dynamic Island).
 * Plays a crisp scan arc sweep, lifts and pivots open the shackle, then bounces the completed ring.
 */
class FaceUnlockView(ctx: Context) : View(ctx) {
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
    }
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val lockPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val shacklePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val oval = RectF()
    private val rect = RectF()
    private val path = android.graphics.Path()

    private var p = 0f
    private val anim = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 920L
        interpolator = android.view.animation.DecelerateInterpolator(1.3f)
        addUpdateListener { p = it.animatedValue as Float; invalidate() }
    }

    var color: Int = 0xFF34C759.toInt()
        set(v) { field = v; invalidate() }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        restart()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        anim.cancel()
    }

    fun restart() {
        anim.cancel()
        if (ValueAnimator.areAnimatorsEnabled()) {
            p = 0f
            anim.start()
        } else {
            p = 1f
            invalidate()
        }
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val minDim = minOf(w, h)
        if (minDim <= 0f) return

        val cx = w / 2f
        val cy = h / 2f
        val stroke = (minDim * 0.085f).coerceAtLeast(1.5f)
        val radius = (minDim - stroke) * 0.44f

        // Subtle emerald halo pulsing softly at unlock moment
        val glowAlpha = when {
            p < 0.35f -> (p / 0.35f) * 0.24f
            p < 0.72f -> 0.24f + ((p - 0.35f) / 0.37f) * 0.20f
            else -> 0.44f * (1f - ((p - 0.72f) / 0.28f) * 0.55f)
        }
        glowPaint.color = (color and 0x00FFFFFF) or (((glowAlpha * 255).toInt().coerceIn(0, 255)) shl 24)
        canvas.drawCircle(cx, cy, minDim * 0.5f, glowPaint)

        // Scale bounce when the lock pops open (0.62..1.0)
        val scale = if (p in 0.58f..1.0f) {
            val u = (p - 0.58f) / 0.42f
            1f + 0.11f * sin(u * PI).toFloat()
        } else 1f

        canvas.save()
        canvas.scale(scale, scale, cx, cy)

        // Faint ring track + sweeping emerald scan arc closing into a full circle
        trackPaint.color = (color and 0x00FFFFFF) or (0x44 shl 24)
        trackPaint.strokeWidth = stroke
        oval.set(cx - radius, cy - radius, cx + radius, cy + radius)
        canvas.drawOval(oval, trackPaint)

        ringPaint.color = color
        ringPaint.strokeWidth = stroke
        val scanSweep = (p / 0.62f).coerceIn(0f, 1f)
        val startAngle = -90f + (1f - scanSweep) * 200f
        canvas.drawArc(oval, startAngle, scanSweep * 360f, false, ringPaint)

        // Padlock body
        val bodyW = radius * 0.86f
        val bodyH = radius * 0.68f
        val bodyTop = cy + radius * 0.02f
        val bodyLeft = cx - bodyW / 2f
        rect.set(bodyLeft, bodyTop, bodyLeft + bodyW, bodyTop + bodyH)
        lockPaint.color = color
        canvas.drawRoundRect(rect, bodyH * 0.22f, bodyH * 0.22f, lockPaint)

        // Tiny dark keyhole cutout
        lockPaint.color = Color.BLACK
        canvas.drawCircle(cx, bodyTop + bodyH * 0.44f, bodyH * 0.12f, lockPaint)

        // Shackle: closed initially, lifts up and swings open (0.30..0.72) with overshoot
        val openRaw = ((p - 0.28f) / 0.42f).coerceIn(0f, 1f)
        val openEase = 1f - (1f - openRaw) * (1f - openRaw)
        val shackleW = bodyW * 0.56f
        val shackleR = shackleW / 2f
        val shackleStroke = (minDim * 0.08f).coerceAtLeast(1.4f)
        val lift = shackleR * 0.52f * openEase
        val pivotX = cx + shackleR
        val pivotY = bodyTop

        shacklePaint.color = color
        shacklePaint.strokeWidth = shackleStroke

        canvas.save()
        canvas.translate(0f, -lift)
        canvas.rotate(openEase * 24f, pivotX, pivotY)
        path.reset()
        val archTop = bodyTop - shackleR * 1.15f
        path.moveTo(cx - shackleR, bodyTop + bodyH * 0.08f - lift * 0.35f)
        path.lineTo(cx - shackleR, archTop + shackleR)
        path.arcTo(
            RectF(cx - shackleR, archTop, cx + shackleR, archTop + shackleR * 2f),
            180f, 180f, false
        )
        path.lineTo(cx + shackleR, bodyTop + bodyH * 0.22f)
        canvas.drawPath(path, shacklePaint)
        canvas.restore()

        canvas.restore()
    }
}

/**
 * Realme / ColorOS-inspired router antenna icon with softly pulsing broadcast waves.
 */
class RouterAntennaView(ctx: Context) : View(ctx) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
    }
    private val arcRect = RectF()
    private var phase = 0f
    private val anim = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1600L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener { phase = it.animatedValue as Float; invalidate() }
    }
    var color: Int = 0xFF34C759.toInt()
        set(v) { field = v; invalidate() }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (ValueAnimator.areAnimatorsEnabled()) anim.start() else { phase = 0.35f; invalidate() }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        anim.cancel()
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val m = minOf(w, h)
        if (m <= 0f) return
        val cx = w / 2f
        val emitterY = h * 0.42f
        val stroke = (m * 0.095f).coerceAtLeast(1.4f)

        // Subtle glowing emitter dot
        paint.style = Paint.Style.FILL
        paint.color = color
        canvas.drawCircle(cx, emitterY, m * 0.115f, paint)

        // Antenna mast + small router base
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = stroke
        canvas.drawLine(cx, emitterY + m * 0.08f, cx, h * 0.84f, paint)
        canvas.drawLine(cx - m * 0.2f, h * 0.84f, cx + m * 0.2f, h * 0.84f, paint)

        // Two pulsing broadcast wave pairs (inner and outer arcs on left & right)
        val wave1Alpha = 0.45f + 0.55f * (0.5f + 0.5f * sin(phase * 2 * PI)).toFloat()
        val wave2Alpha = 0.28f + 0.72f * (0.5f + 0.5f * sin((phase - 0.3f) * 2 * PI)).toFloat()

        val r1 = m * 0.26f
        arcRect.set(cx - r1, emitterY - r1, cx + r1, emitterY + r1)
        paint.color = (color and 0x00FFFFFF) or (((wave1Alpha * 255).toInt().coerceIn(0, 255)) shl 24)
        canvas.drawArc(arcRect, -42f, 84f, false, paint)
        canvas.drawArc(arcRect, 138f, 84f, false, paint)

        val r2 = m * 0.42f
        arcRect.set(cx - r2, emitterY - r2, cx + r2, emitterY + r2)
        paint.color = (color and 0x00FFFFFF) or (((wave2Alpha * 255).toInt().coerceIn(0, 255)) shl 24)
        canvas.drawArc(arcRect, -46f, 92f, false, paint)
        canvas.drawArc(arcRect, 134f, 92f, false, paint)
    }
}

/**
 * Compact charging flash (lightning bolt) indicator with a soft rhythmic green glow pulse.
 */
class ChargingBoltView(ctx: Context) : View(ctx) {
    private val boltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val path = android.graphics.Path()
    private var pulse = 0f
    private val anim = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1400L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener { pulse = it.animatedValue as Float; invalidate() }
    }
    var color: Int = 0xFF34C759.toInt()
        set(v) { field = v; invalidate() }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (ValueAnimator.areAnimatorsEnabled()) anim.start() else { pulse = 0.5f; invalidate() }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        anim.cancel()
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val m = minOf(w, h)
        if (m <= 0f) return
        val wave = 0.5f + 0.5f * sin(pulse * 2 * PI).toFloat()

        // Soft glowing aura behind the bolt
        val auraAlpha = 0.14f + 0.24f * wave
        glowPaint.color = (color and 0x00FFFFFF) or (((auraAlpha * 255).toInt().coerceIn(0, 255)) shl 24)
        canvas.drawCircle(w / 2f, h / 2f, m * (0.44f + 0.06f * wave), glowPaint)

        // Crisp lightning bolt matching ic_bolt viewport (24x24)
        val scale = (m * 0.78f) / 24f
        val ox = (w - 24f * scale) / 2f
        val oy = (h - 24f * scale) / 2f
        path.reset()
        path.moveTo(ox + 13.5f * scale, oy + 2f * scale)
        path.lineTo(ox + 5.5f * scale, oy + 13.5f * scale)
        path.lineTo(ox + 11.5f * scale, oy + 13.5f * scale)
        path.lineTo(ox + 10.5f * scale, oy + 22f * scale)
        path.lineTo(ox + 18.5f * scale, oy + 10.5f * scale)
        path.lineTo(ox + 12.5f * scale, oy + 10.5f * scale)
        path.close()

        boltPaint.color = color
        canvas.drawPath(path, boltPaint)
    }
}
