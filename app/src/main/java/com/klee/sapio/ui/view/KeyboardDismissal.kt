package com.klee.sapio.ui.view

import android.content.Context
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsAnimationCompat
import androidx.core.view.WindowInsetsCompat

class KeyboardDismissal(private val view: View) {

    private var pendingAction: (() -> Unit)? = null
    private val pendingActionRunner = Runnable { runPendingAction() }

    fun hideThen(action: () -> Unit) {
        if (!isKeyboardVisible()) {
            action()
            return
        }

        pendingAction = action
        ViewCompat.setWindowInsetsAnimationCallback(view, keyboardHiddenCallback())
        view.postDelayed(pendingActionRunner, FALLBACK_DELAY_MS)
        hideKeyboard()
    }

    private fun isKeyboardVisible(): Boolean {
        val insets = ViewCompat.getRootWindowInsets(view) ?: return false

        return insets.isVisible(WindowInsetsCompat.Type.ime())
    }

    private fun hideKeyboard() {
        val inputMethodManager = view.context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        inputMethodManager.hideSoftInputFromWindow(view.windowToken, 0)
    }

    private fun keyboardHiddenCallback(): WindowInsetsAnimationCompat.Callback {
        return object : WindowInsetsAnimationCompat.Callback(DISPATCH_MODE_CONTINUE_ON_SUBTREE) {
            override fun onProgress(
                insets: WindowInsetsCompat,
                runningAnimations: MutableList<WindowInsetsAnimationCompat>
            ): WindowInsetsCompat {
                return insets
            }

            override fun onEnd(animation: WindowInsetsAnimationCompat) {
                if (animation.typeMask and WindowInsetsCompat.Type.ime() != 0) {
                    view.post(pendingActionRunner)
                }
            }
        }
    }

    private fun runPendingAction() {
        val action = pendingAction ?: return
        pendingAction = null
        view.removeCallbacks(pendingActionRunner)
        ViewCompat.setWindowInsetsAnimationCallback(view, null)
        action()
    }

    private companion object {
        const val FALLBACK_DELAY_MS = 500L
    }
}
