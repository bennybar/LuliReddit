package com.bennybar.luli_for_reddit

import android.app.Application
import android.os.Build
import coil3.EventListener
import coil3.ImageLoader
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import coil3.SingletonImageLoader
import coil3.decode.Decoder
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.gif.AnimatedImageDecoder
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import coil3.video.VideoFrameDecoder
import com.bennybar.luli_for_reddit.core.Analytics
import com.bennybar.luli_for_reddit.core.AppLock
import com.bennybar.luli_for_reddit.core.net.Http
import com.bennybar.luli_for_reddit.core.storage.FlutterMigration

class IlayApp : Application(), SingletonImageLoader.Factory {
    override fun onCreate() {
        super.onCreate()
        appInstance = AppContainer(this)
        // First launch after updating from the Flutter build: import its prefs
        // before anything reads settings.
        FlutterMigration.runIfNeeded(this, app.prefs)
        app.settings.reload()
        app.start()
        app.session.reload()
        AppLock.start()

        Analytics.init(this)
        // Background inbox notifications (opt-in).
        app.inbox.onAppStart()
    }

    /** One image pipeline: shared OkHttp pool, big memory + disk caches, GIF + video frames. */
    override fun newImageLoader(context: android.content.Context): ImageLoader =
        ImageLoader.Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory(callFactory = { Http.client }))
                // On Android 13, Coil slows down GIFs with too short a frame time, and holds the whole
                // file in the app's memory for that: big ones play from the disk, as they are.
                add(Decoder.Factory { result, options, loader ->
                    val small = (result.source.fileOrNull()?.toFile()?.length() ?: 0) < 4 shl 20
                    AnimatedImageDecoder.Factory(enforceMinimumFrameDelay = Build.VERSION.SDK_INT < 34 && small).create(result, options, loader)
                })
                add(VideoFrameDecoder.Factory())
            }
            .memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.25).build() }
            .diskCache {
                // Settings → Image cache size (read once: the loader is built once).
                DiskCache.Builder().directory(context.cacheDir.resolve("image_cache"))
                    .maxSizeBytes(app.settings.value.imageCacheMb.toLong() shl 20).build()
            }
            .crossfade(true)
            // Anonymous error stats: only which kind of host an image failed on.
            .eventListener(object : EventListener() {
                override fun onError(request: ImageRequest, result: ErrorResult) {
                    val url = request.data as? String ?: return
                    if (result.throwable is java.util.concurrent.CancellationException) return
                    Analytics.mediaError(url.toHttpUrlOrNull()?.host, "image")
                }
            })
            .build()
}
