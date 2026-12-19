package com.klee.sapio.ui.view

import android.animation.ValueAnimator
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.animation.doOnEnd
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.interpolator.view.animation.FastOutSlowInInterpolator

class RatingSectionAnimator(
    private val choices: View,
    private val section: View
) {

    private var resize: ValueAnimator? = null

    fun show(visible: Boolean) {
        if (section.isVisible == visible) {
            return
        }

        resize?.cancel()
        section.animate().cancel()

        val startHeight = choices.height
        val endHeight = choicesHeightWith(visible)
        pinChoicesHeight(startHeight)
        fadeSection(visible)
        resizeChoices(startHeight, endHeight)
    }

    private fun choicesHeightWith(sectionVisible: Boolean): Int {
        val container = choices.parent as ViewGroup
        val available = container.height - container.paddingTop - container.paddingBottom
        if (!sectionVisible) {
            return available
        }

        val width = section.width.coerceAtLeast(choices.width)
        val widthSpec = View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY)
        val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        section.measure(widthSpec, heightSpec)

        return available - section.measuredHeight
    }

    private fun fadeSection(visible: Boolean) {
        if (visible) {
            section.alpha = 0f
            section.isVisible = true
            section.animate()
                .alpha(1f)
                .setStartDelay(RESIZE_DURATION_MS - FADE_DURATION_MS)
                .setDuration(FADE_DURATION_MS)
            return
        }

        section.animate()
            .alpha(0f)
            .setStartDelay(0L)
            .setDuration(FADE_DURATION_MS)
            .withEndAction { section.isVisible = false }
    }

    private fun resizeChoices(startHeight: Int, endHeight: Int) {
        resize = ValueAnimator.ofInt(startHeight, endHeight).apply {
            duration = RESIZE_DURATION_MS
            interpolator = FastOutSlowInInterpolator()
            addUpdateListener { animator -> pinChoicesHeight(animator.animatedValue as Int) }
            doOnEnd { releaseChoicesHeight() }
            start()
        }
    }

    private fun pinChoicesHeight(height: Int) {
        choices.updateLayoutParams<LinearLayout.LayoutParams> {
            this.height = height
            weight = 0f
        }
    }

    private fun releaseChoicesHeight() {
        choices.updateLayoutParams<LinearLayout.LayoutParams> {
            height = 0
            weight = 1f
        }
    }

    private companion object {
        const val RESIZE_DURATION_MS = 300L
        const val FADE_DURATION_MS = 150L
    }
}
