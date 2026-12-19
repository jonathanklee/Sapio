package com.klee.sapio.ui.view

import com.google.android.material.button.MaterialButton
import com.google.android.material.progressindicator.CircularProgressIndicatorSpec
import com.google.android.material.progressindicator.IndeterminateDrawable

class ButtonProgress(private val button: MaterialButton) {

    private val spinner = IndeterminateDrawable.createCircularDrawable(button.context, spinnerSpec())

    fun show() {
        button.iconGravity = MaterialButton.ICON_GRAVITY_TEXT_START
        button.icon = spinner
        button.isClickable = false
    }

    fun hide() {
        button.icon = null
        button.isClickable = true
    }

    private fun spinnerSpec(): CircularProgressIndicatorSpec {
        return CircularProgressIndicatorSpec(
            button.context,
            null,
            0,
            com.google.android.material.R.style.Widget_Material3_CircularProgressIndicator_ExtraSmall
        ).apply {
            indicatorColors = intArrayOf(button.currentTextColor)
        }
    }
}
