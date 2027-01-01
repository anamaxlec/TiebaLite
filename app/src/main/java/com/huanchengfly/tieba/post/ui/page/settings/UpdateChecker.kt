package com.huanchengfly.tieba.post.ui.page.settings

import androidx.compose.runtime.Immutable
import com.huanchengfly.tieba.post.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

internal class UpdateHttpException(val code: Int) : Exception("HTTP $code")

internal class UpdateParseException : Exception()

@Immutable
data class UpdateRelease(
    val tagName: String,
    val name: String,
    val htmlUrl: String,
    val body: String?,
) {
    val versionName: String
        get() = tagName.trim().removePrefix("v").removePrefix("V")

    val displayName: String
        get() = name.takeIf { it.isNotBlank() } ?: versionName
}

sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data class UpToDate(val currentVersion: String) : UpdateCheckState
    data class UpdateAvailable(val release: UpdateRelease) : UpdateCheckState
    data class Failed(val message: String) : UpdateCheckState
}

/**
 * Pure helpers and GitHub Releases lookup for the About page "检查更新" entry.
 */
object UpdateChecker {

    const val RELEASES_LATEST_API =
        "https://api.github.com/repos/anamaxlec/TiebaLite/releases/latest"
    const val RELEASES_PAGE =
        "https://github.com/anamaxlec/TiebaLite/releases"
    const val TIMEOUT_MILLIS = 10_000L

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    /** Shared app-wide client for the About page release lookup (avoids rebuilding per visit). */
    internal val sharedHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)
            .readTimeout(TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)
            .build()
    }

    /**
     * Maps transport / HTTP / parse failures to user-facing Chinese copy instead of leaking raw
     * English exception messages or bare HTTP status codes.
     */
    internal fun failureMessage(error: Throwable): String = when (error) {
        is UpdateHttpException -> when (error.code) {
            403, 429 -> "请求过于频繁，请稍后再试"
            404 -> "未找到发布版本，请稍后再试"
            in 500..599 -> "服务器暂时不可用，请稍后重试"
            else -> "服务暂时不可用，请稍后重试"
        }
        is UpdateParseException -> "无法解析版本信息"
        is java.io.IOException -> "网络异常，请检查网络后重试"
        else -> "检查更新失败，请稍后重试"
    }

    /**
     * Parses the subset of the GitHub "latest release" payload we display.
     * Returns null when required fields (`tag_name`, `html_url`) are missing.
     */
    fun parseLatestRelease(jsonText: String): UpdateRelease? {
        val element = runCatching { json.parseToJsonElement(jsonText) }.getOrNull() as? JsonObject
            ?: return null
        val tagName = element.stringOrNull("tag_name")?.takeIf { it.isNotBlank() } ?: return null
        val htmlUrl = element.stringOrNull("html_url")?.takeIf { it.isNotBlank() } ?: return null
        return UpdateRelease(
            tagName = tagName,
            name = element.stringOrNull("name").orEmpty(),
            htmlUrl = htmlUrl,
            body = element.stringOrNull("body")?.trim()?.takeIf { it.isNotEmpty() },
        )
    }

    private fun JsonObject.stringOrNull(key: String): String? =
        (get(key) as? JsonPrimitive)?.contentOrNull

    /**
     * Compares two version names such as `v1.0.4`, `1.0.3`, `1.1.0-beta`.
     * Returns a positive value when [a] is newer than [b].
     */
    fun compareVersionNames(a: String, b: String): Int {
        val parsedA = parseVersion(a)
        val parsedB = parseVersion(b)
        val maxSegments = maxOf(parsedA.numbers.size, parsedB.numbers.size)
        for (index in 0 until maxSegments) {
            val left = parsedA.numbers.getOrElse(index) { 0 }
            val right = parsedB.numbers.getOrElse(index) { 0 }
            if (left != right) return left.compareTo(right)
        }
        return when {
            parsedA.preRelease == parsedB.preRelease -> 0
            parsedA.preRelease == null -> 1
            parsedB.preRelease == null -> -1
            else -> comparePreRelease(parsedA.preRelease, parsedB.preRelease)
        }
    }

    fun isNewerVersion(current: String, latest: String): Boolean =
        compareVersionNames(latest, current) > 0

    fun resolveState(currentVersion: String, latestRelease: UpdateRelease): UpdateCheckState =
        if (isNewerVersion(currentVersion, latestRelease.tagName)) {
            UpdateCheckState.UpdateAvailable(latestRelease)
        } else {
            UpdateCheckState.UpToDate(currentVersion)
        }

    private data class ParsedVersion(val numbers: List<Int>, val preRelease: String?)

    private fun parseVersion(raw: String): ParsedVersion {
        val trimmed = raw.trim().removePrefix("v").removePrefix("V")
        val main = trimmed.substringBefore('-').substringBefore('+')
        val preRelease = trimmed.substringAfter('-', "")
            .substringBefore('+')
            .takeIf { it.isNotEmpty() }
        val numbers = main.split('.').mapNotNull { it.trim().toIntOrNull() }
        return ParsedVersion(numbers, preRelease)
    }

    private fun comparePreRelease(a: String, b: String): Int {
        val left = a.split('.')
        val right = b.split('.')
        val max = maxOf(left.size, right.size)
        for (index in 0 until max) {
            val l = left.getOrNull(index) ?: return -1
            val r = right.getOrNull(index) ?: return 1
            val lNum = l.toIntOrNull()
            val rNum = r.toIntOrNull()
            val cmp = when {
                lNum != null && rNum != null -> lNum.compareTo(rNum)
                lNum != null -> -1
                rNum != null -> 1
                else -> l.compareTo(r)
            }
            if (cmp != 0) return cmp
        }
        return 0
    }
}

class GitHubUpdateClient(
    private val httpClient: OkHttpClient = UpdateChecker.sharedHttpClient,
) {
    suspend fun checkLatest(currentVersion: String): UpdateCheckState = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(UpdateChecker.RELEASES_LATEST_API)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "TiebaLite/${BuildConfig.VERSION_NAME}")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw UpdateHttpException(response.code)
                val text = response.body.string()
                val release = UpdateChecker.parseLatestRelease(text) ?: throw UpdateParseException()
                UpdateChecker.resolveState(currentVersion, release)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            UpdateCheckState.Failed(UpdateChecker.failureMessage(t))
        }
    }
}
