package com.pixelrift.defence.game

import android.graphics.Bitmap

/**
 * Générateur de sprites pixel art : chaque sprite est défini en ASCII
 * et converti en bitmap ARGB (pixel = 1 texel, sans filtrage).
 */
object PixelArt {

    const val K = 0xFF14121C.toInt()
    const val W = 0xFFC8CCD4.toInt()

    val BASE: Map<Char, Int> = mapOf(
        'k' to 0xFF14121C.toInt(),
        'w' to 0xFFF4F6F8.toInt(),
        'W' to 0xFF9AA4B2.toInt(),
        'x' to 0xFFB8C0CC.toInt(),
        'D' to 0xFF4A5262.toInt(),
        'p' to 0xFF8A5BD6.toInt(),
        'P' to 0xFF5A3A99.toInt(),
        'q' to 0xFFB99BE8.toInt(),
        'b' to 0xFF4A90D9.toInt(),
        'B' to 0xFF2B5C94.toInt(),
        'c' to 0xFF7FD4F0.toInt(),
        'g' to 0xFF4CAF50.toInt(),
        'F' to 0xFF2E7D32.toInt(),
        'r' to 0xFFD9463C.toInt(),
        'R' to 0xFF8E2B24.toInt(),
        'y' to 0xFFF4C542.toInt(),
        'Y' to 0xFFB8860B.toInt(),
        'n' to 0xFFA97C50.toInt(),
        'N' to 0xFF6E4F30.toInt(),
        's' to 0xFFE8B890.toInt(),
        'o' to 0xFFF08C2E.toInt(),
        't' to 0xFF3AC2A8.toInt(),
        'm' to 0xFFE86FA8.toInt(),
        'Q' to 0xFF3C2470.toInt(),
        'e' to 0xFF88E06A.toInt(),
        'u' to 0xFF2A9D5C.toInt(),
        'f' to 0xFF6BB6D6.toInt()
    )

    private val cache = HashMap<String, Bitmap>()

    fun get(name: String): Bitmap {
        val hit = cache[name]
        if (hit != null) return hit
        val def = DEFS[name] ?: throw IllegalArgumentException("Sprite inconnu: $name")
        val bmp = build(def.second, def.first)
        cache[name] = bmp
        return bmp
    }

    fun build(rows: List<String>, palette: Map<Char, Int> = BASE): Bitmap {
        val h = rows.size
        val w = rows.maxOf { it.length }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        for (y in 0 until h) {
            val row = rows[y]
            for (x in row.indices) {
                val c = row[x]
                if (c == '.' || c == ' ') continue
                val color = palette[c] ?: continue
                bmp.setPixel(x, y, color)
            }
        }
        return bmp
    }

    // ------------------------------------------------------------------
    //  DEFINITIONS
    // ------------------------------------------------------------------

