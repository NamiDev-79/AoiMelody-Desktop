package com.aoimelody.core

/** Palabra de un analizador japonés: [reading] en katakana (null si no la conoce). */
data class JpToken(val surface: String, val reading: String?, val pos1: String, val pos2: String)

/** Romaji (Hepburn) y lectura en hiragana de letras en japonés, y romanización del coreano. */
object Transliteration {
    private fun isHiragana(ch: Char) = ch in '\u3041'..'\u309F'
    private fun isKatakana(ch: Char) = ch in '\u30A0'..'\u30FF' || ch in '\u31F0'..'\u31FF'
    private fun isKanji(ch: Char) = ch in '\u4E00'..'\u9FFF' || ch in '\u3400'..'\u4DBF' || ch == '々'
    private fun isHangul(ch: Char) = ch in '\uAC00'..'\uD7A3'

    fun hasKana(s: String) = s.any { isHiragana(it) || isKatakana(it) }
    fun hasKanji(s: String) = s.any(::isKanji)
    fun hasHangul(s: String) = s.any(::isHangul)

    /** ¿Tiene sentido ofrecer romaji/lectura para esta letra? (japonés con kana, o coreano) */
    fun canRomanize(lines: List<String>) = lines.any { hasKana(it) || hasHangul(it) }
    fun isJapanese(lines: List<String>) = lines.any { hasKana(it) }

    fun toHiragana(s: String) = buildString { for (ch in s) append(if (ch in '\u30A1'..'\u30F6') ch - 0x60 else ch) }
    private fun toKatakana(s: String) = buildString { for (ch in s) append(if (ch in '\u3041'..'\u3096') ch + 0x60 else ch) }

    private val digraphs = mapOf(
        "キャ" to "kya", "キュ" to "kyu", "キョ" to "kyo", "シャ" to "sha", "シュ" to "shu", "ショ" to "sho", "シェ" to "she",
        "チャ" to "cha", "チュ" to "chu", "チョ" to "cho", "チェ" to "che", "ニャ" to "nya", "ニュ" to "nyu", "ニョ" to "nyo",
        "ヒャ" to "hya", "ヒュ" to "hyu", "ヒョ" to "hyo", "ミャ" to "mya", "ミュ" to "myu", "ミョ" to "myo",
        "リャ" to "rya", "リュ" to "ryu", "リョ" to "ryo", "ギャ" to "gya", "ギュ" to "gyu", "ギョ" to "gyo",
        "ジャ" to "ja", "ジュ" to "ju", "ジョ" to "jo", "ジェ" to "je", "ヂャ" to "ja", "ヂュ" to "ju", "ヂョ" to "jo",
        "ビャ" to "bya", "ビュ" to "byu", "ビョ" to "byo", "ピャ" to "pya", "ピュ" to "pyu", "ピョ" to "pyo",
        "ファ" to "fa", "フィ" to "fi", "フェ" to "fe", "フォ" to "fo", "ティ" to "ti", "ディ" to "di", "トゥ" to "tu", "ドゥ" to "du",
        "ウィ" to "wi", "ウェ" to "we", "ウォ" to "wo", "ヴァ" to "va", "ヴィ" to "vi", "ヴェ" to "ve", "ヴォ" to "vo", "ツァ" to "tsa",
    )
    private val singles = mapOf(
        'ア' to "a", 'イ' to "i", 'ウ' to "u", 'エ' to "e", 'オ' to "o", 'カ' to "ka", 'キ' to "ki", 'ク' to "ku", 'ケ' to "ke", 'コ' to "ko",
        'サ' to "sa", 'シ' to "shi", 'ス' to "su", 'セ' to "se", 'ソ' to "so", 'タ' to "ta", 'チ' to "chi", 'ツ' to "tsu", 'テ' to "te", 'ト' to "to",
        'ナ' to "na", 'ニ' to "ni", 'ヌ' to "nu", 'ネ' to "ne", 'ノ' to "no", 'ハ' to "ha", 'ヒ' to "hi", 'フ' to "fu", 'ヘ' to "he", 'ホ' to "ho",
        'マ' to "ma", 'ミ' to "mi", 'ム' to "mu", 'メ' to "me", 'モ' to "mo", 'ヤ' to "ya", 'ユ' to "yu", 'ヨ' to "yo",
        'ラ' to "ra", 'リ' to "ri", 'ル' to "ru", 'レ' to "re", 'ロ' to "ro", 'ワ' to "wa", 'ヰ' to "i", 'ヱ' to "e", 'ヲ' to "o", 'ン' to "n",
        'ガ' to "ga", 'ギ' to "gi", 'グ' to "gu", 'ゲ' to "ge", 'ゴ' to "go", 'ザ' to "za", 'ジ' to "ji", 'ズ' to "zu", 'ゼ' to "ze", 'ゾ' to "zo",
        'ダ' to "da", 'ヂ' to "ji", 'ヅ' to "zu", 'デ' to "de", 'ド' to "do", 'バ' to "ba", 'ビ' to "bi", 'ブ' to "bu", 'ベ' to "be", 'ボ' to "bo",
        'パ' to "pa", 'ピ' to "pi", 'プ' to "pu", 'ペ' to "pe", 'ポ' to "po", 'ヴ' to "vu",
        'ァ' to "a", 'ィ' to "i", 'ゥ' to "u", 'ェ' to "e", 'ォ' to "o", 'ャ' to "ya", 'ュ' to "yu", 'ョ' to "yo", 'ヮ' to "wa",
        '、' to ",", '。' to ".", '！' to "!", '？' to "?", '「' to "\"", '」' to "\"", '『' to "\"", '』' to "\"", '・' to " ", '〜' to "~", '　' to " ",
    )

