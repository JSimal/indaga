package com.apkinves.toolbox

import com.apkinves.toolbox.core.net.AtmFinderClient
import com.apkinves.toolbox.core.net.IpInfoClient
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Servidores de respaldo: Overpass (cajeros) y geolocalización de IP. */
class RespaldosTest {
    @Test fun overpassPasaAlSiguienteServidor() = runBlocking {
        val probados = mutableListOf<String>()
        val r = AtmFinderClient.primeroQueResponda(listOf("a", "b", "c")) { s ->
            probados += s
            if (s == "a") error("502 saturado") else "ok-$s"
        }
        assertEquals("ok-b", r)
        assertEquals(listOf("a", "b"), probados)
    }

    @Test fun overpassTodosCaidosDaMensajeClaro() = runBlocking {
        val e = runCatching { AtmFinderClient.primeroQueResponda(listOf("a", "b")) { error("x") } }.exceptionOrNull()
        assertTrue(e?.message.orEmpty().contains("saturados"))
    }

    @Test fun ipwhoSeTraduceAIpInfo() {
        val i = IpInfoClient.desdeIpwho(
            """{"ip":"1.1.1.1","success":true,"country":"Australia","country_code":"AU","region":"Queensland","city":"Brisbane",
            "latitude":-27.4,"longitude":153.0,"connection":{"asn":13335,"org":"Cloudflare, Inc.","isp":"Cloudflare, Inc."},
            "timezone":{"id":"Australia/Brisbane"}}""",
        )
        assertEquals("success", i.status)
        assertEquals("Brisbane", i.city)
        assertEquals("Cloudflare, Inc.", i.isp)
        assertEquals("AS13335 Cloudflare, Inc.", i.`as`)
        assertFalse("sin datos de proxy no se afirma nada", i.proxy || i.hosting || i.mobile)
    }

    @Test fun ipwhoSinExitoEsFallo() {
        assertEquals("fail", IpInfoClient.desdeIpwho("""{"success":false,"message":"Invalid IP address"}""").status)
    }
}
