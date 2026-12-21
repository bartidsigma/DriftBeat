package pl.barti.driftbeat

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.Shader
import android.view.View
import android.view.animation.DecelerateInterpolator

/**
 * Dwa równoległe ślady opon po poślizgu. Przy każdym pokazaniu ekranu "wyjeżdżają" od lewej
 * do prawej (PathMeasure.getSegment rysuje coraz dłuższy kawałek ścieżki), a początek śladu
 * jest przezroczysty dzięki gradientowi, jak wyblakła guma na asfalcie.
 * Animacja działa tylko, gdy widok jest na ekranie, więc nie kosztuje baterii w tle.
 */
class SkidView(ctx: Context) : View(ctx) {
    private val d = resources.displayMetrics.density

    private val paintA = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 5f * d
    }
    private val paintB = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 3f * d
    }

    private val pathA = Path()
    private val pathB = Path()
    private val segA = Path()
    private val segB = Path()
    private var measureA: PathMeasure? = null
    private var measureB: PathMeasure? = null
    private var progress = 0f
    private var anim: ValueAnimator? = null

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        build(pathA, w, h, 0f)
        build(pathB, w, h, 9f * d)
        measureA = PathMeasure(pathA, false)
        measureB = PathMeasure(pathB, false)
        paintA.shader = LinearGradient(0f, 0f, w.toFloat(), 0f, 0x00FFFFFF, 0xFFFFFFFF.toInt(), Shader.TileMode.CLAMP)
        paintB.shader = LinearGradient(0f, 0f, w.toFloat(), 0f, 0x00FFFFFF, 0x99FFFFFF.toInt(), Shader.TileMode.CLAMP)
    }

    /** Łuk w kształcie litery S: wjazd w zakręt, poślizg, wyjście. */
    private fun build(p: Path, w: Int, h: Int, off: Float) {
        val wf = w.toFloat()
        val hf = h.toFloat()
        p.reset()
        p.moveTo(wf * 0.02f, hf * 0.78f + off)
        p.cubicTo(wf * 0.40f, hf * 0.82f + off, wf * 0.78f, hf * 0.62f + off, wf * 0.64f, hf * 0.30f + off)
        p.cubicTo(wf * 0.56f, hf * 0.10f + off, wf * 0.86f, hf * 0.02f + off, wf * 0.98f, hf * 0.16f + off)
    }

    override fun onDraw(canvas: Canvas) {
        draw(canvas, measureA, segA, paintA)
        draw(canvas, measureB, segB, paintB)
    }

    private fun draw(canvas: Canvas, m: PathMeasure?, seg: Path, paint: Paint) {
        if (m == null) return
        seg.reset()
        m.getSegment(0f, m.length * progress, seg, true)
        seg.rLineTo(0f, 0f) // obejście błędu Androida: bez tego krótki segment bywa niewidoczny
        canvas.drawPath(seg, paint)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        anim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1100
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                progress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        anim?.cancel()
        anim = null
        super.onDetachedFromWindow()
    }
}
