package com.klee.sapio.ui.glide

import android.content.Context
import android.graphics.Bitmap
import com.bumptech.glide.load.Options
import com.bumptech.glide.load.model.ModelLoader
import com.bumptech.glide.load.model.ModelLoaderFactory
import com.bumptech.glide.load.model.MultiModelLoaderFactory
import com.bumptech.glide.signature.ObjectKey

class InstalledAppIconModelLoader(
    private val context: Context
) : ModelLoader<InstalledAppIcon, Bitmap> {

    override fun buildLoadData(
        model: InstalledAppIcon,
        width: Int,
        height: Int,
        options: Options
    ): ModelLoader.LoadData<Bitmap> {
        val fetcher = InstalledAppIconFetcher(context.packageManager, model.packageName, width, height)
        return ModelLoader.LoadData(ObjectKey(model), fetcher)
    }

    override fun handles(model: InstalledAppIcon): Boolean {
        return true
    }

    class Factory(private val context: Context) : ModelLoaderFactory<InstalledAppIcon, Bitmap> {

        override fun build(multiFactory: MultiModelLoaderFactory): ModelLoader<InstalledAppIcon, Bitmap> {
            return InstalledAppIconModelLoader(context)
        }

        override fun teardown() = Unit
    }
}
