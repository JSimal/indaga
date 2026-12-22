package com.apkinves.toolbox

import com.apkinves.toolbox.core.ficha.FichaDato
import com.apkinves.toolbox.core.ficha.Fuentes
import com.apkinves.toolbox.core.net.FiltracionesClient
import com.apkinves.toolbox.core.net.InternetDbClient
import com.apkinves.toolbox.core.net.IpInfo
import com.apkinves.toolbox.core.net.RdapSummary
import com.apkinves.toolbox.core.net.WalletClient
import com.apkinves.toolbox.core.util.IdentifierDetector
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FichaDatoTest {
    private open class Falsas : Fuentes {
        override suspend fun mx(dominio: String) = listOf("mx1.$dominio")
        override suspend fun filtraciones(dominio: String) = Result.success(
            listOf(FiltracionesClient.Filtracion("Ejemplo", "2020-01-01", 1000, listOf("Email addresses"), true)),
        )
        override suspend fun rdap(dominio: String) = Result.success(
            RdapSummary(null, null, "Registrador Ejemplo", "ES", emptyList(), "2024-05-01T00:00:00Z", "2026-05-01T00:00:00Z", null, listOf("ns1.ejemplo.net"), ""),
        )
        override suspend fun ips(dominio: String) = listOf("203.0.113.7")
        override suspend fun ip(ip: String) = Result.success(IpInfo(status = "success", country = "Países Bajos", city = "Ámsterdam", isp = "Hosting Ejemplo", hosting = true))
        override suspend fun internetDb(ip: String) = InternetDbClient.InternetDbInfo(ip, ports = listOf(443), hostnames = listOf("tienda-ejemplo.com"))
        override suspend fun wallet(direccion: String) = Result.success(WalletClient.Resumen(WalletClient.Red.TRON, listOf("Saldo USDT" to "10"), "https://x"))
    }

    private fun det(texto: String) = IdentifierDetector.detectar(texto).first()
    private fun ficha(texto: String, f: Fuentes = Falsas()) = runBlocking { FichaDato.consultar(det(texto), f) }

    @Test fun elPrimerBloqueDiceQueEs() {
        assertEquals("Qué es", ficha("ES9121000418450200051332").first().titulo)
    }

    @Test fun correoConFiltraciones() {
        val b = ficha("contacto@ejemplo-tienda.es")
        assertTrue(b.any { it.titulo.startsWith("Correo") && it.filas.any { (_, v) -> v.contains("mx1.") } })
        assertTrue(b.any { it.titulo.startsWith("Filtraciones") })
        assertTrue(b.flatMap { it.pivotes }.contains("ejemplo-tienda.es"))
    }

    @Test fun correoGratuitoSinFiltraciones() {
        assertTrue(ficha("alguien@gmail.com").none { it.titulo.startsWith("Filtraciones") })
    }

    @Test fun dominioConIpsComoPivotes() {
        val b = ficha("ejemplo-tienda.es")
        assertTrue(b.any { it.filas.any { (_, v) -> v == "Registrador Ejemplo" } })
        assertTrue(b.flatMap { it.pivotes }.contains("203.0.113.7"))
    }

    @Test fun ipConPivotesDeInternetDb() {
        val b = ficha("203.0.113.7")
        assertTrue(b.any { it.filas.any { (_, v) -> v == "Hosting Ejemplo" } })
        assertTrue(b.flatMap { it.pivotes }.contains("tienda-ejemplo.com"))
    }

    @Test fun walletConSaldo() {
        assertTrue(ficha("TQn9Y2khEsLJW1ChVWFMSMeRDow5KcbLSE").any { it.filas.contains("Saldo USDT" to "10") })
    }

    @Test fun fuenteCaidaNoCortaLasDemas() {
        val b = ficha("ejemplo-tienda.es", object : Falsas() {
            override suspend fun rdap(dominio: String): Result<RdapSummary> = Result.failure(java.io.IOException("timeout"))
        })
        assertNotNull(b.firstOrNull { it.error != null })
        assertTrue(b.any { it.titulo.startsWith("Filtraciones") })
    }

    @Test fun ibanSoloLocal() {
        val nadaDeRed = object : Fuentes {
            override suspend fun mx(dominio: String): List<String> = error("red")
            override suspend fun filtraciones(dominio: String): Result<List<FiltracionesClient.Filtracion>> = error("red")
            override suspend fun rdap(dominio: String): Result<RdapSummary> = error("red")
            override suspend fun ips(dominio: String): List<String> = error("red")
            override suspend fun ip(ip: String): Result<IpInfo> = error("red")
            override suspend fun internetDb(ip: String): InternetDbClient.InternetDbInfo? = error("red")
            override suspend fun wallet(direccion: String): Result<WalletClient.Resumen> = error("red")
        }
        assertEquals(1, ficha("ES9121000418450200051332", nadaDeRed).size)
    }

    @Test fun textoParaCasoLlevaElDato() {
        val d = det("203.0.113.7")
        val t = FichaDato.textoParaCaso(d, runBlocking { FichaDato.consultar(d, Falsas()) })
        assertTrue(t.contains("203.0.113.7") && t.contains("Hosting Ejemplo"))
    }
}
