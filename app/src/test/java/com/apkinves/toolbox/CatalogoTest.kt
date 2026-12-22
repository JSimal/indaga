package com.apkinves.toolbox

import com.apkinves.toolbox.ui.CATEGORIAS
import com.apkinves.toolbox.ui.TOOLS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Portada por tareas: grupos, orden y reparto de las herramientas clave. */
class CatalogoTest {
    private val grupos = CATEGORIAS.map { it.first }
    private fun grupoDe(ruta: String) = TOOLS.first { it.route == ruta }.category

    @Test fun todaHerramientaTieneGrupo() {
        TOOLS.forEach { assertTrue("${it.title} → ${it.category}", it.category in grupos) }
    }

    @Test fun ningunGrupoVacio() {
        grupos.forEach { g -> assertTrue(g, TOOLS.any { it.category == g }) }
    }

    @Test fun ordenDeGrupos() {
        assertEquals(
            listOf(
                "Atender una denuncia", "Dinero", "Personas y cuentas", "Web, dominios e IP",
                "Archivos e imágenes", "El caso", "Utilidades", "Laboratorio (sensores del móvil)",
            ),
            grupos,
        )
    }

    @Test fun repartoClave() {
        listOf("currency", "chuletas", "evidence", "ocr").forEach { assertEquals(it, "Atender una denuncia", grupoDe(it)) }
        listOf("wallet", "validators").forEach { assertEquals(it, "Dinero", grupoDe(it)) }
        listOf("local_net", "nfc").forEach { assertEquals(it, "Laboratorio (sensores del móvil)", grupoDe(it)) }
        listOf("history", "name_generator").forEach { assertEquals(it, "El caso", grupoDe(it)) }
    }
}