    /** Kana (hiragana o katakana) a romaji Hepburn. Lo que no es kana se deja igual. */
    fun kanaToRomaji(kana: String): String {
        val s = toKatakana(kana)
        val out = StringBuilder()
        var i = 0
        var geminate = false
        while (i < s.length) {
            val ch = s[i]
            if (ch == 'ッ') { geminate = true; i++; continue }
            if (ch == 'ー') {
                out.lastOrNull { it in "aeiou" }?.let { out.append(it) }
                i++; continue
            }
            val two = if (i + 1 < s.length) s.substring(i, i + 2) else null
            var syl = two?.let { digraphs[it] }
            val len = if (syl != null) 2 else 1
            if (syl == null) syl = singles[ch]
            if (syl == null) {
                geminate = false
                out.append(ch); i++; continue
            }
            if (geminate) {
                out.append(if (syl.startsWith("ch")) 't' else syl[0])
                geminate = false
            }
            // ん antes de vocal o «y»: n'
            if (syl == "n" && i + 1 < s.length) {
                val next = singles[s[i + 1]]
                if (next != null && next.first() in "aeiouy") syl = "n'"
            }
            out.append(syl)
            i += len
        }
        return out.toString()
    }

    /** Romaji de una línea a partir de las palabras del analizador. */
    fun romajiLine(tokens: List<JpToken>): String {
        val out = StringBuilder()
        for (t in tokens) {
            val piece = when {
                t.pos1 == "助詞" && t.surface == "は" -> "wa"
                t.pos1 == "助詞" && t.surface == "へ" -> "e"
                t.pos1 == "助詞" && t.surface == "を" -> "o"
                t.reading != null && (hasKanji(t.surface) || hasKana(t.surface)) -> kanaToRomaji(t.reading)
                else -> kanaToRomaji(t.surface)
            }
            if (piece.isBlank()) { if (out.isNotEmpty() && out.last() != ' ') out.append(' '); continue }
            // Verbos auxiliares, sufijos y terminaciones van pegados a la palabra anterior
            val attach = t.pos1 == "助動詞" || t.pos2 == "接尾" || t.pos2 == "非自立" || piece.first() in ",.!?\"~"
            if (out.isNotEmpty() && out.last() != ' ' && !attach) out.append(' ')
            out.append(piece)
        }
        return out.toString().replace(Regex(" +"), " ").trim()
    }

    /** Lectura en hiragana: solo las palabras con kanji cambian, el resto se deja como está escrito. */
    fun kanaLine(tokens: List<JpToken>): String = buildString {
        for (t in tokens) append(if (t.reading != null && hasKanji(t.surface)) toHiragana(t.reading) else t.surface)
    }

