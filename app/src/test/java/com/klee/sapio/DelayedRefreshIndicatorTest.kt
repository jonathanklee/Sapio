package com.klee.sapio

import android.app.Activity
import android.content.Context
import android.os.Build
import android.os.Looper
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.klee.sapio.ui.view.DelayedRefreshIndicator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.Config.NONE
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(manifest = NONE, sdk = [Build.VERSION_CODES.M])
class DelayedRefreshIndicatorTest {

    private lateinit var layout: StillRefreshLayout
    private lateinit var indicator: DelayedRefreshIndicator

    @Before
    fun setUp() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        layout = StillRefreshLayout(activity)
        activity.setContentView(layout)
        indicator = DelayedRefreshIndicator(layout)
    }

    @Test
    fun `a quick load never shows the indicator`() {
        indicator.render(isLoading = true, isRefreshing = false)
        advanceBy(200)
        indicator.render(isLoading = false, isRefreshing = false)
        advanceBy(1000)

        assertFalse(layout.isRefreshing)
    }

    @Test
    fun `a slow load shows the indicator after the delay`() {
        indicator.render(isLoading = true, isRefreshing = false)
        advanceBy(200)
        assertFalse(layout.isRefreshing)

        advanceBy(150)
        assertTrue(layout.isRefreshing)
    }

    @Test
    fun `a shown indicator stays for the minimum time`() {
        indicator.render(isLoading = true, isRefreshing = false)
        advanceBy(350)
        indicator.render(isLoading = false, isRefreshing = false)
        advanceBy(300)
        assertTrue(layout.isRefreshing)

        advanceBy(150)
        assertFalse(layout.isRefreshing)
    }

    @Test
    fun `repeated loading states do not postpone the indicator`() {
        indicator.render(isLoading = true, isRefreshing = false)
        advanceBy(200)
        indicator.render(isLoading = true, isRefreshing = false)
        advanceBy(150)

        assertTrue(layout.isRefreshing)
    }

    @Test
    fun `a user refresh shows the indicator immediately`() {
        indicator.render(isLoading = false, isRefreshing = true)

        assertTrue(layout.isRefreshing)
    }

    private fun advanceBy(millis: Long) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(millis))
    }

    private class StillRefreshLayout(context: Context) : SwipeRefreshLayout(context) {

        private var refreshing = false

        override fun setRefreshing(refreshing: Boolean) {
            this.refreshing = refreshing
        }

        override fun isRefreshing(): Boolean {
            return refreshing
        }
    }
}
