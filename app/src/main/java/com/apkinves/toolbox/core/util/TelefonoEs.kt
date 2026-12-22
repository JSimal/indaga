package com.apkinves.toolbox.core.util

/**
 * Tipo de línea de un número español por su numeración (Plan Nacional de
 * Numeración), sin conexión. Solo dice lo que marca el propio número: ni la
 * operadora (la portabilidad la cambia) ni la provincia exacta.
 */
object TelefonoEs {
    data class Analisis(val tipo: String, val detalle: String, val aviso: String?)

    private const val AVISO_TARIFICACION =
        "Llamar cuesta bastante más que una llamada normal: es típico de fraudes que piden devolver una llamada o llamar a un número para «cobrar» algo."

    /** Analiza un número español (9 cifras, con o sin +34/0034). Devuelve null si no lo es. */
    fun analizar(numero: String): Analisis? {
        var d = numero.filter { it.isDigit() }
        if (numero.trim().startsWith("+")) {
            if (!d.startsWith("34")) return null
            d = d.removePrefix("34")
        } else if (d.startsWith("0034")) {
            d = d.removePrefix("0034")
        }
        if (d.length != 9) return null
        val p2 = d.take(2)
        val p3 = d.take(3)
        return when {
            d[0] == '6' || p2 in setOf("71", "72", "73", "74") ->
                Analisis("Móvil", "Numeración de telefonía móvil.", null)
            p2 == "70" ->
                Analisis("Número personal (70x)", "No va ligado a un sitio ni a una línea: desvía a otro teléfono que elige el titular.", null)
            p3 == "800" || p3 == "900" ->
                Analisis("Gratuito para quien llama (${p3})", "Línea de empresa o servicio de atención.", null)
            p3 == "901" ->
                Analisis("Coste compartido (901)", "Número de empresa: la llamada la pagan entre quien llama y la empresa.", null)
            p3 == "902" ->
                Analisis("Tarifa única (902)", "Número de empresa con tarifa propia, más cara que una llamada normal.", null)
            p3 == "803" ->
                Analisis("Tarificación adicional (803)", "Servicios para adultos.", AVISO_TARIFICACION)
            p3 == "806" ->
                Analisis("Tarificación adicional (806)", "Ocio y entretenimiento (concursos, tarot, chats…).", AVISO_TARIFICACION)
            p3 == "807" ->
                Analisis("Tarificación adicional (807)", "Servicios profesionales (consultas, asesoría…).", AVISO_TARIFICACION)
            p3 == "905" ->
                Analisis("Tarificación adicional (905)", "Televoto y llamadas masivas.", AVISO_TARIFICACION)
            p2 == "51" ->
                Analisis("Red corporativa (51x)", "Numeración de redes privadas de empresa.", null)
            p2 == "59" ->
                Analisis("Máquina a máquina (59x)", "Numeración para dispositivos (alarmas, contadores, localizadores), no para personas.", null)
            d[0] in "89" && d[1] in '1'..'8' ->
                Analisis("Fijo", "Fijo geográfico: el prefijo indica la provincia (consulta el plan de numeración de la CNMC).", null)
            d[0] in "89" ->
                Analisis("Número especial", "Numeración de servicios (${p3}).", null)
            else -> null
        }
    }
}
