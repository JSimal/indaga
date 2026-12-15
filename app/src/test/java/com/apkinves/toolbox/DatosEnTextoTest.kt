package com.apkinves.toolbox

import com.apkinves.toolbox.core.util.DatosEnTexto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Texto como el que devuelve el OCR de capturas de justificantes y chats. */
class DatosEnTextoTest {
    private fun tipos(t: String) = DatosEnTexto.extraer(t).map { it.tipo to it.valor.replace(" ", "") }

    @Test fun justificanteDeTransferencia() {
        val r = tipos(
            """
            Transferencia realizada
            Beneficiario: JUAN PEREZ
            IBAN destino: ES91 2100 0418 4502 0005 1332.
            Importe: 1.500,00 EUR  Fecha: 12/03/2026 10:41
            Concepto: inversion
            """.trimIndent()
        )
        assertTrue(r.toString(), "IBAN" to "ES9121000418450200051332" in r)
        // El IBAN no aparece además troceado como teléfono.
        assertFalse(r.toString(), r.any { it.first == "Teléfono" })
    }

    @Test fun chatConWalletTelefonoYEnlace() {
        val r = tipos(
            """
            Agente Laura: envía los USDT (red TRC20) a esta dirección:
            TQn9Y2khEsLJW1ChVWFMSMeRDow5KcbLSE,
            y si tienes dudas llámame al +34 612 345 678 o entra en https://cripto-invest.example.com/panel
            """.trimIndent()
        )
        assertTrue(r.toString(), "Dirección de criptomonedas" to "TQn9Y2khEsLJW1ChVWFMSMeRDow5KcbLSE" in r)
        assertTrue(r.toString(), r.any { it.first == "Teléfono" && it.second == "+34612345678" })
        assertTrue(r.toString(), r.any { it.first.startsWith("Enlace") })
        // Orden: la wallet antes que el teléfono y el enlace.
        assertEquals("Dirección de criptomonedas", DatosEnTexto.extraer(
            "llama al 612345678 o paga a TQn9Y2khEsLJW1ChVWFMSMeRDow5KcbLSE").first().tipo)
    }

    @Test fun ibanConUnCaracterMalLeidoSaleInvalido() {
        val d = DatosEnTexto.extraer("IBAN ES91 2100 0418 4502 0005 1333").first { it.tipo == "IBAN" }
        assertEquals("INVALIDO", d.estado.name)
    }

    @Test fun ruidoNoSeConvierteEnDominios() {
        val r = tipos("Total.importe pendiente.pago Sr.Garcia hola.que tal")
        assertFalse(r.toString(), r.any { it.first == "Dominio" })
        assertTrue(tipos("visita banco-falso.es ya").any { it == "Dominio" to "banco-falso.es" })
    }

    @Test fun textoSinDatos() {
        assertTrue(DatosEnTexto.extraer("Hola, ¿qué tal? Nos vemos mañana a las 10.").isEmpty())
    }
}
