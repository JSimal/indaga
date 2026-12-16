package com.apkinves.toolbox

import com.apkinves.toolbox.core.util.NameGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lo que puede salir como nombre de operación: una palabra latina que se pueda pronunciar. */
class NombresOperacionTest {
    private fun v(t: String, original: String = "tormenta") = NameGenerator.nombreValido(t, original)

    @Test fun aceptaPalabrasNormales() {
        assertEquals("Sturm", v("Sturm"))
        assertEquals("Myrsky", v("myrsky"))         // la y cuenta como vocal
        assertEquals("Schmerz", v("Schmerz", "dolor")) // «sch» es un solo sonido
        assertEquals("Ekaitza", v("ekaitza"))
    }

    @Test fun quitaAcentosYLetrasEspeciales() {
        assertEquals("Tempesta", v("tempèsta"))
        assertEquals("Stoermen", v("Stœrmen"))
    }

    @Test fun rechazaCirilicoYOtrosAlfabetos() {
        assertNull(v("Буря"))
        assertNull(v("Bурa"))   // mezcla latino y cirílico
        assertNull(v("θύελλα"))
    }

    @Test fun rechazaLoImpronunciable() {
        assertNull(v("Sztrm"))      // sin vocales
        assertNull(v("Krwprz"))
        assertNull(v("Przczyk"))    // cuatro consonantes seguidas
        assertNull(v("Aaaargh"))    // la misma letra tres veces
        assertNull(v("Xq"))         // demasiado corta
    }

    @Test fun rechazaVariasPalabrasYSimbolos() {
        assertNull(v("gran tormenta"))
        assertNull(v("storm-wind"))
        assertNull(v("Sturm2"))
    }

    @Test fun rechazaLaPalabraSinTraducir() {
        assertNull(v("Tormenta", "tormenta"))
    }

    @Test fun sinIdiomasDeLetrasRaras() {
        val codigos = NameGenerator.LANGUAGES.map { it.code }.toSet()
        listOf("vi", "pl", "cs", "hr", "tr", "hu", "lv", "lt", "ro", "mt", "is", "sk", "sl", "eo", "cy", "ga", "gd", "az", "uz", "sq", "bs")
            .forEach { assertTrue("$it sigue en la lista", it !in codigos) }
        assertTrue("de" in codigos && "fi" in codigos && "eu" in codigos)
    }
}
