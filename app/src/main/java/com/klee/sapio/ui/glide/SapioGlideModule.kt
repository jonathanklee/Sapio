package com.klee.sapio.ui.glide

import android.content.Context
import android.graphics.Bitmap
import com.bumptech.glide.Glide
import com.bumptech.glide.Registry
import com.bumptech.glide.annotation.GlideModule
import com.bumptech.glide.module.AppGlideModule

@GlideModule
class SapioGlideModule : AppGlideModule() {

    override fun registerComponents(context: Context, glide: Glide, registry: Registry) {
        registry.prepend(
            InstalledAppIcon::class.java,
            Bitmap::class.java,
            InstalledAppIconModelLoader.Factory(context.applicationContext)
        )
    }
}