    private val hL = arrayOf("g", "kk", "n", "d", "tt", "r", "m", "b", "pp", "s", "ss", "", "j", "jj", "ch", "k", "t", "p", "h")
    private val hV = arrayOf("a", "ae", "ya", "yae", "eo", "e", "yeo", "ye", "o", "wa", "wae", "oe", "yo", "u", "wo", "we", "wi", "yu", "eu", "ui", "i")
    private val hT = arrayOf("", "k", "k", "k", "n", "n", "n", "t", "l", "k", "m", "l", "l", "l", "p", "l", "m", "p", "p", "t", "t", "ng", "t", "t", "k", "t", "p", "t")
    /** Final que pasa a la sílaba siguiente cuando esta empieza por ㅇ (enlace). */
    private val hLink = mapOf(1 to "g", 4 to "n", 7 to "d", 8 to "r", 16 to "m", 17 to "b", 19 to "s", 20 to "ss", 22 to "j", 23 to "ch", 24 to "k", 25 to "t", 26 to "p", 27 to "")

    /** Romanización revisada del coreano (simplificada: con enlace de finales ante vocal). */
    fun hangulToRoman(s: String): String {
        val out = StringBuilder()
        for ((idx, ch) in s.withIndex()) {
            if (!isHangul(ch)) { out.append(ch); continue }
            val code = ch.code - 0xAC00
            val l = code / 588
            val v = (code % 588) / 28
            val t = code % 28
            val next = s.getOrNull(idx + 1)
            val nextSilent = next != null && isHangul(next) && (next.code - 0xAC00) / 588 == 11
            out.append(hL[l]).append(hV[v])
            out.append(if (t != 0 && nextSilent) hLink[t] ?: hT[t] else hT[t])
        }
        return out.toString()
    }

    /**
     * Romaji y lectura en hiragana para cada línea. [tokenize] analiza japonés (null si no hay analizador:
     * entonces solo se convierten los kana y los kanji quedan igual).
     */
    fun layers(lines: List<String>, tokenize: (String) -> List<JpToken>?): Pair<List<String>, List<String>> {
        val romaji = ArrayList<String>(lines.size)
        val kana = ArrayList<String>(lines.size)
        for (line in lines) {
            when {
                hasHangul(line) -> { romaji += hangulToRoman(line); kana += line }
                hasKana(line) || hasKanji(line) -> {
                    val tokens = tokenize(line)
                    if (tokens != null) { romaji += romajiLine(tokens); kana += kanaLine(tokens) }
                    else { romaji += kanaToRomaji(line); kana += line }
                }
                else -> { romaji += line; kana += line }
            }
        }
        return romaji to kana
    }
}

/** Idiomas a los que se puede traducir la letra (código de Google Translate → nombre). */
object TranslateLanguages {
    val all = listOf(
        "es" to "Español", "en" to "English", "pt" to "Português", "fr" to "Français", "de" to "Deutsch",
        "it" to "Italiano", "ja" to "日本語", "ko" to "한국어", "zh-CN" to "中文",
    )
    private val names = mapOf(
        "ja" to "japonés", "en" to "inglés", "es" to "español", "ko" to "coreano", "zh-CN" to "chino", "zh" to "chino",
        "pt" to "portugués", "fr" to "francés", "de" to "alemán", "it" to "italiano",
    )
    fun nameOf(code: String?): String? = code?.let { names[it] ?: it }
}

/** Traducción de las líneas de una letra, en el mismo orden (vacías donde la línea está vacía). */
data class LyricsTranslation(val lines: List<String>, val sourceLang: String?, val provider: String)

/** Capas extra de la letra actual: romaji, lectura y traducción. */
data class LyricsLayers(
    val key: Int = 0,
    val romaji: List<String>? = null,
    val kana: List<String>? = null,
    val readingBusy: Boolean = false,
    val translation: LyricsTranslation? = null,
    val translationLang: String? = null,
    val translating: Boolean = false,
    val translationError: String? = null,
)

/** El servicio de traducción ha agotado el cupo o limita las peticiones. */
class TranslationLimitException : RuntimeException("Límite de traducciones alcanzado")
