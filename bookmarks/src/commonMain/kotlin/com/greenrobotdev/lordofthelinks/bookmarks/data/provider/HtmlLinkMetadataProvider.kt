package com.greenrobotdev.lordofthelinks.bookmarks.data.provider

import com.greenrobotdev.lordofthelinks.bookmarks.domain.provider.HttpStatusException
import com.greenrobotdev.lordofthelinks.bookmarks.domain.provider.LinkMetadata
import com.greenrobotdev.lordofthelinks.bookmarks.domain.provider.LinkMetadataProvider
import com.greenrobotdev.lordofthelinks.design.debug.DebugLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import io.ktor.http.URLBuilder
import io.ktor.http.takeFrom
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.header
import io.ktor.client.request.get
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Service for fetching URL metadata (title, description, etc.)
 * Uses multiple strategies to extract metadata from web pages
 */
class HtmlLinkMetadataProvider(private val httpClient: HttpClient) : LinkMetadataProvider {

    /**
     * Fetches metadata from the given URL
     * Returns Flow<Result> to support coroutines and error handling
     */
    override suspend fun fetchMetadata(url: String): Flow<Result<LinkMetadata>> = flow {
        DebugLog.d("Metadata") { "🔍 HtmlLinkMetadataProvider: Starting fetch for URL: $url" }

        if (url.isBlank()) {
            emit(Result.failure(IllegalArgumentException("URL cannot be blank")))
            return@flow
        }

        // Validate URL format
        if (!isValidUrl(url)) {
            emit(Result.failure(IllegalArgumentException("Invalid URL format")))
            return@flow
        }

        try {
            DebugLog.d("Metadata") { "🌐 HtmlLinkMetadataProvider: Making HTTP request to $url" }
            val response: HttpResponse = httpClient.get(url) {
                // Set user agent to avoid being blocked
                header(
                    "User-Agent",
                    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) " +
                        "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36"
                )
                // Follow redirects
                header(
                    "Accept",
                    "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,*/*;q=0.8"
                )
                // Add more headers to look like a real browser
                header("Accept-Language", "en-US,en;q=0.9")
                // No Accept-Encoding here: OkHttp only un-gzips responses when it adds that header
                // itself. Setting it by hand left the HTML compressed, so no tag was ever found.
            }

            when (response.status) {
                HttpStatusCode.OK, HttpStatusCode.MovedPermanently, HttpStatusCode.Found,
                HttpStatusCode.TemporaryRedirect, HttpStatusCode.PermanentRedirect -> {
                    DebugLog.d("Metadata") { "✅ HtmlLinkMetadataProvider: Got response ${response.status}" }
                    val htmlContent = response.body<String>()
                    DebugLog.d("Metadata") { "📄 HtmlLinkMetadataProvider: Received ${htmlContent.length} characters" }

                    if (htmlContent.isNotBlank()) {
                        val metadata = extractMetadata(htmlContent, url)
                        DebugLog.d("Metadata") { "🎯 HtmlLinkMetadataProvider: Extracted title: ${metadata.title}" }
                        emit(Result.success(metadata))
                    } else {
                        DebugLog.d("Metadata") { "⚠️ HtmlLinkMetadataProvider: Empty response from server" }
                        emit(Result.failure(Exception("Empty response from server")))
                    }
                }

                else -> {
                    DebugLog.d("Metadata") {
                        "❌ HtmlLinkMetadataProvider: HTTP error ${response.status.value}: " +
                            "${response.status.description}"
                    }
                    emit(
                        Result.failure(
                            HttpStatusException(
                                response.status.value, response.status.description
                            )
                        )
                    )
                }
            }
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            // cancellation (incl. first() AbortFlow) must propagate, not become Result.failure
            throw e
        } catch (e: Exception) {
            DebugLog.d("Metadata") { "❌ HtmlLinkMetadataProvider: Exception - ${e::class.simpleName}: ${e.message}" }
            e.printStackTrace()

            val errorMessage = when {
                e.message?.contains(
                    "ConnectException",
                    ignoreCase = true
                ) == true -> "Network connection failed. Check your internet connection."

                e.message?.contains(
                    "SocketTimeoutException",
                    ignoreCase = true
                ) == true -> "Request timed out. The server took too long to respond."

                e.message?.contains(
                    "UnknownHostException",
                    ignoreCase = true
                ) == true -> "Unable to reach the server. Please check the URL."

                e.message?.contains(
                    "SSL",
                    ignoreCase = true
                ) == true -> "Security certificate error. The site may not be secure."

                else -> "Network error: ${e.message}"
            }
            emit(Result.failure(Exception(errorMessage)))
        }
    }.flowOn(Dispatchers.Default)
    // reading and parsing a large page took the main thread, so fetches queued and the UI stuttered

    /**
     * Extracts metadata from HTML content
     * Uses multiple strategies: Open Graph, Twitter Cards, standard HTML meta tags, and fallback to title/content
     */
    private fun extractMetadata(html: String, url: String): LinkMetadata {
        val title = extractTitle(html)
        val description = extractDescription(html)
        val imageUrl = extractImageUrl(html)?.let { makeAbsoluteUrl(it.replace("&amp;", "&"), url) }
        DebugLog.d("Metadata") { "$url -> title=${title.isNotBlank()} image=$imageUrl" }
        val faviconUrl = extractFavicon(html, url)

        return LinkMetadata(
            url = url,
            title = title,
            description = description,
            imageUrl = imageUrl,
            faviconUrl = faviconUrl,
            siteName = extractSiteName(html)
        )
    }

    /**
     * Extracts title using Open Graph, Twitter Card, or fallback to HTML title
     */
    private fun extractTitle(html: String): String {
        // Try Open Graph title first
        val ogTitle = extractMetaContent(html, "property", "og:title")
        if (ogTitle.isNotBlank()) return ogTitle

        // Try Twitter Card title
        val twitterTitle = extractMetaContent(html, "name", "twitter:title")
        if (twitterTitle.isNotBlank()) return twitterTitle

        // Fallback to HTML title tag
        val titleTag = Regex(
            "<title[^>]*>(.*?)</title>",
            RegexOption.IGNORE_CASE
        ).find(html)?.groupValues?.get(1)?.trim()

        return titleTag?.substring(0, minOf(200, titleTag.length)) ?: ""
    }

    /**
     * Extracts description using Open Graph, Twitter Card, or meta description
     */
    private fun extractDescription(html: String): String {
        // Try Open Graph description first
        val ogDescription = extractMetaContent(html, "property", "og:description")
        if (ogDescription.isNotBlank()) return ogDescription

        // Try Twitter Card description
        val twitterDescription = extractMetaContent(html, "name", "twitter:description")
        if (twitterDescription.isNotBlank()) return twitterDescription

        // Fallback to standard meta description
        val metaDescription = extractMetaContent(html, "name", "description")
        if (metaDescription.isNotBlank()) return metaDescription

        // Last resort: extract first paragraph
        val firstParagraph =
            Regex("<p[^>]*>(.*?)</p>", RegexOption.IGNORE_CASE).find(html)?.groupValues?.get(1)
                ?.stripHtml()?.trim()

        return firstParagraph?.substring(0, minOf(300, firstParagraph.length)) ?: ""
    }

    /**
     * Extracts image URL using Open Graph, Twitter Card, or favicon
     */
    private fun extractImageUrl(html: String): String? {
        // Try Open Graph image first
        val ogImage = extractMetaContent(html, "property", "og:image")
        if (ogImage.isNotBlank()) return ogImage

        // Try Twitter Card image
        val twitterImage = extractMetaContent(html, "name", "twitter:image")
        if (twitterImage.isNotBlank()) return twitterImage

        // Try image_src link
        val imageSrc = extractLinkHref(html, "image_src")
        if (imageSrc.isNotBlank()) return imageSrc

        return null
    }

    /**
     * Extracts favicon URL
     */
    private fun extractFavicon(html: String, baseUrl: String): String? {
        // Try shortcut icon
        val shortcutIcon = extractLinkHref(html, "shortcut icon")
        if (shortcutIcon.isNotBlank()) return makeAbsoluteUrl(shortcutIcon, baseUrl)

        // Try icon
        val icon = extractLinkHref(html, "icon")
        if (icon.isNotBlank()) return makeAbsoluteUrl(icon, baseUrl)

        // Try apple-touch-icon
        val appleIcon = extractLinkHref(html, "apple-touch-icon")
        if (appleIcon.isNotBlank()) return makeAbsoluteUrl(appleIcon, baseUrl)

        return null
    }

    /**
     * Extracts site name using Open Graph or fallback
     */
    private fun extractSiteName(html: String): String? {
        val ogSiteName = extractMetaContent(html, "property", "og:site_name")
        if (ogSiteName.isNotBlank()) return ogSiteName

        val applicationName = extractMetaContent(html, "name", "application-name")
        if (applicationName.isNotBlank()) return applicationName

        return null
    }

    /**
     * Helper to extract meta tag content by attribute and value
     */
    private fun extractMetaContent(html: String, attribute: String, value: String): String =
        findTagAttribute(html, "meta", attribute, value, "content")

    /**
     * Helper to extract link href by rel attribute
     */
    private fun extractLinkHref(html: String, rel: String): String =
        findTagAttribute(html, "link", "rel", rel, "href")

    /**
     * Converts relative URLs to absolute URLs
     */
    /** Resolves [url] (absolute, "//host/..", "/path" or "path") against the page's [baseUrl]. */
    private fun makeAbsoluteUrl(url: String, baseUrl: String): String =
        runCatching { URLBuilder(baseUrl).takeFrom(url).buildString() }.getOrDefault(url)

    /**
     * Strips HTML tags from text
     */
    private fun String.stripHtml(): String {
        return this.replace(Regex("<[^>]+>"), "").trim()
    }

    /**
     * Validates URL format
     */
    private fun isValidUrl(url: String): Boolean {
        return try {
            val urlRegex = Regex("^https?://.+", RegexOption.IGNORE_CASE)
            urlRegex.matches(url) && url.length > 10
        } catch (e: Exception) {
            false
        }
    }
}
