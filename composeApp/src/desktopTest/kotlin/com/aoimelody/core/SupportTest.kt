package com.aoimelody.core

import java.io.File
import java.net.URI
import java.net.URLDecoder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SupportTest {
    @Test
    fun laVersionCoincideConLaDelInstalador() {
        val gradle = listOf("build.gradle.kts", "composeApp/build.gradle.kts").map(::File).first { it.exists() && "packageVersion" in it.readText() }
        assertEquals(APP_VERSION, Regex("packageVersion = \"([^\"]+)\"").find(gradle.readText())!!.groupValues[1])
    }

    @Test
    fun cadaMotivoAbreUnReporteValido() = SupportTopic.entries.forEach { t ->
        val u = URI.create(Support.url(t, "Windows 11"))
        assertEquals("github.com", u.host)
        val q = u.rawQuery.split('&').associate { it.substringBefore('=') to URLDecoder.decode(it.substringAfter('='), Charsets.UTF_8) }
        assertEquals("[${t.label}] ", q["title"])
        assertTrue(q["body"]!!.startsWith("**${t.prompt}**") && q["body"]!!.endsWith("AoiMelody $APP_VERSION, Windows 11"))
    }
}
