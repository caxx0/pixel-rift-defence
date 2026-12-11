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
        "melee" to (mapOf('k' to 0xFF000000.toInt(), 'W' to 0xFF150917.toInt(), 'D' to 0xFF112D6C.toInt(), 'A' to 0xFF703121.toInt(), 'p' to 0xFFA42605.toInt(), 'q' to 0xFF504D67.toInt(), 'b' to 0xFFE92500.toInt(), 'B' to 0xFFAF5A19.toInt(), 'c' to 0xFFF1650B.toInt(), 'g' to 0xFFF7A009.toInt(), 'r' to 0xFFFFD70E.toInt(), 'R' to 0xFFFFD164.toInt()) to listOf(
            "...kkkkkkk....",
            "....kqbpcgk...",
            "..kkBRbWRkk...",
            ".kWDpgcWDkgk..",
            ".kRWDWcrpcAkk.",
            "kbgkkWAkrWqAkk",
            "kbAkkWWkkkpbWk",
            "kWkkkcgpk.kkk.",
            ".kkDWbgBk.....",
            ".kqBAWWck.....",
            ".kkkkkkck.....",
            "..k...kcrkk...",
            "......kWpkkk..",
            "......kWWkk..."
        )),

        // ---- Sbire mage (violet, orbe bleue) ----
        "caster" to (mapOf('k' to 0xFF000000.toInt(), 'W' to 0xFF21191A.toInt(), 'D' to 0xFF2F2858.toInt(), 'A' to 0xFF5A1A6B.toInt(), 'p' to 0xFF682424.toInt(), 'q' to 0xFF265520.toInt(), 'b' to 0xFF43425E.toInt(), 'B' to 0xFF533397.toInt(), 'c' to 0xFF54522B.toInt(), 'g' to 0xFF6E6095.toInt(), 'r' to 0xFF55991A.toInt(), 'R' to 0xFF6A9B5D.toInt()) to listOf(
            ".......kk.....",
            ".....kkkkkk...",
            "....krkkWgbk..",
            "...kAkrggbkDk.",
            ".kkkRDBcWWpkk.",
            "kkWBkADDWWpDkk",
            "gBWgkqWWWWkkDD",
            "AkkkpWcRWWgkkD",
            "Wk.kkkkAkkkAkk",
            "k...kkkk..kck.",
            ".....kck...k..",
            ".....kqk......",
            "......k.......",
            ".............."
        )),

        // ---- Super sbire (blinde) ----
        "super" to (mapOf('k' to 0xFF000001.toInt(), 'W' to 0xFF141016.toInt(), 'D' to 0xFF5D2421.toInt(), 'A' to 0xFF263A47.toInt(), 'p' to 0xFF604836.toInt(), 'q' to 0xFFF5170A.toInt(), 'b' to 0xFF665C53.toInt(), 'B' to 0xFF956550.toInt(), 'c' to 0xFFA7886C.toInt(), 'g' to 0xFFA1A08E.toInt(), 'r' to 0xFFE8B78E.toInt(), 'R' to 0xFFE2CDAE.toInt(), 'y' to 0xFFEAEED5.toInt()) to listOf(
            "....kkk..kkk......",
            "....kqkkkkkkkk....",
            "...kkDqDkkbqDkk...",
            "..kgcgkqWWkkkyyk..",
            ".kWDyygyWDRybpcWk.",
            ".kWkpppkWWqkWWkkk.",
            ".kkWbpWkyWbbgWAkk.",
            "kkWWkWWDrkbyBWWggk",
            "kDypkkWqDkAWkkBRrk",
            "kDRRk.kWWWWWkkDBBb",
            "kkrckkBWWgbbrkkWDk",
            "kDDbkkkRWAWWgkkWbk",
            "kWcbkkgpkkkWDBkWWk",
            "kWWpkWbDkkWDkkkkk.",
            ".kkkkDBbkkWWcck...",
            "...kWpcDk.kkbkk...",
            "....kbbkk...kk....",
            ".....kkk.........."
        )),

        // ---- Dragon (2 frames) ----
        "dragon1" to (mapOf('k' to 0xFF080614.toInt(), 'W' to 0xFF0E215A.toInt(), 'D' to 0xFF67270F.toInt(), 'A' to 0xFF5B5964.toInt(), 'p' to 0xFF557099.toInt(), 'q' to 0xFF638BB3.toInt(), 'b' to 0xFF958574.toInt(), 'B' to 0xFF8F9396.toInt(), 'c' to 0xFF689DD3.toInt(), 'g' to 0xFFA29B95.toInt(), 'r' to 0xFFFFE417.toInt(), 'R' to 0xFFF7E863.toInt(), 'y' to 0xFFE1F8F2.toInt()) to listOf(
            ".......kgk....k.....",
            ".kkkk..kpkkk.krk....",
            "kgAAgkkWWppkkcgk....",
            "qWbbWWkqygWWpWk.....",
            "rycgqARqgqRgkWgkkkkk",
            "krgpkgyByyRBgkWWBWWg",
            ".kkkkggDcgcBgWWgbgpA",
            "....kDgrDgAWkWyypggg",
            "....kggrDgAkDkrRygkk",
            "....kWgDkggkWgkkkkk.",
            "...kRWkAWggWgk......",
            "...kgkkkWbgkkkk.....",
            "....k...kkkkgk......"
        )),
        "dragon2" to (mapOf('k' to 0xFF000001.toInt(), 'W' to 0xFF0D091C.toInt(), 'D' to 0xFF121F55.toInt(), 'A' to 0xFF295397.toInt(), 'p' to 0xFF5D5960.toInt(), 'q' to 0xFF506F91.toInt(), 'b' to 0xFF748DAC.toInt(), 'B' to 0xFF9A9C95.toInt(), 'c' to 0xFFE8A41A.toInt(), 'g' to 0xFFEAE55A.toInt(), 'r' to 0xFFE3F2EF.toInt()) to listOf(
            "....................",
            "........k...........",
            ".......kkk....k.....",
            "kkkkkk.kkkkkkkck....",
            "kDpBDkkAbkADkqk.....",
            "gkbpqDgkrkkbDDkkkkkk",
            "kgkADkrbkrgBkWDDBDDk",
            ".kkkkppkkkkBkDDpkpbk",
            "....kkckkkpDWWkrbkkc",
            "....kkkkkkpWWWkkkkkk",
            "...kkkDDWDADDkkkkkk.",
            "...kckkkDqBkkWk.....",
            "....k...kkkkkk......",
            "............k.......",
            "....................",
            "...................."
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
        )),
        "tb1" to (mapOf('k' to 0xFF151712.toInt(), 'W' to 0xFF2B4F0F.toInt(), 'D' to 0xFF5A6318.toInt(), 'A' to 0xFF615564.toInt(), 'p' to 0xFF6D9015.toInt(), 'q' to 0xFF9AA620.toInt(), 'b' to 0xFF9E90A2.toInt(), 'B' to 0xFFECFA55.toInt()) to listOf(
            "kWkAkkkbkkkkkkWk",
            "kkDAAkkAkkkkkkWk",
            "kkDkbAAkkkkkkWkk",
            "kkDAbkbkkkkkkWkk",
            "kkDkAkkkkkkkkkkk",
            "kkDWDkkbbkkkWWkk",
            "kkkqqkkkAADDpqkk",
            "kDBBqDqkDDDDBBDk",
            "kDBkkkqkpqWWBBWk",
            "kpkkkkqppqkkBkWk",
            "kqpqkDpWDqkkqDWk",
            "DqWkkDpWDDkkDWDW",
            "kqDkkkbbkAkkWppk",
            "kpDkkkkkkkkkkqDk",
            "kkWkkkkkkkkkkDkk",
            ".kkk........kDk."
        )),
        "th1" to (mapOf('k' to 0xFF000000.toInt(), 'W' to 0xFF111214.toInt(), 'D' to 0xFF1C1E56.toInt(), 'A' to 0xFF612815.toInt(), 'p' to 0xFF2C540D.toInt(), 'q' to 0xFF4F5417.toInt(), 'b' to 0xFF5C5A65.toInt(), 'B' to 0xFF9A4D00.toInt(), 'c' to 0xFF7B6A91.toInt(), 'g' to 0xFF98B429.toInt(), 'r' to 0xFFA3A2A0.toInt(), 'R' to 0xFFA9D62C.toInt(), 'y' to 0xFFD7EE4E.toInt(), 'Y' to 0xFFEAE8E8.toInt()) to listOf(
            "........................",
            "........................",
            "...............kk.......",
            ".............kkWWk......",
            "............kbkWrrk.....",
            "...........kkbbWYkk.....",
            "...........kWbYWYk......",
            "......kk...kWrYbYk......",
            ".....kqWk..kWYbrkk......",
            ".....kqpk..kWYWYk.......",
            ".....kqqgk.kbYWYk.......",
            ".....kcbqkkWrrWYk.......",
            ".....kbWbkWWrkWYk.......",
            ".....kWWWWWWkbbck.......",
            ".....krrkWWWYWbkqk......",
            ".....kbrDWWDYWWykk......",
            ".....kWDWppWkkWRk.......",
            ".....kAWWWWqgyWRk.......",
            ".....kWBBBAWRkWyk.......",
            ".....kWAAAWqykWkk.......",
            ".....kWWAWWgRbWpk.......",
            ".....kpWDWWkgkbk........",
            ".....kWkkWWkkkk.........",
            "......k.kkckk..........."
        )),
        "tb2" to (mapOf('k' to 0xFF000009.toInt(), 'W' to 0xFF080920.toInt(), 'D' to 0xFF182259.toInt(), 'A' to 0xFF11569A.toInt(), 'p' to 0xFF6AA2CD.toInt(), 'q' to 0xFF21ECFC.toInt(), 'b' to 0xFF5EEDF6.toInt(), 'B' to 0xFFAAE4F5.toInt(), 'c' to 0xFFEAF5F8.toInt()) to listOf(
            "WDcWAWWBpWWWWWDD",
            "WDcAAWWBWWWWAWDD",
            "kDcDWWWpDWWWWpDk",
            "kAcDWBWWDWDWWBAk",
            "kWccqbAWWWWbWcAk",
            "kAccbqpWWWqBccDk",
            "kDcccWWWWWbcccWk",
            "kWBcWpWWWWpWcbDk",
            "kpqcDBccccpWcqbk",
            "kbqBWcccccWWBbbk",
            "WqBWWcbbbbWWWBqW",
            "WqcWWWqqqWDWWcqW",
            "DWcDWWWqqAWWDcWW",
            "WApkkkWWWWkkkpAk",
            "kWDkkkkkkkkkkWWk",
            "kkWk........kWkk"
        )),
        "th2" to (mapOf('k' to 0xFF000000.toInt(), 'W' to 0xFF0A071B.toInt(), 'D' to 0xFF0F2363.toInt(), 'A' to 0xFF0B348C.toInt(), 'p' to 0xFFA01106.toInt(), 'q' to 0xFF1F59A3.toInt(), 'b' to 0xFF645478.toInt(), 'B' to 0xFF5371A5.toInt(), 'c' to 0xFF009AF4.toInt(), 'g' to 0xFF6799DF.toInt(), 'r' to 0xFF17F1FF.toInt(), 'R' to 0xFF60F2FA.toInt(), 'y' to 0xFFA3E8F6.toInt(), 'Y' to 0xFFEFFEFF.toInt()) to listOf(
            "........................",
            "........................",
            "............kk....k.....",
            "........k..kRRk..kWk....",
            ".......kRkkkkWWkkkDk....",
            ".......kYrRYYbWkgqgk....",
            "......kkkrWbYYgABckk....",
            ".....krrkkpyYygWWDDk....",
            ".....kkrkDqYYrqWWDWk....",
            "......kkWYYYkgDWqDWk....",
            ".......kyYYyDAAWByBk....",
            ".......kykqkpWkqWyYk....",
            ".......kkpWRkWRkWWWk....",
            ".......krRWrrkWqWWWk....",
            "......kRrkcRkRrkyqkk....",
            "......kYrkkykrrkyckk....",
            ".......kkkkpkkrkYkYk....",
            "........kkbWkkk.kkDk....",
            ".......kYrrRk...kqWk....",
            ".......kRrrrRk...kk.....",
            "......krrYYrrk..........",
            "......kRrYyrkk..........",
            "......kyRrcrk...........",
            ".......kkkRyk..........."
        )),
        "tb3" to (mapOf('k' to 0xFF191210.toInt(), 'W' to 0xFF552F1C.toInt(), 'D' to 0xFF5F4C33.toInt(), 'A' to 0xFF656551.toInt(), 'p' to 0xFF957951.toInt(), 'q' to 0xFF958F67.toInt(), 'b' to 0xFFA4AB8A.toInt(), 'B' to 0xFFD9D6A1.toInt()) to listOf(
            "DkkkkkkkkkkkkkkD",
            "kkkkWpkkkkkkkkkk",
            "kkkkkAkkkkWkkkkk",
            "kkWDkkkkAWkkDkkk",
            ".kWqkkkkqDkkAkk.",
            ".kqkqkWDADkpBDk.",
            ".kkkBWqqqqDkkAk.",
            ".kbkkkBBBkkqkpk.",
            ".kkkkkBBkbkkbkk.",
            "kkpqkDqqbpkkpkkk",
            "kDDWkDkADkWkWWkk",
            "kqWkkWkDWkWkkAAk",
            "DbAkkkkkkkkkWkAW",
            "WpbAkk....kkAbDk",
            "kkqkk......kkqkk",
            ".kAk........kDk."
        )),
        "th3" to (mapOf('k' to 0xFF000000.toInt(), 'W' to 0xFF0F1318.toInt(), 'D' to 0xFF163049.toInt(), 'A' to 0xFF601F0F.toInt(), 'p' to 0xFF2B5160.toInt(), 'q' to 0xFFF30E05.toInt(), 'b' to 0xFF67511B.toInt(), 'B' to 0xFF555D5D.toInt(), 'c' to 0xFF995207.toInt(), 'g' to 0xFF4F728C.toInt(), 'r' to 0xFFFB5B13.toInt(), 'R' to 0xFF67919C.toInt(), 'y' to 0xFFA6D8DF.toInt(), 'Y' to 0xFFDFFAF9.toInt()) to listOf(
            "........................",
            "........................",
            "........................",
            "........................",
            "........................",
            "........................",
            "......kkk...............",
            "....kkkqkk........k.....",
            "...kqqqqqk....kkkkyk....",
            "...kqrqqqk.kkkkyYYBgk...",
            "...krrkqqkkkcbRkpDWWBk..",
            "...krqqqWDkBBypDARWBpk..",
            "...kqqqWWpbkYgWBqkRWpk..",
            "...kkWWWDkYYyWqBWppqkkk.",
            "..kRbpyykkYYyWqRpqkABBk.",
            ".kkkkYYykAApgWpDBqBkWWpk",
            "kyYkkRDWWrDgpWWWpDWpWWBk",
            "kkRAWDppBAcgRpWWRpqqpBBk",
            "kkpccpBkpcrDRgDBWWkApkk.",
            "kWpWAWbkBWAcBRkWWBpkkk..",
            ".kWprcBDWDkkBRgRpgk.....",
            ".kWgbkpWBWWAApDDpWBkk...",
            "..kBpAbkRWWWWWWWWWbRDk..",
            "..kWWWAckBWWDWWWWWWWDWk."
        )),
        "tb4" to (mapOf('k' to 0xFF180813.toInt(), 'W' to 0xFF5B1D0F.toInt(), 'D' to 0xFF962D06.toInt(), 'A' to 0xFF624F5B.toInt(), 'p' to 0xFFA84D0D.toInt(), 'q' to 0xFF966253.toInt(), 'b' to 0xFFDF6306.toInt(), 'B' to 0xFFF28D13.toInt(), 'c' to 0xFFF2E228.toInt()) to listOf(
            "DkWBDkpWkWDkWkkD",
            "DkpbkkpkkWDkWWkW",
            "kkbbckqkkkDWWDkk",
            "kkBWckkWkWDDkpkk",
            "kkBkBkcbpDWkkpkk",
            "kkkAWcBbbDWkAqkk",
            "kkkkkpbkkDkkkkkk",
            "kkkkkDBbbpWkkkkk",
            "kWkkkbccbbDkkqWk",
            "kWqkkbccBbDkkWWk",
            "kWAkkAkBpDWkkkkk",
            "ppAkkkqqDkkkkkWW",
            "bBkWkkAqAkkkDkDD",
            "bBpWkkkkkkkkkbDD",
            "kkbkkkkkkkkkkBkk",
            ".kbk........kBk."
        )),
        "th4" to (mapOf('k' to 0xFF000000.toInt(), 'W' to 0xFF0D0912.toInt(), 'D' to 0xFF142058.toInt(), 'A' to 0xFF5E1407.toInt(), 'p' to 0xFF9C2204.toInt(), 'q' to 0xFFA617ED.toInt(), 'b' to 0xFFA85900.toInt(), 'B' to 0xFFDD28FF.toInt(), 'c' to 0xFFDD5C02.toInt(), 'g' to 0xFFE362F4.toInt(), 'r' to 0xFFF09E0D.toInt(), 'R' to 0xFFFFA5F4.toInt(), 'y' to 0xFFFFED07.toInt(), 'Y' to 0xFFFFF5FF.toInt()) to listOf(
            "........................",
            "........................",
            "...........kkk....k.....",
            "..........kkckk..kAk....",
            ".........kkkDkAkkWAk....",
            "........kbyyrWDkWWAk....",
            ".......kpRRkcWWDWApk....",
            "......kkqRRkWAAWDWAk....",
            ".....kkkBYYrkbAWWAAk....",
            ".....kkkBkrcpDWWWAck....",
            ".....kkpyyyypAgkkDWk....",
            "......kyrkqkccBqWkkk....",
            "......kpWBRqDppAccAk....",
            "......kbyrkgkWpWArrk....",
            "......krkRYkcAWWWWDk....",
            "......kckkRqkckkAArk....",
            "......krpRRcpk.kkrrk....",
            "......kbkRqpck.kkWck....",
            "......krgRbpk..kkWAk....",
            "......kbkgAck...kAbk....",
            "......krgcpk.....kk.....",
            ".......kgAk.............",
            "......kYYk..............",
            "......kYYk.............."
        ))
    )
}
