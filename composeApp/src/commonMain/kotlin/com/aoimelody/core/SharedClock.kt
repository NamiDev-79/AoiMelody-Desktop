package com.aoimelody.core

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay

/**
 * Despertador común de las animaciones lentas, la mascota y la posición (solo desde el hilo de la interfaz).
 * Quienes esperan al mismo instante se despiertan a la vez y comparten redibujado: con un temporizador cada uno
 * se despertaban con un milisegundo de diferencia y la ventana se dibujaba dos veces.
 */
object SharedClock {
    private val waiting = HashMap<Long, CompletableDeferred<Unit>>()

    /** Espera al siguiente múltiplo de [stepMs] del reloj. */
    suspend fun awaitStep(stepMs: Long) = awaitTime((nowMs() / stepMs + 1) * stepMs)

    /** Espera al siguiente de los [fps] cuadros de cada segundo (8, 16 y 24 coinciden cada 125 ms). */
    suspend fun awaitFrame(fps: Int) = awaitTime((nowMs() * fps / 1000 + 1) * 1000 / fps)

    private suspend fun awaitTime(target: Long) {
        // En bucle: si quien llevaba el temporizador se cancela, otro de los que esperan lo retoma
        while (true) {
            val left = target - nowMs()
            if (left <= 0) return
            val shared = waiting[target]
            if (shared != null) {
                shared.await()
                continue
            }
            val mine = CompletableDeferred<Unit>()
            waiting[target] = mine
            try {
                delay(left)
            } finally {
                waiting.remove(target)
                mine.complete(Unit)
            }
        }
    }
}
