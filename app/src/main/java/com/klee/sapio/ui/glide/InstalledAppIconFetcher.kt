package com.klee.sapio.ui.glide

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.core.graphics.drawable.toBitmap
import com.bumptech.glide.Priority
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.data.DataFetcher

class InstalledAppIconFetcher(
    private val packageManager: PackageManager,
    private val packageName: String,
    private val width: Int,
    private val height: Int
) : DataFetcher<Bitmap> {

    override fun loadData(priority: Priority, callback: DataFetcher.DataCallback<in Bitmap>) {
        try {
            val appInfo = packageManager.getApplicationInfo(packageName, 0)
            callback.onDataReady(renderIcon(unbadgedIcon(appInfo)))
        } catch (exception: PackageManager.NameNotFoundException) {
            callback.onLoadFailed(exception)
        }
    }

    private fun unbadgedIcon(appInfo: ApplicationInfo): Drawable {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
            return appInfo.loadUnbadgedIcon(packageManager)
        }

        return appInfo.loadIcon(packageManager)
    }

    private fun renderIcon(icon: Drawable): Bitmap {
        if (width <= 0 || height <= 0) {
            return icon.toBitmap()
        }

        return icon.toBitmap(width, height)
    }

    override fun cleanup() = Unit

    override fun cancel() = Unit

    override fun getDataClass(): Class<Bitmap> {
        return Bitmap::class.java
    }

    override fun getDataSource(): DataSource {
        return DataSource.LOCAL
    }
}
