package com.anasgdxj.princekeyboard.services

import com.anasgdxj.princekeyboard.data.PublishedRelease
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URL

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

    private data class ParsedVersion(
        val core: List<Long>,
        val preRelease: List<String>?,
    )

    private fun parseVersion(value: String): ParsedVersion? {
        var normalized = value.trim()
        if (normalized.startsWith("v", ignoreCase = true)) {
            normalized = normalized.drop(1)
        }
        if (normalized.isEmpty() || normalized.count { it == '+' } > 1) return null

        val buildSeparator = normalized.indexOf('+')
        val withoutBuild = if (buildSeparator >= 0) normalized.substring(0, buildSeparator) else normalized
        if (buildSeparator >= 0) {
            val build = normalized.substring(buildSeparator + 1)
            if (!isValidIdentifiers(build, allowNumericLeadingZero = true)) return null
        }

        val preSeparator = withoutBuild.indexOf('-')
        val coreText = if (preSeparator >= 0) withoutBuild.substring(0, preSeparator) else withoutBuild
        val preRelease = if (preSeparator >= 0) {
            val valueAfterDash = withoutBuild.substring(preSeparator + 1)
            if (!isValidIdentifiers(valueAfterDash, allowNumericLeadingZero = false)) return null
            valueAfterDash.split('.')
        } else {
            null
        }

        val coreTokens = coreText.split('.')
        if (coreTokens.size !in 1..3) return null
        val core = coreTokens.map { token ->
            if (token.isEmpty() || token.any { !it.isDigit() }) return null
            if (token.length > 1 && token.startsWith('0')) return null
            token.toLongOrNull() ?: return null
        }
        return ParsedVersion(core = core, preRelease = preRelease)
    }

    private fun isValidIdentifiers(value: String, allowNumericLeadingZero: Boolean): Boolean {
        if (value.isEmpty()) return false
        val identifiers = value.split('.')
        return identifiers.all { identifier ->
            identifier.isNotEmpty() &&
                identifier.all { it.isLetterOrDigit() || it == '-' } &&
                (allowNumericLeadingZero || !identifier.all(Char::isDigit) ||
                    identifier == "0" || !identifier.startsWith('0'))
        }
    }

    private fun comparePreRelease(left: List<String>?, right: List<String>?): Int {
        if (left == null && right == null) return 0
        if (left == null) return 1
        if (right == null) return -1

        val length = minOf(left.size, right.size)
        for (index in 0 until length) {
            val leftIdentifier = left[index]
            val rightIdentifier = right[index]
            val leftNumeric = leftIdentifier.all(Char::isDigit)
            val rightNumeric = rightIdentifier.all(Char::isDigit)

            val result = when {
                leftNumeric && rightNumeric -> {
                    when {
                        leftIdentifier.length < rightIdentifier.length -> -1
                        leftIdentifier.length > rightIdentifier.length -> 1
                        else -> leftIdentifier.compareTo(rightIdentifier)
                    }
                }
                leftNumeric -> -1
                rightNumeric -> 1
                else -> leftIdentifier.compareTo(rightIdentifier)
            }
            if (result != 0) return result.coerceIn(-1, 1)
        }

        return left.size.compareTo(right.size).coerceIn(-1, 1)
    }

    /**
     * Compares release tags using SemVer precedence. A stable version sorts after
     * its prereleases (for example 1.2.0-beta.2 < 1.2.0). Invalid tags return 0.
     */
    fun compareReleaseVersions(remote: String, installed: String): Int {
        val remoteVersion = parseVersion(remote) ?: return 0
        val installedVersion = parseVersion(installed) ?: return 0

        for (index in 0 until 3) {
            val left = remoteVersion.core.getOrElse(index) { 0L }
            val right = installedVersion.core.getOrElse(index) { 0L }
            if (left < right) return -1
            if (left > right) return 1
        }
        return comparePreRelease(remoteVersion.preRelease, installedVersion.preRelease)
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
