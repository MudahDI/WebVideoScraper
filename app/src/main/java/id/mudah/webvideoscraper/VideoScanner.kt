package id.mudah.webvideoscraper

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.net.URI
import java.util.concurrent.TimeUnit

object VideoScanner {
    private val client = OkHttpClient.Builder()
        .followRedirects(true)
        .callTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun scan(input: String): List<VideoCandidate> = withContext(Dispatchers.IO) {
        val page = normalize(input)
        val request = Request.Builder().url(page).header("User-Agent", "Mozilla/5.0 WebVideoScraper/0.1").build()
        client.newCall(request).execute().use { response ->
            require(response.isSuccessful) { "HTTP ${response.code}" }
            val html = response.body?.string().orEmpty()
            val doc = Jsoup.parse(html, response.request.url.toString())
            val found = linkedMapOf<String, VideoCandidate>()
            fun add(raw: String?, label: String = "Video") {
                if (raw.isNullOrBlank()) return
                val resolved = runCatching { response.request.url.resolve(raw)?.toString() }.getOrNull() ?: return
                val uri = runCatching { URI(resolved) }.getOrNull() ?: return
                if (uri.scheme !in listOf("http", "https")) return
                val path = uri.path.orEmpty().lowercase()
                val type = when {
                    path.endsWith(".m3u8") -> "HLS"
                    path.endsWith(".mpd") -> "DASH"
                    path.endsWith(".mp4") -> "MP4"
                    path.endsWith(".webm") -> "WebM"
                    else -> "Media"
                }
                if (type != "Media") found.putIfAbsent(resolved, VideoCandidate(resolved, label, type))
            }
            doc.select("video[src], video source[src], source[src]").forEach {
                add(it.attr("abs:src"), it.parent()?.attr("title")?.ifBlank { "HTML5 video" } ?: "HTML5 video")
            }
            doc.select("meta[property=og:video], meta[property=og:video:url], meta[name=twitter:player:stream]").forEach {
                add(it.attr("content"), "Page video")
            }
            Regex("""https?://[^\s"'<>\\]+?\.(?:m3u8|mpd|mp4|webm)(?:\?[^\s"'<>\\]*)?""", RegexOption.IGNORE_CASE)
                .findAll(html).forEach { add(it.value, "Page source") }
            found.values.toList()
        }
    }

    private fun normalize(value: String): String {
        val candidate = value.trim().let { if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it" }
        val uri = URI(candidate)
        require(uri.scheme in listOf("http", "https") && !uri.host.isNullOrBlank()) { "URL tidak valid" }
        return uri.toString()
    }
}
