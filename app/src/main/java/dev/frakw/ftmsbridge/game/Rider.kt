package dev.frakw.ftmsbridge.game

import android.content.SharedPreferences
import androidx.annotation.StringRes
import androidx.core.content.edit
import dev.frakw.ftmsbridge.R
import kotlin.math.pow
import kotlin.math.sin

/** Colours of everything below the head. [scarf] flies behind the rider, [collar] is the knot at the neck. */
internal class Outfit(
    val coat: Int,
    val coatLight: Int,
    val trousers: Int,
    val trousersDark: Int,
    val hands: Int,
    val collar: Int,
    val scarf: Int? = null,
    val scarfDark: Int = collar,
    val frame: Int = Paint.FRAME,
)

/**
 * A head seen from the side, looking right. [left] and [top] place it on the neck; dots and unknown letters stay empty. A
 * [tucked] chin disappears behind the collar. Pixels of the letters in [glowing] shine in the dark.
 */
internal class Head(
    val left: Int,
    val top: Int,
    val colors: Map<Char, Int>,
    val rows: Array<String>,
    val glowing: String = "",
    val tucked: Boolean = false,
)

/**
 * Who rides the bike. All riders share the bike, the movement and the speed.
 * To add one, append it here with its name in both languages; [behind] draws packs and the like behind the body,
 * [tail] also goes behind the letter box, which has to stay visible.
 */
