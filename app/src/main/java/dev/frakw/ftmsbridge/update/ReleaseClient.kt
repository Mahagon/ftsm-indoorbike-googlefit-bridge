package dev.frakw.ftmsbridge.update

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

data class ReleaseInfo(
    val tag: String,
    val versionCode: Long,
    val title: String,
    val changes: List<VersionNotes>,
    val apkName: String,
    val apkUrl: String,
    val checksumUrl: String,
)

/** The release notes of one version as written on GitHub. */
data class VersionNotes(val tag: String, val text: String)

interface ReleaseClient {
    fun latest(): ReleaseInfo

    fun text(url: String): String
}

class GithubReleaseClient : ReleaseClient {
    override fun latest(): ReleaseInfo = parseRelease(text(LATEST_RELEASE_URL))

    override fun text(url: String): String {
        requireTrustedReleaseUrl(url)
        val connection = URL(url).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("User-Agent", "ftms-bridge-android-updater")
            val status = connection.responseCode
            if (status !in 200..299) throw UpdateException("GitHub returned HTTP $status")
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        /** Names the repository by its number, which stays the same when it is renamed. */
        const val LATEST_RELEASE_URL = "https://api.github.com/repositories/1338635073/releases/latest"
        const val RELEASES_URL = "https://api.github.com/repositories/1338635073/releases?per_page=100"
    }
}

/**
 * Adds the notes of all versions after the [installed] one, newest first. They are only for reading, so the update goes
 * ahead with the notes of the latest version if the list cannot be loaded.
 */
internal fun ReleaseClient.withChangesSince(installed: Long, release: ReleaseInfo): ReleaseInfo = try {
    val changes = parseChanges(text(GithubReleaseClient.RELEASES_URL), installed, release.versionCode)
    if (changes.any { it.tag == release.tag }) release.copy(changes = changes) else release
} catch (_: Exception) {
    release
}

internal fun parseChanges(json: String, installed: Long, latest: Long): List<VersionNotes> {
    val releases = JSONArray(json)
    return (0 until releases.length())
        .map { releases.getJSONObject(it) }
        .filterNot { it.optBoolean("draft") || it.optBoolean("prerelease") }
        .mapNotNull { release ->
            val tag = release.getString("tag_name")
            val version = versionCodeOrNull(tag)
            if (version != null && version > installed && version <= latest) version to VersionNotes(tag, release.optString("body")) else null
        }
        .sortedByDescending { it.first }
        .map { it.second }
}

internal fun parseRelease(json: String): ReleaseInfo {
    val value = JSONObject(json)
    if (value.optBoolean("draft") || value.optBoolean("prerelease")) {
        throw UpdateException("The latest release is not a stable release")
    }
    val tag = value.getString("tag_name")
    val versionCode = versionCode(tag)
    val apkName = "ftms-bridge-$tag.apk"
    val checksumName = "$apkName.sha256"
    val assets = value.getJSONArray("assets")
    val matching = (0 until assets.length()).map { assets.getJSONObject(it) }
    val apks = matching.filter { it.getString("name") == apkName }
    val checksums = matching.filter { it.getString("name") == checksumName }
    if (apks.size != 1 || checksums.size != 1) throw UpdateException("Release assets are missing or ambiguous")
    val apkUrl = apks.single().getString("browser_download_url")
    val checksumUrl = checksums.single().getString("browser_download_url")
    requireTrustedReleaseAssetUrl(apkUrl)
    requireTrustedReleaseAssetUrl(checksumUrl)
    return ReleaseInfo(
        tag = tag,
        versionCode = versionCode,
        title = value.optString("name").ifBlank { tag },
        changes = listOf(VersionNotes(tag, value.optString("body"))),
        apkName = apkName,
        apkUrl = apkUrl,
        checksumUrl = checksumUrl,
    )
}

internal fun requireTrustedReleaseUrl(value: String) {
    val uri = trustedHttpsUri(value)
    if (uri.host !in TRUSTED_GITHUB_HOSTS) throw UpdateException("Update URL uses an untrusted host")
}

private fun requireTrustedReleaseAssetUrl(value: String) {
    val uri = trustedHttpsUri(value)
    if (uri.host != "github.com" || !RELEASE_ASSET_PATH.matches(uri.rawPath)) {
        throw UpdateException("Release asset URL is outside the project releases")
    }
}

private fun trustedHttpsUri(value: String): URI {
    val uri = try {
        URI(value)
    } catch (_: Exception) {
        throw UpdateException("Update URL is malformed")
    }
    if (uri.scheme != "https" || uri.host == null || uri.userInfo != null || uri.fragment != null) {
        throw UpdateException("Update URL must use trusted HTTPS")
    }
    return uri
}

private val TRUSTED_GITHUB_HOSTS = setOf(
    "api.github.com",
    "github.com",
    "objects.githubusercontent.com",
    "release-assets.githubusercontent.com",
)

/** Any repository of the owner, so that installed apps still update after it is renamed. The signature decides in the end. */
private val RELEASE_ASSET_PATH = Regex("/Mahagon/[A-Za-z0-9_-][A-Za-z0-9._-]*/releases/download/v[0-9.]+/[A-Za-z0-9][A-Za-z0-9._-]*")

internal fun versionCode(tag: String): Long {
    val match = Regex("^v(\\d+)\\.(\\d+)\\.(\\d+)$").matchEntire(tag)
        ?: throw UpdateException("Unsupported release tag: $tag")
    val (major, minor, patch) = match.destructured.toList().map(String::toLong)
    if (major > 2_100 || minor > 999 || patch > 999) throw UpdateException("Release version is outside Android limits")
    return major * 1_000_000 + minor * 1_000 + patch
}

private fun versionCodeOrNull(tag: String): Long? = try {
    versionCode(tag)
} catch (_: UpdateException) {
    null
}

class UpdateException(message: String) : Exception(message)
