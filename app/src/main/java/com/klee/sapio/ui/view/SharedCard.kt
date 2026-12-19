package com.klee.sapio.ui.view

import android.view.View
import androidx.core.view.doOnPreDraw
import androidx.fragment.app.Fragment

object SharedCard {

    const val EVALUATIONS_SCREEN = "sapio_evaluations_screen"

    private const val PREFIX = "sapio_card"
    private const val SEPARATOR = ":"

    fun transitionName(packageName: String, microg: Int? = null, secure: Int? = null): String {
        return listOfNotNull(PREFIX, packageName, microg, secure).joinToString(SEPARATOR)
    }
}

fun Fragment.postponeTransitionUntilDrawn(view: View) {
    postponeEnterTransition()
    view.doOnPreDraw { startPostponedEnterTransition() }
}
