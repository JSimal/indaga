package com.apkinves.toolbox

import com.apkinves.toolbox.data.Chuletas
import com.apkinves.toolbox.ui.Routes
import kotlinx.serialization.json.Json
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.lang.reflect.Modifier

/**
 * Valida el chuletas.json que viaja en el APK y que se sirve desde GitHub:
 * se edita a mano, así que un error de formato o una ruta mal escrita tiene
 * que saltar aquí y no en el móvil de un compañero.
 */
class ChuletasTest {
    private val datos = Json.decodeFromString(Chuletas.serializer(), File("src/main/assets/chuletas.json").readText())

    private val rutas = Routes::class.java.declaredFields
        .filter { Modifier.isStatic(it.modifiers) && it.type == String::class.java }
        .map { it.isAccessible = true; it.get(null) as String }
        .toSet()

    @Test fun cabeceraYContenido() {
        assertTrue(Regex("\\d{4}-\\d{2}-\\d{2}").matches(datos.actualizado))
        assertTrue(datos.aviso.isNotBlank())
        assertTrue(datos.chuletas.isNotEmpty())
        assertTrue("ids repetidos", datos.chuletas.map { it.id }.toSet().size == datos.chuletas.size)
    }

    @Test fun cadaChuletaEstaCompleta() {
        datos.chuletas.forEach { c ->
            assertTrue(c.id, c.titulo.isNotBlank() && c.secciones.isNotEmpty())
            assertTrue("${c.id}: estado ${c.estado}", c.estado in setOf("borrador", "revisada"))
            if (!c.esBorrador) assertTrue("${c.id}: revisada sin fecha", Regex("\\d{4}-\\d{2}-\\d{2}").matches(c.revisada))
            c.secciones.forEach { s ->
                assertTrue("${c.id}/${s.titulo}", s.titulo.isNotBlank() && s.pasos.isNotEmpty())
                s.pasos.forEach { p -> assertTrue("${c.id}: paso vacío", p.texto.isNotBlank()) }
            }
        }
    }

    @Test fun lasAccionesLlevanARutasQueExisten() {
        assertTrue(rutas.contains("wallet"))
        datos.chuletas.flatMap { c -> c.secciones.flatMap { s -> s.pasos.mapNotNull { it.accion } } }.forEach { a ->
            assertTrue("ruta inexistente: ${a.ruta}", a.ruta in rutas)
        }
    }
}
