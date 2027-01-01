package com.aioutofbox.radar.data.repository

import com.aioutofbox.radar.data.local.EnrichedIntelDao
import com.aioutofbox.radar.data.mapper.EntityMappers.toDomain
import com.aioutofbox.radar.data.mapper.EntityMappers.toEntity
import com.aioutofbox.radar.data.remote.ArticleExtractor
import com.aioutofbox.radar.data.remote.ConditionalFetchClient
import com.aioutofbox.radar.data.remote.ConditionalFetchResult
import com.aioutofbox.radar.data.remote.DevToApiService
import com.aioutofbox.radar.data.remote.GitHubApiService
import com.aioutofbox.radar.data.remote.HackerNewsApiService
import com.aioutofbox.radar.data.remote.HuggingFaceApiService
import com.aioutofbox.radar.data.remote.RssFeedEngine
import com.aioutofbox.radar.domain.model.EnrichedIntel
import com.aioutofbox.radar.domain.model.EnrichedSpec
import com.aioutofbox.radar.domain.model.Story
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Source-aware live intelligence enrichment (Core 2.0):
 * - GitHub repos (stars, forks, issues, latest release)
 * - Hugging Face models & Daily Papers
 * - Hacker News discussions (top community comments + linked article excerpt)
 * - DEV.to full article excerpts
 * - Any HTTPS lab blog / RSS / journalism article (OG meta + readable lead paragraphs)
 */
