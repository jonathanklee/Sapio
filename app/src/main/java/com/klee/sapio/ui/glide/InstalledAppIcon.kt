package com.klee.sapio.ui.glide

import android.graphics.drawable.Drawable
import com.bumptech.glide.RequestBuilder
import com.bumptech.glide.RequestManager
import com.bumptech.glide.load.engine.DiskCacheStrategy

data class InstalledAppIcon(val packageName: String)

fun RequestManager.loadInstalledAppIcon(packageName: String): RequestBuilder<Drawable> {
    return load(InstalledAppIcon(packageName))
        .diskCacheStrategy(DiskCacheStrategy.NONE)
}
