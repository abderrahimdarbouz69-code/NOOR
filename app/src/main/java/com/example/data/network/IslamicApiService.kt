package com.example.data.network

import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

// ---- AlQuran.cloud Models ----
@JsonClass(generateAdapter = true)
data class AlQuranMultiEditionResponse(
    val code: Int = 0,
    val status: String = "",
    val data: List<AlQuranSurahEdition> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AlQuranSurahEdition(
    val number: Int = 0,
    val name: String = "",
    val revelationType: String = "",
    val numberOfAyahs: Int = 0,
    val ayahs: List<AlQuranAyahDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AlQuranAyahDto(
    val numberInSurah: Int = 0,
    val text: String = ""
)

interface AlQuranCloudApi {
    @GET("surah/{surahNumber}/editions/quran-uthmani,ar.muyassar")
    suspend fun getSurahWithMuyassar(
        @Path("surahNumber") surahNumber: Int
    ): AlQuranMultiEditionResponse

    @GET("surah/{surahNumber}/editions/{edition}")
    suspend fun getSurahEdition(
        @Path("surahNumber") surahNumber: Int,
        @Path("edition") edition: String
    ): AlQuranMultiEditionResponse
}

// ---- Quran.com v4 Scholarly Tafsir & Word-by-Word Models ----
@JsonClass(generateAdapter = true)
data class QuranComTafsirResponse(
    val tafsirs: List<QuranComTafsirItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class QuranComTafsirItem(
    @Json(name = "resource_id") val resourceId: Int = 0,
    @Json(name = "verse_key") val verseKey: String = "",
    val text: String = ""
)

@JsonClass(generateAdapter = true)
data class QuranComVersesResponse(
    val verses: List<QuranComVerseItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class QuranComVerseItem(
    @Json(name = "verse_key") val verseKey: String = "",
    @Json(name = "text_uthmani") val textUthmani: String = ""
)

interface QuranComApi {
    @GET("tafsirs/{tafsirId}/by_chapter/{chapterNumber}")
    suspend fun getTafsirByChapter(
        @Path("tafsirId") tafsirId: Int,
        @Path("chapterNumber") chapterNumber: Int,
        @Query("per_page") perPage: Int = 300
    ): QuranComTafsirResponse

    @GET("verses/by_chapter/{chapterNumber}")
    suspend fun getVersesByChapter(
        @Path("chapterNumber") chapterNumber: Int,
        @Query("fields") fields: String = "text_uthmani",
        @Query("per_page") perPage: Int = 300
    ): QuranComVersesResponse
}

// ---- Hadith API Models (fawazahmed0/hadith-api) ----
@JsonClass(generateAdapter = true)
data class HadithApiCollectionResponse(
    val metadata: HadithApiMetadata? = null,
    val hadiths: List<HadithApiItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class HadithApiMetadata(
    val name: String = ""
)

@JsonClass(generateAdapter = true)
data class HadithApiItem(
    val hadithnumber: Double = 0.0,
    val text: String = ""
)

interface HadithRemoteApi {
    @GET("editions/{edition}.min.json")
    suspend fun getCollection(
        @Path("edition") edition: String
    ): HadithApiCollectionResponse
}

// ---- Aladhan Prayer Times & Hijri API ----
@JsonClass(generateAdapter = true)
data class AladhanResponse(
    val code: Int = 0,
    val data: AladhanData? = null
)

@JsonClass(generateAdapter = true)
data class AladhanData(
    val timings: AladhanTimings? = null,
    val date: AladhanDate? = null
)

@JsonClass(generateAdapter = true)
data class AladhanTimings(
    @Json(name = "Fajr") val fajr: String = "",
    @Json(name = "Sunrise") val sunrise: String = "",
    @Json(name = "Dhuhr") val dhuhr: String = "",
    @Json(name = "Asr") val asr: String = "",
    @Json(name = "Maghrib") val maghrib: String = "",
    @Json(name = "Isha") val isha: String = ""
)

@JsonClass(generateAdapter = true)
data class AladhanDate(
    val hijri: AladhanHijri? = null
)

@JsonClass(generateAdapter = true)
data class AladhanHijri(
    val day: String = "",
    val year: String = "",
    val month: AladhanHijriMonth? = null
)

@JsonClass(generateAdapter = true)
data class AladhanHijriMonth(
    val number: Int = 1,
    val ar: String = ""
)

interface AladhanApi {
    @GET("timings/{timestamp}")
    suspend fun getTimings(
        @Path("timestamp") timestampSeconds: Long,
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("method") method: Int = 4
    ): AladhanResponse
}

object NetworkModule {
    private val logging = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
    }

    @Volatile
    private var httpCache: okhttp3.Cache? = null

    fun initCache(context: android.content.Context) {
        if (httpCache == null) {
            runCatching {
                val dir = java.io.File(context.applicationContext.cacheDir, "islamic_http_cache")
                httpCache = okhttp3.Cache(dir, 25L * 1024L * 1024L)
            }
        }
    }

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .apply { httpCache?.let { cache(it) } }
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
    }

    val alQuranCloudApi: AlQuranCloudApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.alquran.cloud/v1/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(AlQuranCloudApi::class.java)
    }

    val quranComApi: QuranComApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.quran.com/api/v4/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(QuranComApi::class.java)
    }

    val hadithRemoteApi: HadithRemoteApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(HadithRemoteApi::class.java)
    }

    val aladhanApi: AladhanApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.aladhan.com/v1/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(AladhanApi::class.java)
    }
}
