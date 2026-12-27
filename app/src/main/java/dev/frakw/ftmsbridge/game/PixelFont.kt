package dev.frakw.ftmsbridge.game

/** Three by five pixel capitals, digits and the punctuation the game needs. */
internal object PixelFont {
    private const val BLANK = "000000000000000"
    private val glyphs = mapOf(
        '0' to "111101101101111", '1' to "010110010010111", '2' to "111001111100111", '3' to "111001011001111",
        '4' to "101101111001001", '5' to "111100111001111", '6' to "111100111101111", '7' to "111001010010010",
        '8' to "111101111101111", '9' to "111101111001111", ':' to "000010000010000", '+' to "000010111010000",
        '-' to "000000111000000", '.' to "000000000000010", ',' to "000000000010100", '!' to "010010010000010",
        '/' to "001001010100100",
        'A' to "010101111101101", 'B' to "110101110101110", 'C' to "011100100100011", 'D' to "110101101101110",
        'E' to "111100110100111", 'F' to "111100110100100", 'G' to "011100101101011", 'H' to "101101111101101",
        'I' to "111010010010111", 'J' to "001001001101010", 'K' to "101101110101101", 'L' to "100100100100111",
        'M' to "101111111101101", 'N' to "110101101101101", 'O' to "010101101101010", 'P' to "110101110100100",
        'Q' to "010101101110011", 'R' to "110101110101101", 'S' to "011100010001110", 'T' to "111010010010010",
        'U' to "101101101101111", 'V' to "101101101101010", 'W' to "101101111111101", 'X' to "101101010101101",
        'Y' to "101101010010010", 'Z' to "111001010100111",
        'Ä' to "101010101111101", 'Ö' to "101010101101010", 'Ü' to "101000101101111",
    )

    fun supports(text: String): Boolean = text.all { it == ' ' || it in glyphs }

    fun width(text: String, scale: Int): Int = (text.length * 4 - 1).coerceAtLeast(0) * scale

    fun draw(screen: PixelScreen, text: String, x: Int, y: Int, color: Int, scale: Int, shadow: Int) {
        stamp(screen, text, x + scale, y + scale, shadow, scale)
        stamp(screen, text, x, y, color, scale)
    }

    private fun stamp(screen: PixelScreen, text: String, x: Int, y: Int, color: Int, scale: Int) {
        text.forEachIndexed { position, character ->
            val glyph = glyphs[character] ?: BLANK
            for (cell in glyph.indices) {
                if (glyph[cell] == '1') {
                    screen.rect(x + (position * 4 + cell % 3) * scale, y + cell / 3 * scale, scale, scale, color, GLOW)
                }
            }
        }
    }
}
