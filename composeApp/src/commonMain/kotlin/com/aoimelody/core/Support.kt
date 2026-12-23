package com.aoimelody.core

/** Versión que se muestra y se adjunta a los reportes. Un test comprueba que coincide con la del instalador. */
const val APP_VERSION = "1.3.0"

/** Por qué escribe el usuario. [label] encabeza el título del reporte. */
enum class SupportTopic(val label: String, val title: String, val hint: String, val prompt: String) {
    PROBLEM("Problema", "Algo no me funciona", "No se abre, no suena o no encuentras cómo hacer algo", "¿Qué querías hacer y qué ha pasado?"),
    BUG("Error", "He encontrado un error", "La app se comporta como no debería", "¿Qué pasos hay que seguir para que ocurra?"),
    IDEA("Recomendación", "Tengo una recomendación", "Una función nueva o algo que se puede mejorar", "¿Qué te gustaría poder hacer?"),
    COMPLAINT("Reclamo", "Quiero hacer un reclamo", "Algo te ha molestado y quieres una respuesta", "¿Qué ha pasado y qué esperas que hagamos?"),
}

object Support {
    const val REPO = "https://github.com/NamiDev-79/AoiMelody-Desktop"
    const val ISSUES = "$REPO/issues"

    /**
     * Formulario de GitHub ya preparado. No se envía nada hasta que el usuario lo publica allí, y solo lleva
     * la versión de la app y la de Windows: ni rutas, ni canciones, ni nombre.
     */
    fun url(topic: SupportTopic, system: String): String {
        val body = "**${topic.prompt}**\n\n\n\n---\nAoiMelody $APP_VERSION, $system"
        return "$ISSUES/new?title=${percentEncode("[${topic.label}] ")}&body=${percentEncode(body)}"
    }
}
