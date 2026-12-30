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
 * Apple Face ID-inspired unlock animation matching the attached reference glyph:
 * 1) Crisp white rounded corner brackets framing two capsule eyes, L-nose, and smiling arc.
 * 2) Corner brackets subtly tighten & morph into an emerald-green circle.
 * 3) A crisp checkmark draws inside the circle with a subtle pop-bounce and emerald halo.
 */
class FaceUnlockView(ctx: Context) : View(ctx) {
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val oval = RectF()
    private val path = android.graphics.Path()

    private var p = 0f
    private val anim = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1050L
        interpolator = android.view.animation.DecelerateInterpolator(1.1f)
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
        val m = minOf(w, h)
        if (m <= 0f) return
        val cx = w / 2f
        val cy = h / 2f
        val sw = (m * 0.088f).coerceAtLeast(1.5f)
        val half = (m - sw) * 0.39f

        // Soft emerald halo blooms as Face ID succeeds
        val haloProgress = ((p - 0.44f) / 0.36f).coerceIn(0f, 1f)
        if (haloProgress > 0f) {
            val a = (haloProgress * (1f - (p - 0.78f).coerceAtLeast(0f) * 1.4f)).coerceIn(0f, 1f) * 0.34f
            glowPaint.color = (color and 0x00FFFFFF) or (((a * 255).toInt()) shl 24)
            canvas.drawCircle(cx, cy, m * 0.49f, glowPaint)
        }

        // Subtle pop-bounce once verified (0.64..1.0)
        val bounce = if (p > 0.64f) {
            val u = ((p - 0.64f) / 0.36f).coerceIn(0f, 1f)
            1f + 0.11f * sin(u * PI).toFloat()
        } else 1f

        canvas.save()
        canvas.scale(bounce, bounce, cx, cy)

        // Phase A (0..0.52): White rounded Face ID glyph & 4 corner brackets
        val faceFade = (1f - ((p - 0.40f) / 0.16f).coerceIn(0f, 1f))
        if (faceFade > 0.01f) {
            val alphaInt = (faceFade * 255).toInt().coerceIn(0, 255)
            // Subtle breathing / micro scan shift during verification
            val scanScale = if (p < 0.42f) 1f + 0.04f * sin(p * 3.5 * PI).toFloat() else 1f - 0.08f * ((p - 0.42f) / 0.14f)
            val lookX = if (p < 0.34f) sin(p * 6f * PI).toFloat() * half * 0.06f else 0f

            canvas.save()
            canvas.scale(scanScale, scanScale, cx, cy)
            strokePaint.color = Color.argb(alphaInt, 255, 255, 255)
            strokePaint.strokeWidth = sw

            // 4 Rounded Corner Brackets (matching attached Face ID image)
            val r = half * 0.44f
            val arm = half * 0.24f
            val l = cx - half; val t = cy - half; val ri = cx + half; val b = cy + half

            // Top-left
            path.reset()
            path.moveTo(l, t + r + arm); path.lineTo(l, t + r)
            path.arcTo(RectF(l, t, l + r * 2, t + r * 2), 180f, 90f, false)
            path.lineTo(l + r + arm, t)
            canvas.drawPath(path, strokePaint)
            // Top-right
            path.reset()
            path.moveTo(ri - r - arm, t); path.lineTo(ri - r, t)
            path.arcTo(RectF(ri - r * 2, t, ri, t + r * 2), 270f, 90f, false)
            path.lineTo(ri, t + r + arm)
            canvas.drawPath(path, strokePaint)
            // Bottom-left
            path.reset()
            path.moveTo(l, b - r - arm); path.lineTo(l, b - r)
            path.arcTo(RectF(l, b - r * 2, l + r * 2, b), 180f, -90f, false)
            path.lineTo(l + r + arm, b)
            canvas.drawPath(path, strokePaint)
            // Bottom-right
            path.reset()
            path.moveTo(ri - r - arm, b); path.lineTo(ri - r, b)
            path.arcTo(RectF(ri - r * 2, b - r * 2, ri, b), 90f, -90f, false)
            path.lineTo(ri, b - r - arm)
            canvas.drawPath(path, strokePaint)

            // Eyes (two vertical rounded capsules)
            val eyeOffsetX = half * 0.38f
            val eyeTop = cy - half * 0.28f
            val eyeBot = cy - half * 0.04f
            canvas.drawLine(cx - eyeOffsetX + lookX, eyeTop, cx - eyeOffsetX + lookX, eyeBot, strokePaint)
            canvas.drawLine(cx + eyeOffsetX + lookX, eyeTop, cx + eyeOffsetX + lookX, eyeBot, strokePaint)

            // Nose (vertical stem curving slightly left at bottom, matching reference)
            path.reset()
            path.moveTo(cx + lookX * 1.15f, cy - half * 0.30f)
            path.lineTo(cx + lookX * 1.15f, cy + half * 0.08f)
            path.quadTo(cx + lookX * 1.15f, cy + half * 0.19f, cx - half * 0.10f + lookX * 1.15f, cy + half * 0.18f)
            canvas.drawPath(path, strokePaint)

            // Smiling arc mouth
            oval.set(cx - half * 0.42f + lookX, cy - half * 0.04f, cx + half * 0.42f + lookX, cy + half * 0.44f)
            canvas.drawArc(oval, 34f, 112f, false, strokePaint)

            canvas.restore()
        }

