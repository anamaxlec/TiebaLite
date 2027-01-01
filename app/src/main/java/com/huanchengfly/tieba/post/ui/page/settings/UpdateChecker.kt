package com.huanchengfly.tieba.post.ui.page.settings

import androidx.compose.runtime.Immutable
import com.huanchengfly.tieba.post.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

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
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(UpdateChecker.TIMEOUT_MILLIS, java.util.concurrent.TimeUnit.MILLISECONDS)
        .readTimeout(UpdateChecker.TIMEOUT_MILLIS, java.util.concurrent.TimeUnit.MILLISECONDS)
        .build(),
) {
    suspend fun checkLatest(currentVersion: String): UpdateCheckState = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(UpdateChecker.RELEASES_LATEST_API)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "TiebaLite/${BuildConfig.VERSION_NAME}")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) error("HTTP ${response.code}")
                val text = response.body?.string().orEmpty()
                UpdateChecker.parseLatestRelease(text) ?: error("无法解析版本信息")
            }
        }.fold(
            onSuccess = { release -> UpdateChecker.resolveState(currentVersion, release) },
            onFailure = { error ->
                UpdateCheckState.Failed(error.message ?: error.javaClass.simpleName)
            },
        )
    }
}
