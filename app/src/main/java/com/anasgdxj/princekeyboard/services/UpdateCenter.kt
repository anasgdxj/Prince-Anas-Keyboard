package com.anasgdxj.princekeyboard.services

import com.anasgdxj.princekeyboard.data.PublishedRelease
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URL
import kotlin.math.max

object UpdateCenter {
    private const val RELEASE_API =
        "https://api.github.com/repos/anasgdxj/Prince-Anas-Keyboard/releases/latest"

    private fun isTrustedReleaseUrl(value: String): Boolean {
        return try {
            val uri = URI(value)
            val host = uri.host?.lowercase() ?: return false
            val path = uri.path ?: return false
            uri.scheme.equals("https", ignoreCase = true) &&
                (host == "github.com" || host == "www.github.com") &&
                path.startsWith("/anasgdxj/Prince-Anas-Keyboard/releases/")
        } catch (_: Exception) {
            false
        }
    }

    private fun isTrustedApkUrl(value: String): Boolean {
        return try {
            val uri = URI(value)
            val host = uri.host?.lowercase() ?: return false
            val path = uri.path ?: return false
            uri.scheme.equals("https", ignoreCase = true) &&
                host == "github.com" &&
                path.startsWith("/anasgdxj/Prince-Anas-Keyboard/releases/download/")
        } catch (_: Exception) {
            false
        }
    }

    fun compareReleaseVersions(remote: String, installed: String): Int {
        fun parts(value: String): List<Int> {
            val cleaned = value.trimStart('v', 'V')
            return Regex("[0-9]+")
                .findAll(cleaned)
                .take(8)
                .mapNotNull { it.value.toIntOrNull() }
                .toList()
        }

        val remoteParts = parts(remote)
        val installedParts = parts(installed)
        if (remoteParts.isEmpty() || installedParts.isEmpty()) return 0

        val length = max(remoteParts.size, installedParts.size)
        for (index in 0 until length) {
            val left = remoteParts.getOrElse(index) { 0 }
            val right = installedParts.getOrElse(index) { 0 }
            if (left != right) return if (left < right) -1 else 1
        }
        return 0
    }

    suspend fun fetchLatestRelease(): PublishedRelease? = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                setRequestProperty("User-Agent", "Prince-Anas-Keyboard-Android")
            }

            val code = connection.responseCode
            if (code == 404) return@withContext null
            if (code !in 200..299) {
                throw when (code) {
                    403 -> IllegalStateException("وصل طلب التحقق إلى حد GitHub المؤقت. حاول لاحقاً.")
                    503 -> IllegalStateException("خدمة GitHub غير متاحة حالياً.")
                    else -> IllegalStateException("تعذر التحقق من التحديثات. رمز الخادم: $code")
                }
            }

            val bodyText = connection.inputStream.bufferedReader().use { it.readText() }
            val root = JSONObject(bodyText)
            val tag = root.optString("tag_name", "").trim()
            val pageUrl = root.optString("html_url", "").trim()

            if (tag.isEmpty() || !isTrustedReleaseUrl(pageUrl)) {
                throw IllegalStateException("بيانات الإصدار المنشور غير مكتملة أو غير موثوقة.")
            }

            var apkAssetName: String? = null
            var apkAssetSize: Long? = null
            var apkAssetUrl: String? = null

            val assets = root.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    val size = asset.optLong("size", 0L)
                    if (name.lowercase().endsWith(".apk") && size > 0L) {
                        apkAssetName = name
                        apkAssetSize = size
                        val url = asset.optString("browser_download_url", "").trim()
                        if (isTrustedApkUrl(url)) {
                            apkAssetUrl = url
                        }
                        break
                    }
                }
            }

            val summary = root.optString("body", "")
                .replace(Regex("[\r\t]"), " ")
                .trim()
                .take(700)

            PublishedRelease(
                tagName = tag,
                title = root.optString("name", "").trim().ifEmpty { tag },
                pageUrl = pageUrl,
                publishedAt = root.optString("published_at", ""),
                summary = summary,
                apkAssetName = apkAssetName,
                apkAssetSize = apkAssetSize,
                apkAssetUrl = apkAssetUrl,
            )
        } catch (_: SocketTimeoutException) {
            throw IllegalStateException("انتهت مهلة الاتصال بخدمة GitHub.")
        } catch (e: IllegalStateException) {
            throw e
        } catch (_: Exception) {
            throw IllegalStateException("تعذر فحص التحديثات.")
        } finally {
            connection?.disconnect()
        }
    }
}
