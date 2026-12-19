package com.apkinves.toolbox

import com.apkinves.toolbox.core.net.FiltracionesClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FiltracionesTest {
    // Recorte real de https://haveibeenpwned.com/api/v3/breaches?domain=adobe.com (campos que se usan + alguno de más).
    private val adobe = """[{"Name":"Adobe","Title":"Adobe","Domain":"adobe.com","BreachDate":"2013-10-04",
        "AddedDate":"2013-12-04T00:00:00Z","PwnCount":152445165,"Description":"In October 2013 <a href=\"x\">...</a>",
        "DataClasses":["Email addresses","Password hints","Passwords","Usernames"],"IsVerified":true,"IsSensitive":false,
        "IsFabricated":false,"LogoPath":"https://x/Adobe.png"}]"""

    @Test fun leeLasFiltracionesDelDominio() {
        val l = FiltracionesClient.leer(adobe)
        assertEquals(1, l.size)
        val f = l[0]
        assertEquals("Adobe", f.titulo)
        assertEquals("2013-10-04", f.fecha)
        assertEquals(152445165L, f.cuentas)
        assertEquals(listOf("Email addresses", "Password hints", "Passwords", "Usernames"), f.datos)
        assertTrue(f.verificada)
    }

    @Test fun sinFiltracionesEsListaVacia() {
        assertTrue(FiltracionesClient.leer("[]").isEmpty())
    }

    @Test fun traduceLosTiposDeDatoConocidos() {
        assertEquals("correos", FiltracionesClient.tipoDato("Email addresses"))
        assertEquals("contraseñas", FiltracionesClient.tipoDato("Passwords"))
        assertEquals("teléfonos", FiltracionesClient.tipoDato("Phone numbers"))
        assertEquals("Spoken languages", FiltracionesClient.tipoDato("Spoken languages")) // desconocido: tal cual
    }

    @Test fun enlaceDirectoAlCorreo() {
        assertEquals(
            "https://haveibeenpwned.com/account/nombre.apellido%2Bx%40ejemplo.es",
            FiltracionesClient.urlCorreo("  Nombre.Apellido+x@Ejemplo.es "),
        )
    }

    @Test fun losCorreosGratuitosNoTienenFiltracionDeDominio() {
        assertFalse(FiltracionesClient.dominioConSentido("gmail.com"))
        assertFalse(FiltracionesClient.dominioConSentido("Hotmail.ES"))
        assertFalse(FiltracionesClient.dominioConSentido("protonmail.com"))
        assertTrue(FiltracionesClient.dominioConSentido("empresa-ejemplo.es"))
    }
}
