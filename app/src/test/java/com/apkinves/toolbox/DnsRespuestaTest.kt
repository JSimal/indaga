package com.apkinves.toolbox

import com.apkinves.toolbox.core.net.DnsClient
import org.junit.Assert.assertEquals
import org.junit.Test

/** Lectura de respuestas DNS con nombres comprimidos (punteros, RFC 1035 §4.1.4). */
class DnsRespuestaTest {
    private fun nombre(vararg l: String): List<Int> = l.flatMap { listOf(it.length) + it.map(Char::code) } + 0

    @Test fun mxConNombreComprimido() {
        val p = mutableListOf(0x12, 0x34, 0x81, 0x80, 0, 1, 0, 1, 0, 0, 0, 0)
        p += nombre("adobe", "com"); p += listOf(0, 15, 0, 1)          // pregunta: adobe.com MX (empieza en 12)
        val rdata = listOf(0, 1) + listOf(2, 'm'.code, 'x'.code, 0xC0, 12) // pref 1, «mx» + puntero a adobe.com
        p += listOf(0xC0, 12, 0, 15, 0, 1, 0, 0, 0x0E, 0x10, 0, rdata.size) + rdata
        val r = DnsClient.parseResponse(p.map { it.toByte() }.toByteArray(), p.size)
        assertEquals("mx.adobe.com (preferencia 1)", r.single().value)
    }

    @Test fun nsSoloConPuntero() {
        val p = mutableListOf(0, 1, 0x81, 0x80, 0, 1, 0, 1, 0, 0, 0, 0)
        p += nombre("ejemplo", "es"); p += listOf(0, 2, 0, 1)
        p += listOf(0xC0, 12, 0, 2, 0, 1, 0, 0, 0, 60, 0, 2, 0xC0, 12)
        assertEquals("ejemplo.es", DnsClient.parseResponse(p.map { it.toByte() }.toByteArray(), p.size).single().value)
    }
}