@Singleton
class EnrichmentRepository @Inject constructor(
    private val json: Json,
    private val dao: EnrichedIntelDao,
    private val gitHubApi: GitHubApiService,
    private val hfApi: HuggingFaceApiService,
    private val hnApi: HackerNewsApiService,
    private val devToApi: DevToApiService,
    private val fetchClient: ConditionalFetchClient,
) {
    private val ttlMs = 6 * 3600_000L
    private val numFmt = NumberFormat.getIntegerInstance(Locale.US)

    suspend fun enrich(story: Story): EnrichedIntel? = withContext(Dispatchers.IO) {
        val cached = dao.getByStoryId(story.id)?.toDomain(json)
        if (cached != null && System.currentTimeMillis() - cached.fetchedEpochMs < ttlMs) {
            return@withContext cached
        }

        val fresh = runCatching {
            val slug = extractRepoSlug(story)
            val hfId = extractHfModelId(story)
            val paperId = extractPaperId(story)
            val hnId = story.id.takeIf { it.startsWith("hn-") }?.removePrefix("hn-")
            val devId = story.id.takeIf { it.startsWith("dev-") }?.removePrefix("dev-")
            when {
                slug != null -> enrichGitHub(story, slug)
                hfId != null -> enrichHuggingFace(story, hfId)
                paperId != null -> enrichPaper(story, paperId)
                hnId != null -> enrichHackerNews(story, hnId)
                devId != null -> enrichDevTo(story, devId)
                story.url.startsWith("https://") -> enrichWebArticle(story)
                else -> null
            }
        }.getOrNull()

        if (fresh != null) {
            dao.upsert(fresh.toEntity(json))
            return@withContext fresh
        }
        return@withContext cached
    }

    private fun extractRepoSlug(story: Story): String? {
        val m = Regex("""github\.com/([^/\s]+)/([^/\s?#]+)""", RegexOption.IGNORE_CASE).find(story.url)
        if (m != null) return "${m.groupValues[1]}/${m.groupValues[2].removeSuffix(".git")}"
        if (story.source == "github" && Regex("""^[^/\s]+/[^/\s]+$""").matches(story.title.trim())) {
            return story.title.trim()
        }
        return null
    }

    private fun extractHfModelId(story: Story): String? {
        val m = Regex("""huggingface\.co/([^/\s]+)/([^/\s?#]+)""", RegexOption.IGNORE_CASE).find(story.url)
        if (m != null && m.groupValues[1].lowercase() !in setOf("papers", "datasets", "spaces", "blog")) {
            return "${m.groupValues[1]}/${m.groupValues[2]}"
        }
        if (story.source == "huggingface" && Regex("""^[^/\s]+/[^/\s]+$""").matches(story.title.trim())) {
            return story.title.trim()
        }
        return null
    }

    private fun extractPaperId(story: Story): String? =
        Regex("""(?:huggingface\.co/papers|arxiv\.org/abs)/([0-9]+\.[0-9]+)""", RegexOption.IGNORE_CASE)
            .find(story.url)?.groupValues?.get(1)

    private suspend fun enrichGitHub(story: Story, slug: String): EnrichedIntel {
        val (owner, repoName) = slug.split('/', limit = 2)
        val repo = gitHubApi.getRepository(owner, repoName)
        val release = runCatching { gitHubApi.getLatestRelease(owner, repoName) }.getOrNull()
        val license = repo.license?.spdxId ?: repo.license?.name ?: "Not specified"
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        val highlights = buildList {
            add("Primary language: ${repo.language ?: "Multi-language"}")
            add("Community traction: ${numFmt.format(repo.stars)} stars · ${numFmt.format(repo.forks)} forks · ${numFmt.format(repo.openIssues)} open issues")
            add("License: $license")
            if (repo.topics.isNotEmpty()) add("Topics: ${repo.topics.take(6).joinToString(", ")}")
            add(
                if (release?.tagName != null) "Latest release: ${release.tagName} (${(release.publishedAt ?: "").take(10)})"
                else "Active via commits/branches (no formal release tag yet)",
            )
        }

        return EnrichedIntel(
            storyId = story.id,
            status = "ENRICHED_LIVE",
            subjectType = "Open-Source Repository",
            sourceName = "GitHub · $slug",
            intro = repo.description ?: story.summary,
            highlights = highlights,
            whyItMatters = "Tracked via GitHub API: ${numFmt.format(repo.stars)} stars, ${numFmt.format(repo.forks)} forks, ${numFmt.format(repo.openIssues)} open issues.",
            latestDev = if (release?.tagName != null) {
                "Release ${release.tagName} published ${(release.publishedAt ?: "").take(10)}: ${(release.body ?: release.name ?: "Release notes available on GitHub.").take(260)}"
            } else {
                "Last repository push recorded on ${(repo.pushedAt ?: story.date).take(10)}."
            },
            practical = repo.homepage?.takeIf { it.startsWith("http") }?.let { "Project documentation: $it" } ?: "",
            specs = listOf(
                EnrichedSpec("Owner / Repo", slug),
                EnrichedSpec("Stars / Forks", "${numFmt.format(repo.stars)} / ${numFmt.format(repo.forks)}"),
                EnrichedSpec("Language", repo.language ?: "Unavailable"),
                EnrichedSpec("License", license),
                EnrichedSpec("Default Branch", repo.defaultBranch ?: "Unavailable"),
                EnrichedSpec("Last Push", (repo.pushedAt ?: "").take(10).ifBlank { "Unavailable" }),
            ),
            evidenceUrl = repo.htmlUrl.ifBlank { story.url },
            fetchedAt = today,
        )
    }

    private suspend fun enrichHuggingFace(story: Story, modelId: String): EnrichedIntel {
        val m = hfApi.getModelDetail(modelId)
        val lic = m.tags.firstOrNull { it.startsWith("license:") }?.removePrefix("license:") ?: "See model card"
        val params = m.safetensors?.total?.let { "${"%.2f".format(it / 1e9)}B parameters" } ?: "Not disclosed in safetensors"
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        return EnrichedIntel(
            storyId = story.id,
            status = "ENRICHED_LIVE",
            subjectType = "AI Model Card",
            sourceName = "Hugging Face · $modelId",
            intro = listOfNotNull(
                m.pipelineTag?.let { "Task: $it" },
                params.takeIf { !it.startsWith("Not disclosed") },
                m.libraryName?.let { "Library: $it" },
                if (m.gated) "Gated access" else "Open weights",
            ).joinToString(" · "),
            highlights = listOf(
                "Pipeline task: ${m.pipelineTag ?: "Not specified"}",
                "Parameter count: $params",
                "Usage metrics: ${numFmt.format(m.downloads)} downloads · ${numFmt.format(m.likes)} likes",
                "Access & License: ${if (m.gated) "Gated (approval required)" else "Open access"} · $lic",
            ),
            whyItMatters = "Recorded on Hugging Face Hub with ${numFmt.format(m.downloads)} downloads and ${numFmt.format(m.likes)} likes.",
            latestDev = "Model repository last modified on ${(m.lastModified ?: story.date).take(10)}.",
            practical = "",
            specs = listOf(
                EnrichedSpec("Model ID", modelId),
                EnrichedSpec("Task", m.pipelineTag ?: "Unavailable"),
                EnrichedSpec("Parameters", params),
                EnrichedSpec("Library", m.libraryName ?: "Unavailable"),
                EnrichedSpec("Downloads / Likes", "${numFmt.format(m.downloads)} / ${numFmt.format(m.likes)}"),
                EnrichedSpec("License", lic),
            ),
            evidenceUrl = "https://huggingface.co/$modelId",
            fetchedAt = today,
        )
    }

    private suspend fun enrichPaper(story: Story, paperId: String): EnrichedIntel {
        val p = hfApi.getPaperDetail(paperId)
        val authors = p.authors.mapNotNull { it.name?.takeIf(String::isNotBlank) }
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        return EnrichedIntel(
            storyId = story.id,
            status = "ENRICHED_LIVE",
            subjectType = "Research Paper",
            sourceName = "HF Daily Papers · arXiv:$paperId",
            intro = (p.summary ?: story.summary).take(460),
            highlights = buildList {
                if (authors.isNotEmpty()) {
                    add("Authors: ${authors.take(5).joinToString(", ")}${if (authors.size > 5) " (+${authors.size - 5} more)" else ""}")
                }
                add("Published: ${(p.publishedAt ?: story.date).take(10)}")
                add("HF Papers upvotes: ${p.upvotes}")
                p.githubRepo?.takeIf(String::isNotBlank)?.let { add("Linked code repository: $it") }
            },
            whyItMatters = if (authors.isNotEmpty()) "Authored by ${authors.take(4).joinToString(", ")}${if (authors.size > 4) " et al." else ""} (arXiv:$paperId)." else "",
            latestDev = "Published ${(p.publishedAt ?: story.date).take(10)} · ${p.upvotes} upvotes on HF Daily Papers.",
            practical = p.githubRepo?.takeIf(String::isNotBlank)?.let { "Code repository: $it" } ?: "",
            specs = listOf(
                EnrichedSpec("arXiv ID", paperId),
                EnrichedSpec("Authors", authors.size.toString()),
                EnrichedSpec("Published", (p.publishedAt ?: "").take(10).ifBlank { "Unavailable" }),
                EnrichedSpec("Upvotes", p.upvotes.toString()),
                EnrichedSpec("Code Repo", p.githubRepo ?: "Not linked"),
            ),
            evidenceUrl = "https://huggingface.co/papers/$paperId",
            fetchedAt = today,
        )
    }

    private suspend fun enrichHackerNews(story: Story, hnId: String): EnrichedIntel? {
        val item = runCatching { hnApi.getItem(hnId) }.getOrNull()
        val topComments = item?.children.orEmpty()
            .filter { it.type == "comment" && !it.text.isNullOrBlank() }
            .mapNotNull { c ->
                val clean = RssFeedEngine.cleanText(c.text.orEmpty())
                if (clean.length < 40) null
                else "${c.author ?: "HN user"}: ${clean.take(240)}${if (clean.length > 240) "…" else ""}"
            }
            .take(4)

        val linkedArticle = item?.url
            ?.takeIf { it.startsWith("https://") && !it.contains("news.ycombinator.com") }
            ?.let { targetUrl ->
                when (val r = fetchClient.fetchText("article-${story.id}", targetUrl, acceptHeader = "text/html,application/xhtml+xml", maxBytes = 192 * 1024, ignoreConditional = true)) {
                    is ConditionalFetchResult.Body -> ArticleExtractor.extract(r.content)
                    else -> null
                }
            }

        if (topComments.isEmpty() && linkedArticle == null) return null
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val intro = linkedArticle?.leadParagraphs?.firstOrNull()
            ?: linkedArticle?.description?.takeIf(String::isNotBlank)
            ?: RssFeedEngine.cleanText(item?.text.orEmpty()).take(400)
            .ifBlank { story.summary }

        return EnrichedIntel(
            storyId = story.id,
            status = "ENRICHED_LIVE",
            subjectType = "Hacker News Discussion",
            sourceName = "Hacker News · #${hnId}",
            intro = intro,
            highlights = topComments.ifEmpty {
                linkedArticle?.leadParagraphs?.drop(1).orEmpty()
            },
            whyItMatters = if (topComments.isNotEmpty()) {
                "Top ${topComments.size} community perspectives pulled directly from HN thread #$hnId — useful for evaluating real-world skepticism & edge cases."
            } else {
                ""
            },
            latestDev = "Thread score: ${item?.points ?: 0} points · ${item?.children?.size ?: 0} top-level comments.",
            practical = linkedArticle?.leadParagraphs?.getOrNull(1).orEmpty(),
            specs = buildList {
                add(EnrichedSpec("HN Thread", "#$hnId"))
                add(EnrichedSpec("Points", (item?.points ?: 0).toString()))
                add(EnrichedSpec("Comments Sampled", topComments.size.toString()))
                linkedArticle?.publishedDate?.takeIf(String::isNotBlank)?.let { add(EnrichedSpec("Published", it)) }
            },
            evidenceUrl = "https://news.ycombinator.com/item?id=$hnId",
            fetchedAt = today,
        )
    }

    private suspend fun enrichDevTo(story: Story, devId: String): EnrichedIntel? {
        val art = runCatching { devToApi.getArticleById(devId) }.getOrNull() ?: return null
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val excerpt = ArticleExtractor.extractMarkdownExcerpt(art.bodyMarkdown.orEmpty(), maxChars = 480)
            .ifBlank { art.description?.trim().orEmpty() }
            .ifBlank { story.summary }
        val author = art.user?.name?.takeIf(String::isNotBlank) ?: art.user?.username ?: "DEV Community"

        return EnrichedIntel(
            storyId = story.id,
            status = "ENRICHED_LIVE",
            subjectType = "Technical Article",
            sourceName = "DEV.to · $author",
            intro = excerpt,
            highlights = buildList {
                art.description?.takeIf(String::isNotBlank)?.let { add(it.trim()) }
                add("Community engagement: ${numFmt.format(art.reactions)} reactions · ${numFmt.format(art.commentsCount)} comments")
                if (art.tags.isNotEmpty()) add("Tags: ${art.tags.take(5).joinToString(", ")}")
            },
            whyItMatters = "Written by $author (${art.readingTimeMinutes} min read on DEV.to).",
            latestDev = "Published ${(art.publishedAt ?: story.date).take(10)}.",
            practical = "",
            specs = listOf(
                EnrichedSpec("Author", author),
                EnrichedSpec("Reactions", numFmt.format(art.reactions)),
                EnrichedSpec("Comments", numFmt.format(art.commentsCount)),
                EnrichedSpec("Read Time", "${art.readingTimeMinutes} min"),
            ),
            evidenceUrl = art.url.ifBlank { story.url },
            fetchedAt = today,
        )
    }

    private suspend fun enrichWebArticle(story: Story): EnrichedIntel? {
        val res = fetchClient.fetchText(
            sourceKey = "article-${story.id}",
            url = story.url,
            acceptHeader = "text/html,application/xhtml+xml;q=0.9,*/*;q=0.8",
            maxBytes = 192 * 1024,
            ignoreConditional = true,
        )
        val html = (res as? ConditionalFetchResult.Body)?.content ?: return null
        val extracted = ArticleExtractor.extract(html)
        if (extracted.description.isBlank() && extracted.leadParagraphs.isEmpty()) return null
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val lead = extracted.leadParagraphs.firstOrNull() ?: extracted.description

        return EnrichedIntel(
            storyId = story.id,
            status = "ENRICHED_LIVE",
            subjectType = if (story.tier == 1) "Primary Source Briefing" else "Editorial Article",
            sourceName = story.publisher.substringBefore('·').trim().ifBlank { "Web Source" },
            intro = lead.take(480),
            highlights = extracted.leadParagraphs.drop(1).ifEmpty {
                listOfNotNull(extracted.description.takeIf { it.isNotBlank() && it != lead })
            },
            whyItMatters = if (extracted.author.isNotBlank()) "By ${extracted.author}" else "",
            latestDev = extracted.publishedDate.takeIf(String::isNotBlank)?.let { "Published $it." }.orEmpty(),
            practical = "",
            specs = buildList {
                add(EnrichedSpec("Publisher", story.publisher.substringBefore('·').trim()))
                if (extracted.author.isNotBlank()) add(EnrichedSpec("Author", extracted.author))
                if (extracted.publishedDate.isNotBlank()) add(EnrichedSpec("Published", extracted.publishedDate))
                add(EnrichedSpec("Verification", story.verificationStatus))
            },
            evidenceUrl = story.url,
            fetchedAt = today,
        )
    }
}
