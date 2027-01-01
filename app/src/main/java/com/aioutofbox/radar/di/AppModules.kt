package com.aioutofbox.radar.di

import android.content.Context
import androidx.room.Room
import com.aioutofbox.radar.data.local.AuditDao
import com.aioutofbox.radar.data.local.EnrichedIntelDao
import com.aioutofbox.radar.data.local.FollowedModelDao
import com.aioutofbox.radar.data.local.NoirDatabase
import com.aioutofbox.radar.data.local.NotificationDao
import com.aioutofbox.radar.data.local.PipelineDao
import com.aioutofbox.radar.data.local.SourceHealthDao
import com.aioutofbox.radar.data.local.StoryDao
import com.aioutofbox.radar.data.local.TopicDao
import com.aioutofbox.radar.data.remote.DevToApiService
import com.aioutofbox.radar.data.remote.GitHubApiService
import com.aioutofbox.radar.data.remote.HackerNewsApiService
import com.aioutofbox.radar.data.remote.HuggingFaceApiService
import com.aioutofbox.radar.data.remote.OpenRouterApiService
import com.aioutofbox.radar.data.remote.RedditApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.Cache
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(@ApplicationContext context: Context): OkHttpClient {
        val cache = Cache(File(context.cacheDir, "http_cache"), 16L * 1024L * 1024L)
        return OkHttpClient.Builder()
            .cache(cache)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val orig = chain.request()
                val reqBuilder = orig.newBuilder()
                    .header("User-Agent", "NOIR-SIGNAL-Android/4.9")
                    .header("Cache-Control", "no-cache")
                    .cacheControl(okhttp3.CacheControl.FORCE_NETWORK)
                if (orig.header("Accept") == null) {
                    reqBuilder.header("Accept", "application/json")
                }
                chain.proceed(reqBuilder.build())
            }
            .build()
    }

    private fun buildRetrofit(baseUrl: String, client: OkHttpClient, json: Json): Retrofit =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

    @Provides @Singleton
    fun provideGitHubApi(client: OkHttpClient, json: Json): GitHubApiService =
        buildRetrofit("https://api.github.com/", client, json).create(GitHubApiService::class.java)

    @Provides @Singleton
    fun provideHuggingFaceApi(client: OkHttpClient, json: Json): HuggingFaceApiService =
        buildRetrofit("https://huggingface.co/", client, json).create(HuggingFaceApiService::class.java)

    @Provides @Singleton
    fun provideHackerNewsApi(client: OkHttpClient, json: Json): HackerNewsApiService =
        buildRetrofit("https://hn.algolia.com/", client, json).create(HackerNewsApiService::class.java)

    @Provides @Singleton
    fun provideDevToApi(client: OkHttpClient, json: Json): DevToApiService =
        buildRetrofit("https://dev.to/", client, json).create(DevToApiService::class.java)

    @Provides @Singleton
    fun provideRedditApi(client: OkHttpClient, json: Json): RedditApiService =
        buildRetrofit("https://www.reddit.com/", client, json).create(RedditApiService::class.java)

    @Provides @Singleton
    fun provideOpenRouterApi(client: OkHttpClient, json: Json): OpenRouterApiService =
        buildRetrofit("https://openrouter.ai/", client, json).create(OpenRouterApiService::class.java)

    @Provides @Singleton
    fun provideDatabase(@ApplicationContext context: Context): NoirDatabase =
        Room.databaseBuilder(context, NoirDatabase::class.java, NoirDatabase.DB_NAME)
            .addMigrations(NoirDatabase.MIGRATION_1_2)
            .build()

    @Provides fun provideStoryDao(db: NoirDatabase): StoryDao = db.storyDao()
    @Provides fun provideEnrichedDao(db: NoirDatabase): EnrichedIntelDao = db.enrichedIntelDao()
    @Provides fun provideTopicDao(db: NoirDatabase): TopicDao = db.topicDao()
    @Provides fun provideNotificationDao(db: NoirDatabase): NotificationDao = db.notificationDao()
    @Provides fun provideSourceHealthDao(db: NoirDatabase): SourceHealthDao = db.sourceHealthDao()
    @Provides fun providePipelineDao(db: NoirDatabase): PipelineDao = db.pipelineDao()
    @Provides fun provideFollowedModelDao(db: NoirDatabase): FollowedModelDao = db.followedModelDao()
    @Provides fun provideAuditDao(db: NoirDatabase): AuditDao = db.auditDao()
}