    private val DEFS: Map<String, Pair<Map<Char, Int>, List<String>>> = mapOf(

        // ---- Tourelle type 1 : BASTION (sceptre violet, gemme blanche) ----
        "base1" to (BASE to listOf(
            "................",
            "......kkkk......",
            "....kkppppkk....",
            "...kpppqqpppk...",
            "..kppPqwwqPppk..",
            "..kpPqwwwwqPpk..",
            ".kppPqwwwwqPppk.",
            ".kppPqwwwwqPppk.",
            ".kppPqwwwwqPppk.",
            "..kpPqwwwwqPpk..",
            "..kppPqwwqPppk..",
            "...kpppqqpppk...",
            "....kkppppkk....",
            "......kkkk......",
            "................",
            "................"
        )),
        "head1" to (BASE to listOf(
            "......ww....",
            ".....kwwk...",
            ".....kppk...",
            ".....kppk...",
            "....kppppk..",
            "....kppppk..",
            "...kppppppk.",
            "...kPPPPPPk.",
            "...kkkkkkkk.",
            "............",
            "............",
            "............"
        )),

        // ---- Tourelle type 2 : VENIN (sceptre bleu, gemme verte) ----
        "base2" to (BASE to listOf(
            "................",
            "......kkkk......",
            "....kkbbbbkk....",
            "...kbbbccbbbk...",
            "..kbbBcggcBbbk..",
            "..kbBcggggcBbk..",
            ".kbbBcgggggcBbk.",
            ".kbbBcgggggcBbk.",
            ".kbbBcgggggcBbk.",
            "..kbBcggggcBbk..",
            "..kbbBcggcBbbk..",
            "...kbbbccbbbk...",
            "....kkbbbbkk....",
            "......kkkk......",
            "................",
            "................"
        )),
        "head2" to (BASE to listOf(
            "......gg....",
            ".....kggk...",
            ".....kbbk...",
            ".....kbbk...",
            "....kbbbbk..",
            "....kbbbbk..",
            "...kbbbbbbk.",
            "...kBBBBBBk.",
            "...kkkkkkkk.",
            "............",
            "............",
            "............"
        )),

        // ---- Tourelle type 3 : MORTIER (catapulte, gemme rouge) ----
        "base3" to (BASE to listOf(
            "................",
            "......kkkk......",
            "....kknnnnkk....",
            "...knnnrrnnnk...",
            "..knnNrrrrNnnk..",
            "..knNrrrrrrNnk..",
            ".knnNrrrrrrrNnk.",
            ".knnNrrrrrrrNnk.",
            ".knnNrrrrrrrNnk.",
            "..knNrrrrrrNnk..",
            "..knnNrrrrNnnk..",
            "...knnnrrnnnk...",
            "....kknnnnkk....",
            "......kkkk......",
            "................",
            "................"
        )),
        "head3" to (BASE to listOf(
            "....kkkkkk..",
            "...kDDDDDDk.",
            "...kDkkkkDk.",
            "..kDDkkkkDDk",
            "..kDDDDDDDDk",
            ".kDDDDDDDDk.",
            ".kNNNNNNNNk.",
            ".kkkkkkkkkk.",
            "............",
            "............",
            "............",
            "............"
        )),

        // ---- Tourelle type 4 : ORAGE (tourelle de nexus, gemme bleue) ----
        "base4" to (BASE to listOf(
            "................",
            "......kkkk......",
            "....kkxxxxkk....",
            "...kxxxbccxxk...",  // hmm
            "..kxxDbccbDxxk..",
            "..kxDbcccbDxxk..",
            ".kxxDbcccccDxxk.",
            ".kxxDbcccccDxxk.",
            ".kxxDbcccccDxxk.",
            "..kxDbcccbDxxk..",
            "..kxxDbccbDxxk..",
            "...kxxxbccxxk...",
            "....kkxxxxkk....",
            "......kkkk......",
            "................",
            "................"
        )),
        "head4" to (BASE to listOf(
            "......cc....",
            ".....kcbk...",
            ".....kbbk...",
            ".....kbbk...",
            "....kbbbbk..",
            "....kbbbbk..",
            "...kbbbbbbk.",
            "...kDDDDDDk.",
            "...kkkkkkkk.",
            "............",
            "............",
            "............"
        )),

        // ---- Sbire melee (violet) ----
        "melee" to (BASE to listOf(
            "...kkkk...",
            "..kppppk..",
            ".kpwppwpk.",
            ".kppppppk.",
            "..kppppk..",
            "..kPPPPk.x",
            ".kPPPPPPks",
            ".kPkPPkPk.",
            "..kk..kk..",
            ".........."
        )),

        // ---- Sbire mage (violet, orbe bleue) ----
        "caster" to (BASE to listOf(
            "....kk..b.",
            "...kppk.kb",
            "..kppppkbk",
            ".kpwppwpk.",
            ".kppqqppk.",
            ".kpqqqqpk.",
            "..kppppk..",
            "..kPPPPk..",
            ".kPkPPkPk.",
            "..kk..kk.."
        )),

        // ---- Super sbire (blinde) ----
        "super" to (BASE to listOf(
            "....kkkkkk....",
            "...kxxxxxxk...",
            "..kxxqwwqxxk..",
            "..kxxqwwqxxk..",
            ".kxxxxxxxxxxk.",
            ".kxxPPPPPPxxk.",
            ".kxPPppppPPxk.",
            ".kxPppppppPxk.",
            ".kxxPPPPPPxxk.",
            "..kxxPPPPxxk..",
            "..kxPPPPPPxk..",
            ".kPPkPPPPkPPk.",
            ".kk..kPPk..kk.",
            ".............."
        )),

        // ---- Dragon (2 frames) ----
        "dragon1" to (BASE to listOf(
            "......kk........",
            ".....kggk.......",
            "....kgeegk......",
            "....kgeegk......",
            "..kkkggggkk.....",
            ".keekggggeekk...",
            ".keeekggggkeek..",
            "..keeeggggkeek..",
            "...keegggggkk...",
            "....kggrggk.....",
            "....kgggggk.....",
            ".....kkkkk......"
        )),
        "dragon2" to (BASE to listOf(
            "................",
            "......kk........",
            ".....kggk.......",
            "....kgeegk......",
            "..kckggggkk.....",
            ".kcckggggeeekk..",
            "..kcckggggeek...",
            "...kkeegggkk....",
            "....keegggggk...",
            "....kggrggk.....",
            "....kgggggk.....",
            ".....kkkkk......"
        )),

        // ---- Champion : MINOTAURE ----
        "minotaure" to (BASE to listOf(
            "....kk......kk......",
            "...knnk....knnk.....",
            "...kNnk....kNnk.....",
            "....knnkkkknnk......",
            "....knnnnnnnk.......",
            "...knnsnnnnsnk......",
            "...knnrrnnrrnnk.....",
            "....knnnnnnnnk......",
            ".....knnnnnnk.......",
            "...kknnnnnnnnkk.....",
            "..knnnNNNNNNnnnk....",
            ".knnnNnnnnnnNnnnk...",
            ".knnNnnnnnnnnNnnk...",
            ".knnnNnnnnnnNnnk....",
            "..knnnnnnnnnnnnk....",
            "..kNnnknnnnknnNk....",
            "..kNNk.knnk.kNNk....",
            "...kk..knnk..kk.....",
            ".......knnk.........",
            "......kkkkkk........"
        )),

        // ---- Champion : MOMIE ----
        "momie" to (BASE to listOf(
            "......kkkkkk........",
            ".....kwwwwwwk.......",
            "....kwWwWwWwwk......",
            "....kwrrWrrWwk......",
            "....kwWwWwWwwk......",
            "....kwwwwwwwwk......",
            ".....kwwwwwwk.......",
            "....kkwwwwwwkk......",
            "...kwwwwwwwwwwk.....",
            "..kwwWwwWwwWwwwk....",
            ".kwwwwwwwwwwwwwwk...",
            ".kwWwwWwwWwwWwwwk...",
            ".kwwwwwwwwwwwwwwk...",
            "..kwwWwwWwwWwwwk....",
            "..kwwwwkwwkwwwwk....",
            "..kWwwk.kk.kwwWk....",
            "...kkk..kk..kkk.....",
            "....................",
            "....................",
            "...................."
        )),

        // ---- Champion : PYROMANCIENNE ----
        "pyromancienne" to (BASE to listOf(
            ".......kkkk.........",
            "......krrrrk........",
            ".....krrrrrrk.......",
            ".....krsssssrk......",
            ".....krskwskrk......",
            ".....krsssssrk......",
            "......krsssrk.......",
            ".......kssk.........",
            "....kkkrrrrkkk......",
            "...krrkrrrrkrrk.....",
            "..krrkrrrrrrkrrk....",
            "..krkrrrrrrrrkrk....",
            "..kkkrrrrrrrrkkk....",
            "....krrrrrrrrk......",
            "....kRrrrrrrRk......",
            "....kRrrrrrrRk......",
            "....kkrrrrrrkk......",
            ".....kRk..kRk.......",
            ".....kk....kk.......",
            "...................."
        )),

        // ---- Champion : VALKYRIE (vole) ----
        "valkyrie" to (BASE to listOf(
            "....................",
            "...kk..........kk...",
            "..kwwk........kwwk..",
            ".kwwwwk......kwwwwk.",
            ".kwwwwwk....kwwwwwk.",
            "..kwwwwwkkkkwwwwwk..",
            "...kwwwksssskwwwk...",
            "....kkksyyskkkk.....",
            "......ksyysk........",
            "......kssssk........",
            ".....kyyyyyyk.......",
            "....kyyyyyyyyk......",
            "....kyykyykyyk......",
            "....kyykyykyyk......",
            ".....kk.kk.kk.......",
            "....................",
            "....................",
            "....................",
            "....................",
            "...................."
        )),

        // ---- Champion : MAITRE LAME ----
        "maitrelame" to (BASE to listOf(
            ".......kkkk.........",
            "......ksssssk.......",
            "......kskkksk.......",
            "......ksssssk.......",
            ".......ksssk........",
            "....kkkbbbbkkk......",
            "...kbbkbbbbkbbk..y..",
            "..kbbkbbbbbbkbbk.y..",
            ".kykbbbbbbbbbbky.y..",
            ".ky.kbbbbbbbbk.y....",
            ".ky..kkbbbbkk..y....",
            ".ky...kbbbbk...y....",
            "..k...kbbbbk........",
            "......kbBbbk........",
            "......kbBbbk........",
            "......kkbbkk........",
            ".......k..k.........",
            ".......k..k.........",
            "......kk..kk........",
            "...................."
        )),

        // ---- Champion : MAGE DES RUNES ----
        "magerunes" to (BASE to listOf(
            "......kkkkkk........",
            ".....kssssssk.......",
            ".....kssssssk.......",
            ".....kskccskk.......",
            ".....kssssssk.......",
            "......kssssk........",
            "....kkwwwwwwkk......",
            "...kwwcwwwwcwwk.....",
            "..kwwwwwwwwwwwwk....",
            "..kwccwwwwwwccwk....",
            "..kwwwwwwwwwwwwk....",
            "..kwwwwwwwwwwwwk....",
            "...kwwwwwwwwwwk.....",
            "....kwwwwwwwwk......",
            "....kwwwwwwwwk......",
            "....kkwwwwwwkk......",
            ".....kWk..kWk.......",
            ".....kk....kk.......",
            "....................",
            "...................."
        )),

        // ---- Decor ----
        "arbre" to (BASE to listOf(
            "................",
            "....kkkkkk......",
            "...kFFFFFuk.....",
            "..kFFuFFuFFFk...",
            ".kFuFFFFFFuFFk..",
            ".kFFFFFFuFFFFk..",
            ".kFFuFFFFFFFuk..",
            "..kFFFFFFuFFk...",
            "..kkFFuFFFFkk...",
            "....kkFFkk......",
            "......kNk.......",
            "......kNk.......",
            "......kNnk......",
            ".....kkNkk......",
            "................",
            "................"
        )),
        "rocher" to (BASE to listOf(
            "................",
            "................",
            "................",
            "....kkkkk.......",
            "...kDDDDDk......",
            "..kDxxDxDDDk....",
            ".kDxxDxDDxDDDk..",
            ".kDDDDDDDDDDDk..",
            "kDDxDDDDxDDDDDk.",
            "kDDDDDDDDDDDDk..",
            ".kkDDDDDDDDkk...",
            "...kkkkkkkk.....",
            "................",
            "................",
            "................",
            "................"
        )),
        "buisson" to (BASE to listOf(
            "................",
            "................",
            "................",
            "................",
            "................",
            "................",
            "......kkkk......",
            "....kkFuFFk.....",
            "...kFFFFFFuk....",
            "...kFFuFFFFk....",
            "....kFFFFk......",
            ".....kkkk.......",
            "................",
            "................",
            "................",
            "................"
        )),

        // ---- Portail d'invocation (violet) 24x24 ----
        "portail" to (BASE to listOf(
            "........................",
            "........kkkkkk..........",
            "......kkppppppkk........",
            ".....kppPPPPPPppk.......",
            "....kpPPqqqqqqPPpk......",
            "...kpPQqqwwwwqqPPpk.....",
            "...kPQqwwwwwwwwqQPpk....",
            "..kpQqwwwqqqqwwwqQpk....",
            "..kPqwqqppppppqqwqPk....",
            "..kPqwqppqqqqqppqwPk....",
            "..kPqwqppqwwqqppqwqk....",
            "..kPqwqppqwkwqppqwqk....",
            "..kPqwqppqwwqqppqwqk....",
            "..kPqwqppqqqqqppqwqk....",
            "..kPqwqqppppppqqwqPk....",
            "..kpQqwwwqqqqwwwqQpk....",
            "...kPQqwwwwwwwwqQPpk....",
            "...kpPQqqqqqqqqPPpk.....",
            "....kpPPqqqqqqPPpk......",
            ".....kppPPPPPPppk.......",
            "......kkppppppkk........",
            "........kkkkkk..........",
            "........................",
            "........................"
        )),

        // ---- Nexus (cristal bleu) 24x24 ----
        "nexus" to (BASE to listOf(
            "........................",
            "..........kk............",
            ".........kcck...........",
            "........kccccbk.........",
            "........kcwccbk.........",
            ".......kccwccccbk.......",
            ".......kccwccccbk.......",
            "......kccwwcccccbk......",
            "......kccwwcccccbk......",
            ".....kcccwwccccccbk.....",
            ".....kcccwccccccccbk....",
            "....kccccwccccccccbk....",
            "....kccccccccccccbk.....",
            "....kxxBccccccccBbk.....",
            "...kxxxxBccccccBxxk.....",
            "...kxxDxxBBccBBxxDxk....",
            "..kxxDDxxxxBBxxxxDDxk...",
            "..kxxDDxxxxxxxDDDDxxk...",
            ".kxxDDxxxxxxxxDDDDxxxk..",
            ".kxxxxxxxxxxxxxxxxxxxk..",
            ".kDDDDDDDDDDDDDDDDDDDk..",
            ".kkkkkkkkkkkkkkkkkkkkk..",
            "........................",
            "........................"
        )),

        // ---- Petits elements ----
        "coeur" to (BASE to listOf(
            ".kk.kk.",
            "krrkrrk",
            "krrrrrk",
            "krrrrrk",
            ".krrrk.",
            "..krk..",
            "...k..."
        )),
        "piece" to (BASE to listOf(
            ".kkk.",
            "kyYyk",
            "kywyk",
            "kyYyk",
            ".kkk."
        )),
        "bolt" to (BASE to listOf(
            ".kk.",
            "kwwk",
            "kyyk",
            ".kk."
        )),
        "venin" to (BASE to listOf(
            ".kk.",
            "keek",
            "kuek",
            ".kk."
        )),
        "obus" to (BASE to listOf(
            ".kkk.",
            "kDDDk",
            "kDDDk",
            ".kkk."
        ))
    )
}
