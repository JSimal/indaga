package com.apkinves.toolbox

import com.apkinves.toolbox.core.util.IdentifierDetector
import com.apkinves.toolbox.core.util.TelefonoEs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tipo de línea por el Plan Nacional de Numeración (sin conexión). */
class TelefonoEsTest {
    private fun tipo(n: String) = TelefonoEs.analizar(n)?.tipo

    @Test fun moviles() {
        assertEquals("Móvil", tipo("612345678"))
        assertEquals("Móvil", tipo("+34 711 234 567"))
    }

    @Test fun fijoGeografico() = assertEquals("Fijo", tipo("915551234"))

    @Test fun numeroPersonal() = assertTrue(tipo("702123456")!!.startsWith("Número personal"))

    @Test fun gratuitos() {
        assertTrue(tipo("900123456")!!.startsWith("Gratuito"))
        assertTrue(tipo("800123456")!!.startsWith("Gratuito"))
    }

    @Test fun tarificacionAdicionalAvisa() {
        listOf("803123456", "806123456", "807123456", "905123456").forEach {
            val a = TelefonoEs.analizar(it)!!
            assertTrue(it, a.tipo.startsWith("Tarificación adicional"))
            assertTrue(it, a.aviso != null)
        }
    }

    @Test fun costeCompartido() {
        assertTrue(tipo("901123456")!!.contains("901"))
        assertTrue(tipo("902123456")!!.contains("902"))
    }

    @Test fun corporativoYM2M() {
        assertTrue(tipo("512345678")!!.startsWith("Red corporativa"))
        assertTrue(tipo("590123456")!!.startsWith("Máquina a máquina"))
    }

    @Test fun noEspanolONoNueveCifras() {
        assertNull(TelefonoEs.analizar("+44 7700 900123"))
        assertNull(TelefonoEs.analizar("61234567"))
    }

    @Test fun elDetectorLoMuestra() {
        val d = IdentifierDetector.detectar("806 123 456").first { it.tipo == "Teléfono" }
        assertTrue(d.datos.any { (k, v) -> k == "Tipo de línea" && v.startsWith("Tarificación adicional") })
        assertTrue(d.datos.any { (k, _) -> k == "Aviso" })
    }
}
