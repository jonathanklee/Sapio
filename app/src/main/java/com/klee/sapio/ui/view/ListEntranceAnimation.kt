package com.klee.sapio.ui.view

import android.view.animation.AlphaAnimation
import android.view.animation.AnimationSet
import android.view.animation.LayoutAnimationController
import android.view.animation.PathInterpolator
import android.view.animation.TranslateAnimation
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView

class ListEntranceAnimation {

    private var hasPlayed = false

    fun <T, VH : RecyclerView.ViewHolder> submit(
        adapter: ListAdapter<T, VH>,
        recyclerView: RecyclerView,
        items: List<T>,
        onCommitted: () -> Unit = {}
    ) {
        adapter.submitList(items) {
            playOnce(recyclerView, items)
            onCommitted()
        }
    }

    private fun playOnce(recyclerView: RecyclerView, items: List<*>) {
        if (hasPlayed || items.isEmpty()) {
            return
        }

        hasPlayed = true
        recyclerView.layoutAnimation = LayoutAnimationController(rowEntrance(recyclerView), ROW_DELAY)
        recyclerView.scheduleLayoutAnimation()
    }

    private fun rowEntrance(recyclerView: RecyclerView): AnimationSet {
        val offset = ROW_OFFSET_DP * recyclerView.resources.displayMetrics.density
        return AnimationSet(true).apply {
            addAnimation(TranslateAnimation(0f, 0f, offset, 0f))
            addAnimation(AlphaAnimation(0f, 1f))
            duration = ROW_DURATION_MS
            interpolator = PathInterpolator(EASING_X1, EASING_Y1, EASING_X2, EASING_Y2)
        }
    }

    private companion object {
        const val ROW_OFFSET_DP = 20f
        const val ROW_DURATION_MS = 280L
        const val ROW_DELAY = 0.1f
        const val EASING_X1 = 0.05f
        const val EASING_Y1 = 0.7f
        const val EASING_X2 = 0.1f
        const val EASING_Y2 = 1f
    }
}
