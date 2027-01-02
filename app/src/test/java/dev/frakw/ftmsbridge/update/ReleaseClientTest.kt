package dev.frakw.ftmsbridge.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ReleaseClientTest {
    @Test
    fun `parses stable release and exact assets`() {
        val release = parseRelease(releaseJson())
        assertEquals("v1.2.3", release.tag)
        assertEquals(1_002_003L, release.versionCode)
        assertEquals("ftms-bridge-v1.2.3.apk", release.apkName)
        assertEquals(
            "https://github.com/Mahagon/ftsm-indoorbike-googlefit-bridge/releases/download/v1.2.3/ftms-bridge-v1.2.3.apk",
            release.apkUrl,
        )
    }

    @Test
    fun `rejects malformed versions and missing assets`() {
        assertThrows(UpdateException::class.java) { versionCode("1.2.3") }
        assertThrows(UpdateException::class.java) { versionCode("v1.1000.0") }
        assertThrows(UpdateException::class.java) { parseRelease(releaseJson().replace(".apk.sha256", ".txt")) }
        assertThrows(UpdateException::class.java) { parseRelease(releaseJson().replace("https://github.com", "http://github.com")) }
        assertThrows(UpdateException::class.java) { requireTrustedReleaseUrl("https://example.test/update") }
        requireTrustedReleaseUrl(GithubReleaseClient.LATEST_RELEASE_URL)
    }

    @Test
    fun `accepts releases after the repository was renamed`() {
        val renamed = parseRelease(releaseJson().replace("ftsm-indoorbike-googlefit-bridge", "new-name"))
        assertEquals("https://github.com/Mahagon/new-name/releases/download/v1.2.3/ftms-bridge-v1.2.3.apk", renamed.apkUrl)
    }

    @Test
    fun `rejects assets outside the releases of the owner`() {
        for (path in listOf(
            "Someone/ftsm-indoorbike-googlefit-bridge/releases/download",
            "Mahagon/../Someone/releases/download",
            "Mahagon/%2e%2e/Someone/releases/download",
            "Mahagon/new-name/raw/main",
            "Mahagon/new-name/releases/download/../../../../Someone/app/releases/download",
        )) {
            val json = releaseJson().replace("Mahagon/ftsm-indoorbike-googlefit-bridge/releases/download", path)
            assertThrows(path, UpdateException::class.java) { parseRelease(json) }
        }
    }

    @Test
    fun `parses checksum and verifies named file`() {
        val hash = "a".repeat(64)
        assertEquals(hash, parseChecksum("$hash  ftms-bridge-v1.2.3.apk\n", "ftms-bridge-v1.2.3.apk"))
        assertThrows(UpdateException::class.java) { parseChecksum("$hash  other.apk", "ftms-bridge-v1.2.3.apk") }
    }

    @Test
    fun `calculates file sha256`() {
        val file = File.createTempFile("updater", ".apk").apply { writeText("abc") }
        try {
            assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", sha256(file))
        } finally {
            file.delete()
        }
    }

    @Test
    fun `every start of the app checks for updates`() {
        val now = UpdatePreferences.CHECK_INTERVAL
        assertTrue(shouldAutomaticCheck(debug = false, UpdateStatus.IDLE, lastCheck = now - 1, now = now, starting = true))
        assertFalse(shouldAutomaticCheck(debug = true, UpdateStatus.IDLE, lastCheck = 0, now = now, starting = true))
        assertFalse(shouldAutomaticCheck(debug = false, UpdateStatus.DOWNLOADING, lastCheck = 0, now = now, starting = true))
    }

    @Test
    fun `an app that stays open checks once a day`() {
        val day = UpdatePreferences.CHECK_INTERVAL
        assertTrue(shouldAutomaticCheck(debug = false, UpdateStatus.IDLE, lastCheck = day, now = day * 2, starting = false))
        assertFalse(shouldAutomaticCheck(debug = false, UpdateStatus.IDLE, lastCheck = day, now = day * 2 - 1, starting = false))
        assertFalse(shouldAutomaticCheck(debug = true, UpdateStatus.IDLE, lastCheck = 0, now = day, starting = false))
        assertFalse(shouldAutomaticCheck(debug = false, UpdateStatus.READY, lastCheck = 0, now = day, starting = false))
    }

    @Test
    fun `lists every version after the installed one, newest first`() {
        val json = releasesJson("v0.9.0", "v0.10.1", "v0.11.0", "v0.10.0", "nightly", "v0.12.0")
        assertEquals(listOf("v0.11.0", "v0.10.1"), parseChanges(json, versionCode("v0.10.0"), versionCode("v0.11.0")).map { it.tag })
    }

    @Test
    fun `leaves out drafts and prereleases`() {
        val json = """[{"tag_name": "v1.2.0", "draft": true}, {"tag_name": "v1.1.0", "prerelease": true}, {"tag_name": "v1.0.0", "body": "- A"}]"""
        assertEquals(listOf(VersionNotes("v1.0.0", "- A")), parseChanges(json, 0, versionCode("v1.2.0")))
    }

    @Test
    fun `an update keeps its own notes when the list is missing or outdated`() {
        val release = parseRelease(releaseJson())
        assertEquals(listOf(VersionNotes("v1.2.3", "Changes")), release.changes)
        for (answer in listOf({ throw UpdateException("offline") }, { "no json" }, { releasesJson("v1.2.2") })) {
            assertEquals(release, client(answer).withChangesSince(0, release))
        }
        val complete = client { releasesJson("v1.2.3", "v1.2.2", "v1.2.1") }.withChangesSince(versionCode("v1.2.1"), release)
        assertEquals(listOf("v1.2.3", "v1.2.2"), complete.changes.map { it.tag })
    }

    private fun client(answer: () -> String) = object : ReleaseClient {
        override fun latest() = error("not needed")

        override fun text(url: String): String {
            requireTrustedReleaseUrl(url)
            return answer()
        }
    }

    private fun releasesJson(vararg tags: String) = tags.joinToString(",", "[", "]") { """{"tag_name": "$it", "body": "- Changes of $it"}""" }

    private fun releaseJson() = """
        {
          "tag_name": "v1.2.3",
          "name": "v1.2.3",
          "body": "Changes",
          "draft": false,
          "prerelease": false,
          "assets": [
            {"name": "ftms-bridge-v1.2.3.apk", "browser_download_url": "https://github.com/Mahagon/ftsm-indoorbike-googlefit-bridge/releases/download/v1.2.3/ftms-bridge-v1.2.3.apk"},
            {"name": "ftms-bridge-v1.2.3.apk.sha256", "browser_download_url": "https://github.com/Mahagon/ftsm-indoorbike-googlefit-bridge/releases/download/v1.2.3/ftms-bridge-v1.2.3.apk.sha256"}
          ]
        }
    """.trimIndent()
}
