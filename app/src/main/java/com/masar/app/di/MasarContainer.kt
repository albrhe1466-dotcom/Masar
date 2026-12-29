package com.masar.app.di

import android.content.Context
import com.masar.app.data.local.MasarDatabase
import com.masar.app.data.local.UserPreferencesRepository
import com.masar.app.data.remote.GithubReleaseService
import com.masar.app.data.remote.IptvService
import com.masar.app.data.remote.ItunesPodcastService
import com.masar.app.data.remote.RadioBrowserService
import com.masar.app.data.remote.StreamHealthChecker
import com.masar.app.data.repository.LiveTvRepository
import com.masar.app.data.repository.PodcastDownloader
import com.masar.app.data.repository.PodcastRepository
import com.masar.app.data.repository.RadioRepository
import com.masar.app.data.repository.UpdateChecker
import com.masar.app.player.AudioPlaybackController
import com.masar.app.radio.FmRadioHardwareController
import okhttp3.Cache
import okhttp3.ConnectionSpec
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.converter.scalars.ScalarsConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit

class MasarContainer(context: Context) {

    private val appContext = context.applicationContext

    private val sharedSpecs = listOf(
        ConnectionSpec.MODERN_TLS,
        ConnectionSpec.COMPATIBLE_TLS,
        ConnectionSpec.CLEARTEXT
    )

    private fun createDispatcher() = Dispatcher().apply {
        maxRequests = 48
        maxRequestsPerHost = 8
    }

    val apiOkHttpClient: OkHttpClient = OkHttpClient.Builder()
        .dispatcher(createDispatcher())
        .connectionSpecs(sharedSpecs)
        .cache(Cache(File(appContext.cacheDir, "http_cache"), 20L * 1024L * 1024L))
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", "Masar/1.0.4 Android")
                .build()
            chain.proceed(request)
        }
        .build()

    val streamOkHttpClient: OkHttpClient = OkHttpClient.Builder()
        .dispatcher(createDispatcher())
        .connectionSpecs(sharedSpecs)
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    private val scalarsRetrofit = Retrofit.Builder()
        .baseUrl("https://iptv-org.github.io/")
        .client(apiOkHttpClient)
        .addConverterFactory(ScalarsConverterFactory.create())
        .build()

    private val radioRetrofit = Retrofit.Builder()
        .baseUrl("https://de1.api.radio-browser.info/")
        .client(apiOkHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private val itunesRetrofit = Retrofit.Builder()
        .baseUrl("https://itunes.apple.com/")
        .client(apiOkHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private val githubRetrofit = Retrofit.Builder()
        .baseUrl("https://api.github.com/")
        .client(apiOkHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val database: MasarDatabase = MasarDatabase.create(appContext)
    val dao = database.masarDao()
    val preferences = UserPreferencesRepository(appContext)

    private val iptvService = scalarsRetrofit.create(IptvService::class.java)
    private val radioService = radioRetrofit.create(RadioBrowserService::class.java)
    private val itunesService = itunesRetrofit.create(ItunesPodcastService::class.java)
    private val githubService = githubRetrofit.create(GithubReleaseService::class.java)

    val streamHealthChecker = StreamHealthChecker(streamOkHttpClient)
    val liveTvRepository = LiveTvRepository(appContext, dao, iptvService, streamHealthChecker)
    val radioRepository = RadioRepository(dao, radioService)
    val podcastRepository = PodcastRepository(dao, iptvService, itunesService)
    val podcastDownloader = PodcastDownloader(appContext, apiOkHttpClient, dao)
    val updateChecker = UpdateChecker(githubService)

    val audioController = AudioPlaybackController(appContext)
    val fmController = FmRadioHardwareController(appContext)
}
