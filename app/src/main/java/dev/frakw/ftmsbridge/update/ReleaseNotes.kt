package dev.frakw.ftmsbridge.update

/**
 * The points of the release notes in the language of the app, or in English if there is no translation.
 *
 * `.github/scripts/release_notes.py` writes the notes: English points first, then the German ones in a section that GitHub
 * shows folded.
 */
internal fun releaseNotePoints(notes: String, language: String): List<String> {
    val translation = if (language == "de") GERMAN_SECTION.find(notes)?.groupValues?.get(1)?.let(::points).orEmpty() else emptyList()
    return translation.ifEmpty { points(notes.substringBefore("<details>")) }
}

private fun points(text: String): List<String> = text.lines().mapNotNull { line -> POINT.matchEntire(line.trim())?.groupValues?.get(1) }

private val GERMAN_SECTION = Regex("<summary>Deutsch</summary>(.*?)</details>", RegexOption.DOT_MATCHES_ALL)
private val POINT = Regex("[-*] +(.+)")
