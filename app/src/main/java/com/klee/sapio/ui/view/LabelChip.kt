package com.klee.sapio.ui.view

import android.content.res.ColorStateList
import android.widget.TextView
import com.klee.sapio.ui.model.Label

fun TextView.showLabel(label: Label) {
    text = label.text
    backgroundTintList = ColorStateList.valueOf(label.color)
    setTextColor(label.textColor)
}
