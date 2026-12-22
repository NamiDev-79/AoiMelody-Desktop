package com.aoimelody.core

import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

fun nowMs(): Long = Clock.System.now().toEpochMilliseconds()

private val zone: TimeZone by lazy { TimeZone.currentSystemDefault() }

fun localDateTime(ms: Long): LocalDateTime = Instant.fromEpochMilliseconds(ms).toLocalDateTime(zone)
fun localDate(ms: Long): LocalDate = localDateTime(ms).date
fun today(): LocalDate = localDate(nowMs())
fun dateKey(ms: Long = nowMs()): String = localDate(ms).toString()

private fun Long.pad2() = toString().padStart(2, '0')

fun formatTime(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "$h:${m.pad2()}:${s.pad2()}" else "$m:${s.pad2()}"
}

fun formatListen(ms: Long): String {
    val minutes = ms / 60_000
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h >= 100 -> "$h h"
        h > 0 -> "$h h $m min"
        else -> "$m min"
    }
}

fun formatCount(n: Long): String = when {
    n >= 1_000_000 -> "${n / 1_000_000}.${(n % 1_000_000) / 100_000}M"
    n >= 10_000 -> "${n / 1000}k"
    n >= 1000 -> "${n / 1000}.${(n % 1000) / 100}k"
    else -> n.toString()
}

fun formatPercent(f: Float): String = "${(f * 100).toInt()}%"

fun formatSize(bytes: Long): String = when {
    bytes >= 1L shl 30 -> "${bytes / (1L shl 30)}.${(bytes % (1L shl 30)) * 10 / (1L shl 30)} GB"
    bytes >= 1L shl 20 -> "${bytes / (1L shl 20)} MB"
    else -> "${bytes / 1024} KB"
}

val WEEKDAYS_SHORT = listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom")
val WEEKDAYS_JP = listOf("月", "火", "水", "木", "金", "土", "日")

fun greeting(hour: Int): Pair<String, String> = when (hour) {
    in 5..11 -> "おはよう" to "Buenos días"
    in 12..18 -> "こんにちは" to "Buenas tardes"
    else -> "こんばんは" to "Buenas noches"
}

fun stableHue(seed: String): Float {
    var h = 0
    for (c in seed) h = h * 31 + c.code
    return ((h % 360) + 360) % 360f
}
