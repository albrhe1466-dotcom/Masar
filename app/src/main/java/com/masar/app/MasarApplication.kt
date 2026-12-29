package com.masar.app

import android.app.Application
import coil.Coil
import coil.ImageLoader
import coil.decode.SvgDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.masar.app.di.MasarContainer

class MasarApplication : Application() {

    lateinit var container: MasarContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = MasarContainer(this)

        val imageLoader = ImageLoader.Builder(this)
            .okHttpClient(container.apiOkHttpClient)
            .components {
                add(SvgDecoder.Factory())
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("masar_logo_cache"))
                    .maxSizeBytes(150L * 1024L * 1024L)
                    .build()
            }
            .crossfade(180)
            .respectCacheHeaders(false)
            .build()

        Coil.setImageLoader(imageLoader)
    }
}
