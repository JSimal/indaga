package com.apkinves.toolbox

import com.apkinves.toolbox.core.util.IdentifierDetector
import com.apkinves.toolbox.core.util.IdentifierDetector.Estado
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IdentifierDetectorTest {
    private fun tipos(s: String) = IdentifierDetector.detectar(s).map { it.tipo }

    @Test fun iban() {
        val d = IdentifierDetector.detectar("ES91 2100 0418 4502 0005 1332").first()
        assertEquals("IBAN", d.tipo); assertEquals(Estado.VALIDO, d.estado)
        assertEquals(Estado.INVALIDO, IdentifierDetector.detectar("ES91 2100 0418 4502 0005 1333").first().estado)
    }
    @Test fun telefonoEspanol() = assertEquals("+34612345678", IdentifierDetector.detectar("612 345 678").first { it.tipo == "Teléfono" }.valor)
    @Test fun telefonoInternacional() = assertTrue("Teléfono" in tipos("+44 7700 900123"))
    @Test fun email() = assertEquals("Email", tipos("pepe@gmail.com").first())
    @Test fun dominio() = assertEquals(listOf("Dominio"), tipos("ejemplo.es"))
    @Test fun enlaceAcortado() = assertEquals("Enlace acortado", tipos("https://bit.ly/abc").first())
    @Test fun ipPrivada() = assertEquals(Estado.INVALIDO, IdentifierDetector.detectar("192.168.1.10").first().estado)
    @Test fun ipPublica() = assertEquals("Dirección IPv4", tipos("8.8.8.8").first())
    @Test fun walletTron() = assertEquals("Dirección de criptomonedas", tipos("TQn9Y2khEsLJW1ChVWFMSMeRDow5KcbLSE").first())
    @Test fun walletEth() = assertEquals(listOf("Dirección de criptomonedas"), tipos("0x742d35Cc6634C0532925a3b844Bc454e4438f44e"))
    @Test fun walletBtc() = assertTrue("Dirección de criptomonedas" in tipos("bc1qar0srrr7xfkvy5l643lydnw9re59gtzzwf5mdq"))
    @Test fun hash() = assertTrue("Hash de 64 caracteres" in tipos("a".repeat(64)))
    @Test fun nif() = assertEquals(Estado.VALIDO, IdentifierDetector.detectar("12345678Z").first().estado)
    @Test fun tarjeta() = assertTrue("Número de tarjeta" in tipos("4111 1111 1111 1111"))
    @Test fun usuario() = assertEquals(listOf("Nombre de usuario"), tipos("@pepito_99"))
    @Test fun nada() = assertTrue(tipos("hola que tal").isEmpty())
    @Test fun nombreHerramientaNoEsDato() = assertTrue(tipos("whois").isEmpty())
}
