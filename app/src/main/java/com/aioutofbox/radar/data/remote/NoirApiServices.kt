package com.aioutofbox.radar.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

// ==================== GITHUB ====================
@Serializable
data class GitHubSearchResponse(
    val items: List<GitHubRepoDto> = emptyList(),
)

@Serializable
data class GitHubRepoDto(
    val id: Long = 0,
    val name: String = "",
    @SerialName("full_name") val fullName: String = "",
    val description: String? = null,
    @SerialName("html_url") val htmlUrl: String = "",
    val homepage: String? = null,
    val language: String? = null,
    @SerialName("stargazers_count") val stars: Int = 0,
    @SerialName("forks_count") val forks: Int = 0,
    @SerialName("open_issues_count") val openIssues: Int = 0,
    @SerialName("default_branch") val defaultBranch: String? = null,
    @SerialName("pushed_at") val pushedAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    val topics: List<String> = emptyList(),
    val license: GitHubLicenseDto? = null,
)

@Serializable
data class GitHubLicenseDto(
    @SerialName("spdx_id") val spdxId: String? = null,
    val name: String? = null,
)

@Serializable
data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String? = null,
    val name: String? = null,
    val body: String? = null,
    @SerialName("published_at") val publishedAt: String? = null,
)

interface GitHubApiService {
    @GET("search/repositories")
    suspend fun searchTrendingAiRepos(
        @Query("q") query: String = "ai OR llm OR agent OR mcp stars:>150",
        @Query("sort") sort: String = "updated",
        @Query("order") order: String = "desc",
        @Query("per_page") perPage: Int = 15,
        @Query("page") page: Int = 1,
    ): GitHubSearchResponse

    @GET("repos/{owner}/{repo}")
    suspend fun getRepository(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
    ): GitHubRepoDto

    @GET("repos/{owner}/{repo}/releases/latest")
    suspend fun getLatestRelease(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
    ): GitHubReleaseDto
}

// ==================== HUGGING FACE ====================
@Serializable
data class HfSafetensorsDto(
    val total: Long? = null,
)

@Serializable
data class HfModelDto(
    val id: String = "",
    val likes: Int = 0,
    val downloads: Long = 0,
    @SerialName("pipeline_tag") val pipelineTag: String? = null,
    @SerialName("library_name") val libraryName: String? = null,
    val lastModified: String? = null,
    val createdAt: String? = null,
    val gated: Boolean = false,
    val tags: List<String> = emptyList(),
    val safetensors: HfSafetensorsDto? = null,
)

@Serializable
data class HfAuthorDto(
    val name: String? = null,
)

@Serializable
data class HfPaperInnerDto(
    val id: String? = null,
    val title: String? = null,
    val summary: String? = null,
    val upvotes: Int = 0,
    val publishedAt: String? = null,
    val githubRepo: String? = null,
    val authors: List<HfAuthorDto> = emptyList(),
)

@Serializable
data class HfDailyPaperEntryDto(
    val publishedAt: String? = null,
    val paper: HfPaperInnerDto? = null,
    val title: String? = null,
    val summary: String? = null,
    val upvotes: Int = 0,
    val id: String? = null,
)

interface HuggingFaceApiService {
    @GET("api/models")
    suspend fun getTrendingModels(
        @Query("sort") sort: String = "likes7d",
        @Query("direction") direction: Int = -1,
        @Query("limit") limit: Int = 15,
    ): List<HfModelDto>

    @GET("api/models")
    suspend fun getLatestModels(
        @Query("sort") sort: String = "lastModified",
        @Query("direction") direction: Int = -1,
        @Query("limit") limit: Int = 15,
    ): List<HfModelDto>

    @GET("api/models/{modelId}")
    suspend fun getModelDetail(
        @Path("modelId", encoded = true) modelId: String,
    ): HfModelDto

    @GET("api/daily_papers")
    suspend fun getDailyPapers(
        @Query("limit") limit: Int = 15,
    ): List<HfDailyPaperEntryDto>

    @GET("api/papers/{paperId}")
    suspend fun getPaperDetail(
        @Path("paperId") paperId: String,
    ): HfPaperInnerDto
}

// ==================== HACKER NEWS (ALGOLIA) ====================
@Serializable
data class HnSearchResponse(
    val hits: List<HnHitDto> = emptyList(),
    val page: Int = 0,
    val nbPages: Int = 1,
)

