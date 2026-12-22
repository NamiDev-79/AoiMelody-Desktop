package com.aoimelody.core

import com.atilika.kuromoji.ipadic.Tokenizer
import kotlin.test.Test
import kotlin.test.assertEquals

class TransliterationTest {
    private val tokenizer = Tokenizer()
    private fun tok(s: String) = tokenizer.tokenize(s).map { JpToken(it.surface, it.reading?.takeIf { r -> r != "*" }, it.partOfSpeechLevel1, it.partOfSpeechLevel2) }

    @Test
    fun kanaToRomajiHandlesSmallTsuLongVowelAndN() {
        assertEquals("gakkou", Transliteration.kanaToRomaji("がっこう"))
        assertEquals("koohii", Transliteration.kanaToRomaji("コーヒー"))
        assertEquals("kon'ya", Transliteration.kanaToRomaji("こんや"))
        assertEquals("matcha", Transliteration.kanaToRomaji("まっちゃ"))
        assertEquals("shashin", Transliteration.kanaToRomaji("しゃしん"))
    }

    @Test
    fun kanjiGetReadingsAndParticles() {
        val (romaji, kana) = Transliteration.layers(listOf("君の名は", "東京", "Hello world", "")) { tok(it) }
        assertEquals("kimi no na wa", romaji[0])
        assertEquals("きみのなは", kana[0])
        assertEquals("toukyou", romaji[1])
        assertEquals("Hello world", romaji[2])
        assertEquals("", romaji[3])
    }

    @Test
    fun hangulIsRomanized() {
        assertEquals("annyeonghaseyo", Transliteration.hangulToRoman("안녕하세요"))
        assertEquals("saranghae", Transliteration.hangulToRoman("사랑해"))
    }
}
