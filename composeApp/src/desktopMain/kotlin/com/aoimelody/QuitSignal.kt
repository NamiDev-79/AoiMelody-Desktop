package com.aoimelody

import java.io.File
import java.nio.file.StandardWatchEventKinds.ENTRY_CREATE
import java.nio.file.StandardWatchEventKinds.ENTRY_MODIFY
import kotlin.concurrent.thread

/**
 * Señal con la que el instalador pide cerrar la app para actualizarla: crea el archivo `control/cerrar` en la carpeta de
 * datos (ver AoiCerrar en asistente/main.wxs). Un aviso de cierre de Windows no sirve: con «Cerrar a la bandeja» solo
 * ocultaría la ventana, y terminar el proceso perdería lo que aún no se ha guardado.
 */
object QuitSignal {
    private const val NAME = "cerrar"

    /** Llama a [onQuit] una vez, desde otro hilo, cuando llegue la señal. La espera no consume CPU. */
    fun listen(dataDir: File, onQuit: () -> Unit) {
        val dir = File(dataDir, "control")
        thread(isDaemon = true, name = "aviso-cierre") {
            runCatching {
                dir.mkdirs()
                val signal = File(dir, NAME)
                dir.toPath().fileSystem.newWatchService().use { watch ->
                    dir.toPath().register(watch, ENTRY_CREATE, ENTRY_MODIFY)
                    signal.delete() // resto de una actualización anterior
                    while (true) {
                        val key = watch.take()
                        key.pollEvents()
                        if (signal.exists()) break
                        if (!key.reset()) return@thread
                    }
                }
                signal.delete()
                onQuit()
            }
        }
    }
}