        // Phase B (0.42..0.72): Emerald ring smoothly draws closed
        val ringP = ((p - 0.42f) / 0.28f).coerceIn(0f, 1f)
        if (ringP > 0f) {
            strokePaint.color = color
            strokePaint.strokeWidth = sw
            oval.set(cx - half, cy - half, cx + half, cy + half)
            canvas.drawArc(oval, -90f, ringP * 360f, false, strokePaint)
        }

        // Phase C (0.62..0.94): Crisp checkmark draws stroke-by-stroke inside the emerald ring
        val checkP = ((p - 0.62f) / 0.30f).coerceIn(0f, 1f)
        if (checkP > 0f) {
            val p1x = cx - half * 0.38f; val p1y = cy + half * 0.02f
            val p2x = cx - half * 0.09f; val p2y = cy + half * 0.32f
            val p3x = cx + half * 0.42f; val p3y = cy - half * 0.26f
            path.reset()
            path.moveTo(p1x, p1y)
            if (checkP <= 0.42f) {
                val t = checkP / 0.42f
                path.lineTo(p1x + (p2x - p1x) * t, p1y + (p2y - p1y) * t)
            } else {
                path.lineTo(p2x, p2y)
                val t = ((checkP - 0.42f) / 0.58f).coerceIn(0f, 1f)
                path.lineTo(p2x + (p3x - p2x) * t, p2y + (p3y - p2y) * t)
            }
            strokePaint.color = color
            strokePaint.strokeWidth = sw * 1.08f
            canvas.drawPath(path, strokePaint)
        }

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

/**
 * Sleek camera-only circling green energy ring for charging (zero wide pill!).
 * Draws a subtle base track around the camera hole, a battery-% progress arc, and a luminous
 * energy comet orbiting smoothly around the lens.
 */
class EnergyRingView(ctx: Context) : View(ctx) {
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
    }
    private val cometPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
    }
    private val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val oval = RectF()

    private var angle = 0f
    private val spin = ValueAnimator.ofFloat(0f, 360f).apply {
        duration = 1900L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener { angle = it.animatedValue as Float; invalidate() }
    }

    var color: Int = 0xFF34C759.toInt()
        set(v) { field = v; invalidate() }
    var progress: Float = 0.5f
        set(v) { field = v.coerceIn(0f, 1f); invalidate() }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (ValueAnimator.areAnimatorsEnabled()) spin.start() else invalidate()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        spin.cancel()
    }

    override fun onDraw(canvas: Canvas) {
        val m = minOf(width, height).toFloat()
        if (m <= 0f) return
        val sw = ctxDp(2.6f).coerceAtLeast(2.2f)
        val cx = width / 2f
        val cy = height / 2f
        val r = (m - sw) / 2f - ctxDp(0.6f)
        if (r <= 1f) return
        oval.set(cx - r, cy - r, cx + r, cy + r)

        // Subtle base track hugging the camera cutout
        trackPaint.strokeWidth = sw
        trackPaint.color = (color and 0x00FFFFFF) or (0x3A shl 24)
        canvas.drawOval(oval, trackPaint)

        // Battery level arc
        progressPaint.strokeWidth = sw
        progressPaint.color = (color and 0x00FFFFFF) or (0x88 shl 24)
        canvas.drawArc(oval, -90f, 360f * progress, false, progressPaint)

        // Circling energy tail segments (bright comet orbiting around the camera hole)
        val baseRgb = color and 0x00FFFFFF
        val tailSegments = 10
        val tailSpan = 105f
        cometPaint.strokeWidth = sw * 1.12f
        for (i in 0 until tailSegments) {
            val frac = (i + 1).toFloat() / tailSegments
            val a = (frac * frac * 0.92f * 255).toInt().coerceIn(0, 255)
            cometPaint.color = (a shl 24) or baseRgb
            val segStart = angle - tailSpan + (i * tailSpan / tailSegments)
            canvas.drawArc(oval, segStart, tailSpan / tailSegments + 2f, false, cometPaint)
        }

        // Bright glowing energy bead at the leading edge
        val rad = Math.toRadians(angle.toDouble())
        val hx = cx + (r * cos(rad)).toFloat()
        val hy = cy + (r * sin(rad)).toFloat()
        headPaint.color = (0x55 shl 24) or baseRgb
        canvas.drawCircle(hx, hy, sw * 1.35f, headPaint)
        headPaint.color = Color.argb(255, 225, 255, 232)
        canvas.drawCircle(hx, hy, sw * 0.58f, headPaint)
    }

    private fun ctxDp(v: Float) = v * resources.displayMetrics.density
}

