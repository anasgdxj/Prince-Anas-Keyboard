package com.anasgdxj.princekeyboard.update

import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

data class PublishedRelease(
    val tagName: String,
    val title: String,
    val pageUrl: String,
    val publishedAt: String,
    val summary: String,
    val apkAssetName: String?,
    val apkAssetSize: Long?,
    val apkAssetUrl: String?
)

class UpdateCenterRepository {
    companion object {
        private const val RELEASE_API =
            "https://api.github.com/repos/anasgdxj/Prince-Anas-Keyboard/releases/latest"
        private const val MAX_RESPONSE_BYTES = 512 * 1024
    }

    fun fetchLatestRelease(): PublishedRelease? {
        val connection = (URL(RELEASE_API).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10000
            readTimeout = 10000
            instanceFollowRedirects = false
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Prince-Anas-Keyboard-Android")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        }

        try {
            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_NOT_FOUND) return null
            if (responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException(
                    when (responseCode) {
                        HttpURLConnection.HTTP_FORBIDDEN ->
                            "وصل طلب التحقق إلى حد GitHub المؤقت. حاول لاحقاً."
                        HttpURLConnection.HTTP_UNAVAILABLE ->
                            "خدمة GitHub غير متاحة حالياً."
                        else -> "تعذر التحقق من التحديثات. رمز الخادم: " + responseCode
                    }
                )
            }

            val payload = connection.inputStream.use { readLimited(it) }
            val root = JSONObject(payload)
            val tag = root.optString("tag_name", "").trim()
            val pageUrl = root.optString("html_url", "").trim()
            if (tag.isEmpty() || !isTrustedReleaseUrl(pageUrl)) {
                throw IOException("بيانات الإصدار المنشور غير مكتملة أو غير موثوقة.")
            }

            var apkAssetName: String? = null
            var apkAssetSize: Long? = null
            var apkAssetUrl: String? = null
            val assets = root.optJSONArray("assets")
            if (assets != null) {
                for (index in 0 until assets.length()) {
                    val asset = assets.optJSONObject(index) ?: continue
                    val name = asset.optString("name", "")
                    val size = asset.optLong("size", 0L)
                    if (name.endsWith(".apk", ignoreCase = true) && size > 0L) {
                        apkAssetName = name
                        apkAssetSize = size
                        val assetUrl = asset.optString("browser_download_url", "").trim()
                        if (isTrustedApkUrl(assetUrl)) apkAssetUrl = assetUrl
                        break
                    }
                }
            }

            return PublishedRelease(
                tagName = tag,
                title = root.optString("name", "").ifBlank { tag },
                pageUrl = pageUrl,
                publishedAt = root.optString("published_at", ""),
                summary = root.optString("body", "")
                    .replace(Regex("[\\r\\t]"), " ")
                    .trim()
                    .take(700),
                apkAssetName = apkAssetName,
                apkAssetSize = apkAssetSize,
                apkAssetUrl = apkAssetUrl
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun isTrustedReleaseUrl(value: String): Boolean = runCatching {
        val uri = URI(value)
        uri.scheme == "https" &&
            (uri.host == "github.com" || uri.host == "www.github.com") &&
            uri.path.startsWith("/anasgdxj/Prince-Anas-Keyboard/releases/")
    }.getOrDefault(false)

    private fun isTrustedApkUrl(value: String): Boolean = runCatching {
        val uri = URI(value)
        uri.scheme == "https" &&
            uri.host == "github.com" &&
            uri.path.startsWith("/anasgdxj/Prince-Anas-Keyboard/releases/download/")
    }.getOrDefault(false)

    private fun readLimited(input: java.io.InputStream): String {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            if (total > MAX_RESPONSE_BYTES) {
                throw IOException("استجابة تحديثات GitHub تجاوزت الحجم المسموح.")
            }
            output.write(buffer, 0, count)
        }
        return output.toByteArray().toString(Charsets.UTF_8)
    }
}
