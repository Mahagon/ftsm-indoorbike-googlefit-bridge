package dev.frakw.ftmsbridge.update

import org.junit.Assert.assertEquals
import org.junit.Test

class ReleaseNotesTest {
    private val notes = """
        - New chart
        - Fixed "Scan"

        <details>
        <summary>Deutsch</summary>

        - Neues Diagramm
        - „Suchen“ repariert

        </details>

        [All code changes](https://github.com/Mahagon/app/compare/v1.0.0...v1.1.0)
    """.trimIndent()

    @Test
    fun `shows the points in the language of the app`() {
        assertEquals(listOf("New chart", "Fixed \"Scan\""), releaseNotePoints(notes, "en"))
        assertEquals(listOf("Neues Diagramm", "„Suchen“ repariert"), releaseNotePoints(notes, "de"))
        assertEquals(listOf("New chart", "Fixed \"Scan\""), releaseNotePoints(notes, "fr"))
    }

    @Test
    fun `reads notes with the line endings of a browser`() {
        assertEquals(listOf("Neues Diagramm", "„Suchen“ repariert"), releaseNotePoints(notes.replace("\n", "\r\n"), "de"))
    }

    @Test
    fun `falls back to English without a translation`() {
        assertEquals(listOf("Only English"), releaseNotePoints("- Only English\n", "de"))
    }

    @Test
    fun `leaves out everything that is not a point`() {
        assertEquals(emptyList<String>(), releaseNotePoints("", "en"))
        assertEquals(listOf("Point"), releaseNotePoints("## Changes\n* Point\n\n**Full Changelog**: link", "en"))
    }
}