/**
 * One-shot ColorIsland-inspired light ray sweeping once around the front camera lens
 * whenever an app opens the camera.
 */
class LensGlowView(ctx: Context) : View(ctx) {
    private val tailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
    }
    private val tipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val oval = RectF()
    private var t = 1f
    private val sweep = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1050L
        interpolator = android.view.animation.AccelerateDecelerateInterpolator()
        addUpdateListener { t = it.animatedValue as Float; invalidate() }
    }
    var color: Int = 0xFF34C759.toInt()

    fun trigger(accentColor: Int = 0xFF34C759.toInt()) {
        color = accentColor
        sweep.cancel()
        if (ValueAnimator.areAnimatorsEnabled()) {
            t = 0f
            visibility = VISIBLE
            sweep.start()
        } else {
            t = 1f
            visibility = GONE
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        sweep.cancel()
    }

    override fun onDraw(canvas: Canvas) {
        if (t >= 0.999f) { visibility = GONE; return }
        val m = minOf(width, height).toFloat()
        if (m <= 0f) return
        val sw = (2.8f * resources.displayMetrics.density).coerceAtLeast(2.5f)
        val cx = width / 2f
        val cy = height / 2f
        val r = (m - sw * 2f) / 2f
        if (r <= 1f) return
        oval.set(cx - r, cy - r, cx + r, cy + r)

        val fade = when {
            t < 0.12f -> t / 0.12f
            t > 0.78f -> (1f - t) / 0.22f
            else -> 1f
        }.coerceIn(0f, 1f)

        val headAngle = -90f + t * 390f
        val tailLen = 110f
        val segments = 14
        tailPaint.strokeWidth = sw
        val rgb = color and 0x00FFFFFF
        for (i in 0 until segments) {
            val frac = (i + 1).toFloat() / segments
            val a = (frac * frac * fade * 240).toInt().coerceIn(0, 255)
            tailPaint.color = (a shl 24) or rgb
            canvas.drawArc(oval, headAngle - tailLen + i * (tailLen / segments), tailLen / segments + 2f, false, tailPaint)
        }
        val rad = Math.toRadians(headAngle.toDouble())
        val hx = cx + (r * cos(rad)).toFloat()
        val hy = cy + (r * sin(rad)).toFloat()
        tipPaint.color = ((fade * 140).toInt().coerceIn(0, 255) shl 24) or rgb
        canvas.drawCircle(hx, hy, sw * 1.45f, tipPaint)
        tipPaint.color = Color.argb((fade * 255).toInt().coerceIn(0, 255), 255, 255, 255)
        canvas.drawCircle(hx, hy, sw * 0.65f, tipPaint)
    }
}

/** Compact rounded horizontal volume bar for the volume-change pill. */
class VolumeBarView(ctx: Context) : View(ctx) {
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x55FFFFFF }
    private val fg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0A84FF.toInt() }
    private val r = RectF()
    var color: Int = 0xFF0A84FF.toInt()
        set(v) { field = v; fg.color = v; invalidate() }
    var level: Float = 0f
        set(v) { field = v.coerceIn(0f, 1f); invalidate() }

    override fun onDraw(canvas: Canvas) {
        val h = height.toFloat()
        val w = width.toFloat()
        if (h <= 0f || w <= 0f) return
        r.set(0f, 0f, w, h)
        canvas.drawRoundRect(r, h / 2f, h / 2f, bg)
        if (level > 0f) {
            r.set(0f, 0f, (w * level).coerceAtLeast(h), h)
            canvas.drawRoundRect(r, h / 2f, h / 2f, fg)
        }
    }
}
