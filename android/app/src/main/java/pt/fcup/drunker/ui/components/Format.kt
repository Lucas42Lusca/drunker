package pt.fcup.drunker.ui.components

import java.time.Duration
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** "2026-12-03T12:24:01+00:00"  →  "há 5 min", "há 3 h", "há 2 d" ou "3 dez 2026". */
fun timeAgo(iso: String): String = runCatching {
    val then = OffsetDateTime.parse(iso).toInstant()
    val minutes = Duration.between(then, Instant.now()).toMinutes()
    when {
        minutes < 1 -> "agora"
        minutes < 60 -> "há $minutes min"
        minutes < 60 * 24 -> "há ${minutes / 60} h"
        minutes < 60 * 24 * 7 -> "há ${minutes / (60 * 24)} d"
        else -> DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("pt-PT"))
            .format(then.atZone(ZoneId.systemDefault()))
    }
}.getOrDefault("")

/** 4.0 → "4.0" ; 3.6666 → "3.7" */
fun oneDecimal(value: Double): String = String.format(Locale.US, "%.1f", value)
