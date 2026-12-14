package com.apkinves.toolbox.core.util

import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Conversión de horas para requerimientos: una IP de CGNAT o un acceso solo
 * identifican al usuario si la hora va exacta y con su zona. Sin red.
 *
 * Entrada aceptada: Unix en segundos (10 dígitos) o milisegundos (13), ISO 8601
 * con zona (2026-03-29T01:30:00Z, …+02:00) o fecha y hora locales
 * (dd/mm/aaaa hh:mm[:ss] o aaaa-mm-dd hh:mm[:ss]) que se interpretan en la
 * zona elegida. Las horas que no existen o se repiten por el cambio de hora
 * se señalan en vez de resolverse en silencio.
 */
object Horas {
    val MADRID: ZoneId = ZoneId.of("Europe/Madrid")
    val CANARIAS: ZoneId = ZoneId.of("Atlantic/Canary")
    val UTC: ZoneId = ZoneId.of("UTC")

    data class Resultado(val instante: Instant, val aviso: String? = null)

    private val formatosLocales = listOf(
        "d/M/yyyy H:mm:ss", "d/M/yyyy H:mm", "d/M/yyyy",
        "yyyy-MM-dd H:mm:ss", "yyyy-MM-dd H:mm", "yyyy-MM-dd'T'H:mm:ss", "yyyy-MM-dd'T'H:mm", "yyyy-MM-dd",
        "d-M-yyyy H:mm:ss", "d-M-yyyy H:mm",
    ).map { DateTimeFormatter.ofPattern(it, Locale.ROOT) }

    /** null si no se reconoce el formato. */
    fun interpretar(texto: String, zonaEntrada: ZoneId): Resultado? {
        val t = texto.trim().replace(Regex("\\s+"), " ")
        if (t.isEmpty()) return null
        if (t.all { it.isDigit() }) {
            return when (t.length) {
                10 -> Resultado(Instant.ofEpochSecond(t.toLong()))
                13 -> Resultado(Instant.ofEpochMilli(t.toLong()))
                else -> null
            }
        }
        runCatching { return Resultado(OffsetDateTime.parse(t.replace(' ', 'T')).toInstant()) }
        runCatching { return Resultado(Instant.parse(t.replace(' ', 'T'))) }
        for (f in formatosLocales) {
            val local = runCatching { LocalDateTime.parse(t, f) }.getOrNull()
                ?: runCatching { java.time.LocalDate.parse(t, f).atStartOfDay() }.getOrNull()
                ?: continue
            val validos = zonaEntrada.rules.getValidOffsets(local)
            return when (validos.size) {
                1 -> Resultado(local.atZone(zonaEntrada).toInstant())
                0 -> {
                    val zdt = ZonedDateTime.ofLocal(local, zonaEntrada, null)
                    Resultado(
                        zdt.toInstant(),
                        "Esa hora no existe en ${nombre(zonaEntrada)}: ese día se adelantó el reloj. " +
                            "Se ha tomado ${zdt.toLocalTime()}; comprueba la hora original.",
                    )
                }
                else -> Resultado(
                    local.atOffset(validos[0]).toInstant(),
                    "Esa hora se repite en ${nombre(zonaEntrada)}: ese día se retrasó el reloj y pasó dos veces " +
                        "(${validos[0]} y ${validos[1]}). Se ha tomado la primera; pide o indica el desfase UTC.",
                )
            }
        }
        return null
    }

    fun nombre(z: ZoneId) = when (z) {
        MADRID -> "hora de la Península"
        CANARIAS -> "hora de Canarias"
        UTC -> "UTC"
        else -> z.id
    }

    private val salida = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss", Locale("es", "ES"))

    fun enZona(i: Instant, z: ZoneId): String {
        val zdt = i.atZone(z)
        val off = zdt.offset.id.replace("Z", "+00:00")
        val verano = if (z != UTC && z.rules.isDaylightSavings(i)) ", horario de verano" else ""
        return "${zdt.format(salida)} (UTC$off$verano)"
    }

    fun informe(r: Resultado): String = buildString {
        appendLine("UTC:          ${enZona(r.instante, UTC)}")
        appendLine("Península:    ${enZona(r.instante, MADRID)}")
        appendLine("Canarias:     ${enZona(r.instante, CANARIAS)}")
        appendLine("ISO 8601:     ${r.instante}")
        appendLine("Unix (s):     ${r.instante.epochSecond}")
        append("Unix (ms):    ${r.instante.toEpochMilli()}")
    }

    fun diferencia(a: Instant, b: Instant): String {
        val d = Duration.between(a, b).abs()
        val dias = d.toDays(); val h = d.toHours() % 24; val m = d.toMinutes() % 60; val s = d.seconds % 60
        return "$dias días, $h h, $m min, $s s  (${d.seconds} segundos en total)"
    }
}
