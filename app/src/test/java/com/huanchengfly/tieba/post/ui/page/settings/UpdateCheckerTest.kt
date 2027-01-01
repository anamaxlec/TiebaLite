package com.huanchengfly.tieba.post.ui.page.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    @Test
    fun parseLatestReleaseExtractsRequiredAndOptionalFields() {
        val json = """
            {
              "tag_name": "v1.0.4",
              "name": "TiebaLite v1.0.4",
              "html_url": "https://github.com/anamaxlec/TiebaLite/releases/tag/v1.0.4",
              "body": "  - 智能追更态\n- 长按快捷操作  ",
              "assets": [{"name": "app.apk"}]
            }
        """.trimIndent()
        val release = UpdateChecker.parseLatestRelease(json)
        assertNotNull(release)
        assertEquals("v1.0.4", release!!.tagName)
        assertEquals("1.0.4", release.versionName)
        assertEquals("TiebaLite v1.0.4", release.name)
        assertEquals("https://github.com/anamaxlec/TiebaLite/releases/tag/v1.0.4", release.htmlUrl)
        assertEquals("- 智能追更态\n- 长按快捷操作", release.body)
    }

    @Test
    fun parseLatestReleaseUsesVersionNameWhenNameBlankAndBodyNullWhenEmpty() {
        val release = UpdateChecker.parseLatestRelease(
            """{"tag_name":"1.2.0","name":"","html_url":"https://x/release","body":"   "}"""
        )
        assertNotNull(release)
        assertEquals("1.2.0", release!!.versionName)
        assertEquals("1.2.0", release.displayName)
        assertNull(release.body)
    }

    @Test
    fun parseLatestReleaseRejectsMalformedOrIncompletePayloads() {
        assertNull(UpdateChecker.parseLatestRelease("not json"))
        assertNull(UpdateChecker.parseLatestRelease("{}"))
        assertNull(UpdateChecker.parseLatestRelease("""{"tag_name":"v1.0.4"}"""))
        assertNull(UpdateChecker.parseLatestRelease("""{"tag_name":"","html_url":"x"}"""))
        assertNull(UpdateChecker.parseLatestRelease("""{"tag_name":"v1.0.4","html_url":""}"""))
        assertNull(UpdateChecker.parseLatestRelease("[]"))
    }

    @Test
    fun compareVersionNamesHandlesLeadingVAndNumericSegments() {
        assertEquals(0, UpdateChecker.compareVersionNames("1.0.4", "v1.0.4"))
        assertEquals(0, UpdateChecker.compareVersionNames("V1.0.4", "1.0.4"))
        assertEquals(0, UpdateChecker.compareVersionNames("1.0", "1.0.0"))
        assertTrue(UpdateChecker.compareVersionNames("1.0.10", "1.0.9") > 0)
        assertTrue(UpdateChecker.compareVersionNames("1.0.3", "1.0.4") < 0)
        assertTrue(UpdateChecker.compareVersionNames("2.0.0", "1.9.9") > 0)
        assertEquals(1, UpdateChecker.compareVersionNames("1.0.4", "1.0.4-beta"))
        assertEquals(-1, UpdateChecker.compareVersionNames("1.0.4-alpha", "1.0.4"))
        assertTrue(UpdateChecker.compareVersionNames("1.0.4-beta.2", "1.0.4-beta.1") > 0)
    }

    @Test
    fun newerVersionDetectionAndStateResolution() {
        assertTrue(UpdateChecker.isNewerVersion("1.0.3", "v1.0.4"))
        assertFalse(UpdateChecker.isNewerVersion("1.0.4", "v1.0.4"))
        assertFalse(UpdateChecker.isNewerVersion("1.0.4", "v1.0.3"))

        val release = UpdateRelease(
            tagName = "v1.0.4",
            name = "1.0.4",
            htmlUrl = "https://example/release",
            body = "notes",
        )
        val available = UpdateChecker.resolveState("1.0.3", release)
        assertTrue(available is UpdateCheckState.UpdateAvailable)
        assertEquals(release, (available as UpdateCheckState.UpdateAvailable).release)

        val upToDate = UpdateChecker.resolveState("1.0.4", release)
        assertTrue(upToDate is UpdateCheckState.UpToDate)
        assertEquals("1.0.4", (upToDate as UpdateCheckState.UpToDate).currentVersion)
    }

    @Test
    fun failureMessageMapsHttpParseAndIoErrorsToFriendlyChinese() {
        assertEquals("请求过于频繁，请稍后再试", UpdateChecker.failureMessage(UpdateHttpException(403)))
        assertEquals("请求过于频繁，请稍后再试", UpdateChecker.failureMessage(UpdateHttpException(429)))
        assertEquals("未找到发布版本，请稍后再试", UpdateChecker.failureMessage(UpdateHttpException(404)))
        assertEquals("服务器暂时不可用，请稍后重试", UpdateChecker.failureMessage(UpdateHttpException(503)))
        assertEquals("服务暂时不可用，请稍后重试", UpdateChecker.failureMessage(UpdateHttpException(400)))
        assertEquals("无法解析版本信息", UpdateChecker.failureMessage(UpdateParseException()))
        assertEquals("网络异常，请检查网络后重试", UpdateChecker.failureMessage(java.io.IOException("timeout")))
        assertEquals("检查更新失败，请稍后重试", UpdateChecker.failureMessage(IllegalStateException("boom")))
    }

    @Test
    fun sharedHttpClientIsReusedAcrossClients() {
        assertEquals(UpdateChecker.sharedHttpClient, UpdateChecker.sharedHttpClient)
    }
}
