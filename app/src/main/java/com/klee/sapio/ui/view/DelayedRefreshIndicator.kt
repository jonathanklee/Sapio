package com.klee.sapio.ui.view

import android.os.SystemClock
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout

class DelayedRefreshIndicator(private val layout: SwipeRefreshLayout) {

    private var shownAt = 0L
    private var showPending = false
    private val showRunnable = Runnable { reveal() }
    private val hideRunnable = Runnable { conceal() }

    fun render(isLoading: Boolean, isRefreshing: Boolean) {
        if (isRefreshing) {
            showNow()
        } else if (isLoading) {
            showAfterDelay()
        } else {
            hideAfterMinimumTime()
        }
    }

    private fun showNow() {
        cancelPending()
        if (!layout.isRefreshing) {
            reveal()
        }
    }

    private fun showAfterDelay() {
        layout.removeCallbacks(hideRunnable)
        if (layout.isRefreshing || showPending) {
            return
        }

        showPending = true
        layout.postDelayed(showRunnable, SHOW_DELAY_MS)
    }

    private fun hideAfterMinimumTime() {
        cancelPending()
        if (!layout.isRefreshing) {
            return
        }

        val remaining = MIN_SHOW_TIME_MS - (SystemClock.uptimeMillis() - shownAt)
        if (remaining > 0) {
            layout.postDelayed(hideRunnable, remaining)
        } else {
            conceal()
        }
    }

    private fun cancelPending() {
        showPending = false
        layout.removeCallbacks(showRunnable)
        layout.removeCallbacks(hideRunnable)
    }

    private fun reveal() {
        showPending = false
        shownAt = SystemClock.uptimeMillis()
        layout.isRefreshing = true
    }

    private fun conceal() {
        layout.isRefreshing = false
    }

    private companion object {
        const val SHOW_DELAY_MS = 300L
        const val MIN_SHOW_TIME_MS = 400L
    }
}