internal enum class Rider(@param:StringRes val nameRes: Int, val outfit: Outfit, val head: Head, val behind: Figure.() -> Unit = {}, val tail: Figure.() -> Unit = {}) {
    COURIER(
        R.string.rider_courier,
        Outfit(
            coat = 0x2f7f78,
            coatLight = 0x55b09a,
            trousers = 0x4a5a8c,
            trousersDark = 0x303a62,
            hands = SKIN,
            collar = Paint.SCARF,
            scarf = Paint.SCARF,
            scarfDark = Paint.SCARF_DARK,
        ),
        Head(
            tucked = true,
            left = -3,
            top = -4,
            colors = mapOf('C' to 0x9c3440, 'c' to 0xd05a50, 'H' to 0x5a3426, 'S' to SKIN, 'e' to Paint.OUTLINE),
            rows = arrayOf(
                "CCCCCC...",
                "CCCCCC...",
                "CCCCCcccc",
                "HHSSSS...",
                "HHSSSS...",
                "HHSSeS...",
                "HHSSSS...",
                ".SSSSS...",
            ),
        ),
    ),
    COURIER_WOMAN(
        R.string.rider_courier_woman,
        Outfit(
            coat = 0x8c4878,
            coatLight = 0xc47aa4,
            trousers = 0x3c6878,
            trousersDark = 0x284858,
            hands = 0xd89c74,
            collar = 0x58c8b8,
            scarf = 0x58c8b8,
            scarfDark = 0x34887c,
            frame = 0xe0a83c,
        ),
        Head(
            tucked = true,
            left = -4,
            top = -4,
            colors = mapOf('C' to 0x2c7468, 'c' to 0x58b09c, 'H' to 0xa8482c, 'h' to 0xd07040, 'S' to 0xd89c74, 'e' to Paint.OUTLINE, 'm' to 0xa84c50),
            rows = arrayOf(
                ".CCCCCC...",
                ".CCCCCC...",
                "HCCCCCcccc",
                "HhhHSSS...",
                "HHhSSSS...",
                "HHhSSeS...",
                "HHHSSSS...",
                "HH.SSmm...",
            ),
        ),
        behind = { ribbon(head, -4, 11, 0xa8482c, 0xd07040, dy = -1) },
    ),
    ASTRONAUT(
        R.string.rider_astronaut,
        Outfit(
            coat = 0xb8c0d0,
            coatLight = 0xf0f4fc,
            trousers = 0xe0e4f0,
            trousersDark = 0x9098b0,
            hands = 0xe07840,
            collar = 0xe07840,
            frame = 0x4c78c8,
        ),
        Head(
            left = -6,
            top = -8,
            colors = mapOf('W' to 0xf0f4fc, 'G' to 0xa8b0c8, 'V' to 0xd88830, 'v' to 0xffe8a8, 'd' to 0x8c5028),
            rows = arrayOf(
                "...WWWWWW...",
                ".WWWWWWWWW..",
                ".WWWWVVVVVW.",
                "WWWWVVvvVVVW",
                "WWWVVvvVVVVW",
                "WWWVVvVVVVVW",
                "GWWVVVVVVVdW",
                "GWWVVVVVVVdW",
                "GWWWVVVVVdW.",
                ".GWWWdddddW.",
                ".GGWWWWWWW..",
                "...GGWWW....",
            ),
        ),
        behind = {
            block(shoulder, -11.0, -1.0, 7, 12, 0x9098b0)
            block(shoulder, -11.0, -1.0, 7, 2, 0xe0e4f0)
            block(shoulder, -10.0, 3.0, 2, 2, 0xe05050)
            block(shoulder, -7.0, 3.0, 2, 2, 0x50c878)
        },
    ),
    BEAR(
        R.string.rider_bear,
        Outfit(
            coat = 0x3c6ca8,
            coatLight = 0x6ca0d8,
            trousers = 0x8c5c38,
            trousersDark = 0x5c3c28,
            hands = 0xa87048,
            collar = 0xd84848,
            scarf = 0xd84848,
            scarfDark = 0x983038,
            frame = 0x58a860,
        ),
        Head(
            left = -6,
            top = -8,
            colors = mapOf('B' to 0x9c6840, 'b' to 0xc08858, 'P' to 0xe0a888, 'L' to 0xe8c8a0, 'e' to Paint.OUTLINE, 'n' to 0x30202c),
            rows = arrayOf(
                ".BB...BB....",
                "BPPB.BPPB...",
                "BPBBBBBPB...",
                ".BBBBbbbBB..",
                ".BBBBBbbbb..",
                ".BBBBBBeBB..",
                ".BBBBBBBLLnn",
                ".BBBBBBLLLLn",
                ".BBBBBBLLLL.",
                ".BBBBBBBnLL.",
                "..BBBBBBBB..",
                "...BBBBB....",
            ),
        ),
    ),
    NINJA(
        R.string.rider_ninja,
        Outfit(
            coat = 0x343c60,
            coatLight = 0x58648c,
            trousers = 0x3c4468,
            trousersDark = 0x282e4c,
            hands = 0x58648c,
            collar = 0xd83c48,
            frame = 0x686c80,
        ),
        Head(
            left = -4,
            top = -5,
            colors = mapOf('K' to 0x343c60, 'k' to 0x58648c, 'R' to 0xe04450, 'M' to 0xd8dce8, 'S' to SKIN, 'e' to Paint.OUTLINE),
            rows = arrayOf(
                "..KKKkk..",
                ".KKKKKkk.",
                ".RRRRMMM.",
                ".KRRRRRR.",
                ".KKKSSSS.",
                ".KKKSSeS.",
                ".KKKKKkk.",
                ".KKKKKkk.",
                "..KKKKk..",
            ),
        ),
        behind = {
            ribbon(head, -4, 9, 0xe04450, 0xa02c3c, dy = -3)
            // Sheathed and along the back. A bare blade across it looked as if it went through him.
            bar(shoulder, -12, 7, -7, -4, 0x6c4c94, 2)
            bar(shoulder, -12, 7, -12, 6, 0xe8c058, 2)
            bar(shoulder, -6, -6, -4, -12, 0xf0e8d8, 2)
            bar(shoulder, -9, -6, -4, -4, 0xe8c058, 2)
        },
    ),
    CROCODILE(
        R.string.rider_crocodile,
        Outfit(
            coat = 0x4c9048,
            coatLight = 0xb8cc78,
            trousers = 0x4c9048,
            trousersDark = 0x346838,
            hands = 0x68b058,
            collar = 0xf0c048,
            frame = 0xd8703c,
        ),
        Head(
            left = -5,
            top = -6,
            colors = mapOf('G' to 0x4c9048, 'g' to 0x78b858, 'Y' to 0xf8e070, 'e' to Paint.OUTLINE, 'W' to 0xffffff, 'D' to 0x8c3440, 'L' to 0xc8d888, 'n' to 0x2c5830),
            rows = arrayOf(
                "...gggg..........",
                "..GGYYeg.......g.",
                "..GGYYegg.....gng",
                ".GGGGGggggggggggg",
                ".GGGGGGGGGGGGGGGG",
                ".GGGGGWDWDWDWDWDW",
                ".GGGGGDWDWDWDWDW.",
                ".GGGLLLLLLLLLLLL.",
                "..GLLLLLLLL......",
                "..GLLLL..........",
            ),
        ),
        behind = {
            for (k in 0 until 4) block(shoulder, -5.0 - k * 1.3, 1.0 + k * 2.5, 2, 2, 0x346838)
        },
        tail = { drawTail(length = 20, rise = 17.0, thickness = { 8 - it / 3 }, color = { if (it % 4 < 2) 0x4c9048 else 0x3c783c }) },
    ),
    FOX(
        R.string.rider_fox,
        Outfit(
            coat = 0x386858,
            coatLight = 0x649c7c,
            trousers = 0x5c4438,
            trousersDark = 0x3c2c2c,
            hands = 0x483034,
            collar = 0xf0e0c8,
            frame = 0x4c90b0,
        ),
        Head(
            left = -5,
            top = -8,
            colors = mapOf('O' to 0xe07830, 'o' to 0xf8a050, 'K' to 0x483034, 'W' to 0xfff0e0, 'e' to Paint.OUTLINE),
            rows = arrayOf(
                ".K...K......",
                ".KO..KO.....",
                ".OOO.OOO....",
                ".OOOOOOo....",
                "OOOOOOooo...",
                "OOOOOOooo...",
                "OOOOOOeoo...",
                "OOOOOOOooooK",
                "WWOOWWWWWWW.",
                ".WWWWWWW....",
                "..WWWWW.....",
            ),
        ),
        tail = {
            drawTail(length = 20, rise = 17.0, thickness = { snap(3 + sin(it * 0.165) * 7) }, color = {
                if (it > 14) {
                    0xfff0e0
                } else if (it % 5 == 4) {
                    0xc06028
                } else {
                    0xe07830
                }
            })
        },
    ),
    ROBOT(
        R.string.rider_robot,
        Outfit(
            coat = 0x7888a0,
            coatLight = 0xb8c8d8,
            trousers = 0x8898b0,
            trousersDark = 0x586880,
            hands = 0xe8b848,
            collar = 0x485468,
            frame = 0xe8b848,
        ),
        Head(
            left = -5,
            top = -10,
            colors = mapOf('r' to 0xff6058, 'm' to 0x586880, 'M' to 0x98a8c0, 'L' to 0xd0dce8, 'D' to 0x182838, 'c' to 0x60f0f0, 'b' to 0xe8b848),
            rows = arrayOf(
                "...rr......",
                "...rr......",
                "....m......",
                "....m......",
                ".MMMMMLLLL.",
                ".MMMMMMLLL.",
                ".MMDDDDDDD.",
                "bbMDccDccD.",
                "bbMDccDccD.",
                ".MMDDDDDDD.",
                ".MMMMMMMLL.",
                ".MMmMmMmMm.",
                "..MMMMMMM..",
            ),
            glowing = "rc",
        ),
    ),
    WIZARD(
        R.string.rider_wizard,
        Outfit(
            coat = 0x5c3c98,
            coatLight = 0x8c68c8,
            trousers = 0x503488,
            trousersDark = 0x382460,
            hands = SKIN,
            collar = 0xf0c850,
            scarf = 0x6c48a8,
            scarfDark = 0x4c3080,
            frame = 0x98683c,
        ),
        Head(
            left = -7,
            top = -13,
            colors = mapOf('P' to 0x5c3c98, 'p' to 0x8c68c8, 'y' to 0xffe070, 'Q' to 0xf0c850, 'W' to 0xf0f0f8, 'w' to 0xb8b8d0, 'S' to SKIN, 'e' to Paint.OUTLINE),
            rows = arrayOf(
                ".PP...........",
                "..PPP.........",
                "...PPPp.......",
                "....PPPp......",
                "....PPyPp.....",
                "...PPyyyPp....",
                "...PPPyPPpp...",
                "...PPPPPPpp...",
                "..QQQQQQQQQ...",
                "PPPPPPPPPppppp",
                "...wWSSSSS....",
                "...wWWSSeS....",
                "...wWWSSSSS...",
                "....wWWWWWW...",
                "....wWWWWWW...",
                ".....wWWWWW...",
                "......wWWW....",
                "......wWW.....",
                ".......w......",
            ),
            glowing = "y",
        ),
    ),
    PIRATE(
        R.string.rider_pirate,
        Outfit(
            coat = 0x983440,
            coatLight = 0xd05c54,
            trousers = 0x54688c,
            trousersDark = 0x38486c,
            hands = SKIN,
            collar = 0xf0e8d8,
            frame = 0x8c6040,
        ),
        Head(
            left = -7,
            top = -8,
            colors = mapOf('K' to 0x38344c, 'k' to 0x585470, 'Q' to 0xe8b848, 'W' to 0xffffff, 'R' to 0xd84848, 'H' to 0x4c2c28, 'S' to SKIN, 'X' to 0x181424),
            rows = arrayOf(
                ".....KKKKKk.....",
                "...KKKKWWKKkk...",
                "..KKKKKWWKKKkk..",
                ".KKKKKKKKKKKKkk.",
                "QQQQQQQQQQQQQQQQ",
                "...RRRRRRRRR....",
                "...HHXXXXXXX....",
                "...HHSSSXXXS....",
                "...HHHSSXXSS....",
                "....HHHSSSSSS...",
                "....HHHHHHHH....",
                ".....HHHHHH.....",
                "......HHHH......",
            ),
        ),
        behind = {
            sprite(PARROT, shoulder, -7, -7, mapOf('G' to 0x48b858, 'g' to 0x88e070, 'Y' to 0xf8c848, 'B' to 0x3c80c8, 'R' to 0xe85048, 'e' to Paint.OUTLINE))
        },
    ),
    ;

    companion object {
        private const val KEY = "rider"

        fun load(preferences: SharedPreferences): Rider = entries.find { it.name == preferences.getString(KEY, null) } ?: COURIER

        fun save(preferences: SharedPreferences, value: Rider) = preferences.edit { putString(KEY, value.name) }
    }
}

private const val SKIN = 0xf0b88c
private val PARROT = arrayOf(
    "..RRR..",
    ".RReRY.",
    ".RRRRY.",
    ".GGGg..",
    "BGGGg..",
    "BBGGg..",
    "BBGGg..",
    "BB.YY..",
    "B......",
)

/** A tail that starts at the hip, curves up by [rise] pixels and swings a little. */
private fun Figure.drawTail(length: Int, rise: Double, thickness: (Int) -> Int, color: (Int) -> Int) {
    for (k in 0 until length) {
        val share = k / length.toDouble()
        val swing = sin(pose.time * 5 - k * 0.25) * share * 2
        val size = thickness(k).coerceAtLeast(1)
        block(hip, -1.0 - k, -share.pow(1.7) * rise + swing - size / 2, 1, size, color(k))
    }
}
