package com.example.chargepulse

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.PathInterpolator

class PulseOverlayView(
    context: Context,
    private val onAnimationComplete: () -> Unit
) : View(context) {

    // Phase 1: 0f -> 1f (bottom-to-top fill with hard punchy curve)
    private var fillProgress = 0f

    // Phase 2: 0f -> 1f (fast smooth expand + fade out)
    private var exitProgress = 0f

    private val rectBounds = RectF()
    private val clipPath = Path()

    // Outer bloom glow paint
    private val bloomPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.WHITE
    }

    // Crisp white border paint
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.WHITE
    }

    // Liquid glass fill paint (translucent frosted white gradient + specular sheen)
    private val glassFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    // Liquid caustic highlight wave inside the filled area
    private val specularPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
    }

    fun startPulseAnimation() {
        // Hard, punchy impulse from bottom to top (260ms)
        val fillAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 260L
            interpolator = PathInterpolator(0.16f, 1.0f, 0.3f, 1.0f)
            addUpdateListener { anim ->
                fillProgress = anim.animatedValue as Float
                invalidate()
            }
        }

        // Fast, smooth scale-up + fade-out (220ms)
        val exitAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 220L
            interpolator = DecelerateInterpolator(1.6f)
            addUpdateListener { anim ->
                exitProgress = anim.animatedValue as Float
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    onAnimationComplete()
                }
            })
        }

        fillAnimator.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                exitAnimator.start()
            }
        })

        fillAnimator.start()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width == 0 || height == 0) return

        val density = resources.displayMetrics.density
        val baseMargin = 14f * density
        val cornerRadius = 38f * density

        // Expand slightly during exit phase (1.0 -> 1.045)
        val scale = 1f + (0.045f * exitProgress)
        val alphaFactor = (1f - exitProgress).coerceIn(0f, 1f)

        canvas.save()
        canvas.scale(scale, scale, width / 2f, height / 2f)

        rectBounds.set(
            baseMargin,
            baseMargin,
            width - baseMargin,
            height - baseMargin
        )

        val totalHeight = rectBounds.height()
        val currentTop = rectBounds.bottom - (totalHeight * fillProgress)

        clipPath.reset()
        clipPath.addRoundRect(rectBounds, cornerRadius, cornerRadius, Path.Direction.CW)

        // 1. Draw filled Liquid Glass region from bottom up to currentTop
        canvas.save()
        canvas.clipPath(clipPath)
        canvas.clipRect(rectBounds.left, currentTop, rectBounds.right, rectBounds.bottom)

        // Translucent frosted liquid glass gradient
        glassFillPaint.shader = LinearGradient(
            0f, currentTop,
            width.toFloat(), rectBounds.bottom,
            intArrayOf(
                Color.argb((145 * alphaFactor).toInt(), 255, 255, 255),
                Color.argb((75 * alphaFactor).toInt(), 230, 244, 255),
                Color.argb((125 * alphaFactor).toInt(), 255, 255, 255)
            ),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(rectBounds.left, currentTop, rectBounds.right, rectBounds.bottom, glassFillPaint)

        // Specular liquid edge highlight near the rising meniscus line
        val meniscusHeight = 42f * density
        specularPaint.shader = LinearGradient(
            0f, currentTop,
            0f, currentTop + meniscusHeight,
            Color.argb((210 * alphaFactor).toInt(), 255, 255, 255),
            Color.argb(0, 255, 255, 255),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(
            rectBounds.left,
            currentTop,
            rectBounds.right,
            (currentTop + meniscusHeight).coerceAtMost(rectBounds.bottom),
            specularPaint
        )
        canvas.restore()

        // 2. Draw Bloom + Crisp White Stroke along the rising progress (bottom-to-top)
        canvas.save()
        canvas.clipRect(0f, currentTop - 24f * density, width.toFloat(), height.toFloat())

        // Outer soft bloom
        bloomPaint.strokeWidth = 10f * density
        bloomPaint.alpha = (220 * alphaFactor).toInt()
        bloomPaint.maskFilter = BlurMaskFilter(18f * density, BlurMaskFilter.Blur.NORMAL)
        canvas.drawRoundRect(rectBounds, cornerRadius, cornerRadius, bloomPaint)

        // Inner intense bloom
        bloomPaint.strokeWidth = 5f * density
        bloomPaint.alpha = (255 * alphaFactor).toInt()
        bloomPaint.maskFilter = BlurMaskFilter(7f * density, BlurMaskFilter.Blur.NORMAL)
        canvas.drawRoundRect(rectBounds, cornerRadius, cornerRadius, bloomPaint)

        // Sharp white core rectangle
        borderPaint.strokeWidth = 3f * density
        borderPaint.alpha = (255 * alphaFactor).toInt()
        canvas.drawRoundRect(rectBounds, cornerRadius, cornerRadius, borderPaint)

        canvas.restore()
        canvas.restore()
    }
}
