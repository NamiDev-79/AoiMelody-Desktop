package com.aoimelody

import java.io.File
import java.nio.file.Files
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class QuitSignalTest {
    @Test fun `el instalador puede cerrar la app y una señal vieja no la cierra`() {
        val data = Files.createTempDirectory("aoi-cierre").toFile()
        val signal = File(data, "control/cerrar").apply { parentFile.mkdirs(); writeText("") }
        val quit = CountDownLatch(1)
        QuitSignal.listen(data) { quit.countDown() }
        assertFalse(quit.await(600, TimeUnit.MILLISECONDS), "la señal era de antes de abrir la app")
        signal.writeText("")
        assertTrue(quit.await(5, TimeUnit.SECONDS))
        assertFalse(signal.exists())
    }
}