@Serializable
data class HnHitDto(
    val objectID: String = "",
    val title: String? = null,
    val url: String? = null,
    val author: String? = null,
    val points: Int? = null,
    @SerialName("num_comments") val numComments: Int? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class HnCommentDto(
    val id: Long = 0,
    val author: String? = null,
    val text: String? = null,
    val type: String? = null,
    val children: List<HnCommentDto> = emptyList(),
)

@Serializable
data class HnItemResponse(
    val id: Long = 0,
    val title: String? = null,
    val url: String? = null,
    val points: Int? = null,
    val text: String? = null,
    val children: List<HnCommentDto> = emptyList(),
)

interface HackerNewsApiService {
    @GET("api/v1/search_by_date")
    suspend fun searchAiStories(
        @Query("query") query: String = "AI OR LLM OR OpenAI OR Anthropic OR Gemini",
        @Query("tags") tags: String = "story",
        @Query("hitsPerPage") hitsPerPage: Int = 15,
        @Query("page") page: Int = 0,
    ): HnSearchResponse

    @GET("api/v1/items/{id}")
    suspend fun getItem(
        @Path("id") id: String,
    ): HnItemResponse
}

// ==================== DEV.TO ====================
@Serializable
data class DevToUserDto(
    val name: String? = null,
    val username: String? = null,
)

@Serializable
data class DevToArticleDto(
    val id: Long = 0,
    val title: String = "",
    val description: String? = null,
    val url: String = "",
    @SerialName("cover_image") val coverImage: String? = null,
    @SerialName("published_at") val publishedAt: String? = null,
    @SerialName("public_reactions_count") val reactions: Int = 0,
    @SerialName("reading_time_minutes") val readingTimeMinutes: Int = 4,
    @SerialName("tag_list") val tagList: List<String> = emptyList(),
    val user: DevToUserDto? = null,
)

@Serializable
data class DevToArticleDetailDto(
    val id: Long = 0,
    val title: String = "",
    val description: String? = null,
    @SerialName("body_markdown") val bodyMarkdown: String? = null,
    val url: String = "",
    @SerialName("cover_image") val coverImage: String? = null,
    @SerialName("published_at") val publishedAt: String? = null,
    @SerialName("public_reactions_count") val reactions: Int = 0,
    @SerialName("comments_count") val commentsCount: Int = 0,
    @SerialName("reading_time_minutes") val readingTimeMinutes: Int = 4,
    val tags: List<String> = emptyList(),
    val user: DevToUserDto? = null,
)

interface DevToApiService {
    @GET("api/articles")
    suspend fun getAiArticles(
        @Query("tag") tag: String = "ai",
        @Query("state") state: String = "fresh",
        @Query("per_page") perPage: Int = 15,
        @Query("page") page: Int = 1,
    ): List<DevToArticleDto>

    @GET("api/articles/{id}")
    suspend fun getArticleById(
        @Path("id") id: String,
    ): DevToArticleDetailDto
}

// ==================== REDDIT r/LocalLLaMA ====================
@Serializable
data class RedditPreviewSourceDto(
    val url: String? = null,
)

@Serializable
data class RedditPreviewImageDto(
    val source: RedditPreviewSourceDto? = null,
)

@Serializable
data class RedditPreviewDto(
    val images: List<RedditPreviewImageDto> = emptyList(),
)

@Serializable
data class RedditPostDataDto(
    val id: String = "",
    val title: String? = null,
    val selftext: String? = null,
    val permalink: String? = null,
    val author: String? = null,
    @SerialName("link_flair_text") val flair: String? = null,
    val ups: Int = 0,
    @SerialName("num_comments") val numComments: Int = 0,
    @SerialName("created_utc") val createdUtc: Double = 0.0,
    val stickied: Boolean = false,
    val thumbnail: String? = null,
    val preview: RedditPreviewDto? = null,
)

@Serializable
data class RedditChildDto(
    val data: RedditPostDataDto? = null,
)

@Serializable
data class RedditListingDataDto(
    val children: List<RedditChildDto> = emptyList(),
    val after: String? = null,
)

@Serializable
data class RedditResponseDto(
    val data: RedditListingDataDto? = null,
)

interface RedditApiService {
    @GET("r/LocalLLaMA/hot.json")
    suspend fun getLocalLlamaHot(
        @Query("limit") limit: Int = 12,
        @Query("after") after: String? = null,
    ): RedditResponseDto
}

// ==================== OPENROUTER ====================
@Serializable
data class OpenRouterModelsResponse(
    val data: List<OpenRouterModelDto> = emptyList(),
)

@Serializable
data class OpenRouterPricingDto(
    val prompt: String? = null,
    val completion: String? = null,
)

@Serializable
data class OpenRouterModelDto(
    val id: String = "",
    val name: String = "",
    @SerialName("context_length") val contextLength: Int? = null,
    val pricing: OpenRouterPricingDto? = null,
)

interface OpenRouterApiService {
    @GET("api/v1/models")
    suspend fun getModels(): OpenRouterModelsResponse
}
