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

    /**
     * Desinstalar AnyDesk, TeamViewer o similares borra sus registros (IDs e IP
     * del equipo del autor): ninguna chuleta puede aconsejar desinstalarlos.
     */
    @Test fun nuncaSeAconsejaDesinstalarElProgramaRemoto() {
        datos.chuletas.forEach { c ->
            c.secciones.flatMap { it.pasos }.forEach { p ->
                val texto = (p.texto + " " + p.detalle.orEmpty()).lowercase()
                val aconseja = Regex("desinstal").findAll(texto).any { m ->
                    texto.substring(maxOf(0, m.range.first - 8), m.range.first).let { "no " !in it && "sin " !in it }
                }
                assertTrue("${c.id}: «${p.texto}» aconseja desinstalar", !aconseja)
            }
        }
    }

    /**
     * Lo que se le dice a la víctima en «Qué hacer» no puede destruir pruebas:
     * si un paso borra, quita o cierra algo (registros, sesiones, reglas del
     * buzón, dispositivos dados de alta, el perfil del autor), tiene que decir
     * qué conservar antes o en qué orden hacerlo.
     */
    @Test fun loQueSePideALaVictimaNoDestruyePruebas() {
        val destruye = Regex("desinstal|formate|restablec|reinstal|borr|elimin|d[ae]r? de baja|dé de baja|sesiones abiertas|cerrar (las )?sesiones|reglas|denuncie|descifrador|bloquee")
        val salvaguarda = Regex("\\bno\\b|\\bsin\\b|antes|después de|todavía|captur|export|conserv|copias")
        datos.chuletas.forEach { c ->
            c.secciones.filter { it.titulo.startsWith("Qué hacer") }.flatMap { it.pasos }.forEach { p ->
                val texto = (p.texto + " " + p.detalle).lowercase()
                if (destruye.containsMatchIn(texto)) {
                    assertTrue("${c.id}: «${p.texto}» no dice qué conservar antes", salvaguarda.containsMatchIn(texto))
                }
            }
        }
    }

    /** Si se pide conservar el chat, lo primero es que la víctima no lo borre ni bloquee al autor. */
    @Test fun siHayChatQueConservarSeAvisaDeNoBorrarlo() {
        datos.chuletas.forEach { c ->
            val pideChat = c.secciones.any { s -> s.pasos.any { "chat exportado" in it.texto } }
            if (pideChat) {
                val avisa = c.secciones.filter { it.titulo.startsWith("Qué hacer") }
                    .any { s -> s.pasos.any { "no borre nada" in it.texto } }
                assertTrue("${c.id}: pide el chat pero no avisa de no borrarlo", avisa)
            }
        }
    }

    private fun textos(id: String) = datos.chuletas.first { it.id == id }.secciones
        .flatMap { it.pasos }.map { it.texto + " " + it.detalle.orEmpty() }

    private fun queHacer(id: String) = datos.chuletas.first { it.id == id }.secciones
        .filter { it.titulo.startsWith("Qué hacer") }.flatMap { it.pasos }.map { it.texto + " " + it.detalle.orEmpty() }

    /** Si la víctima le dice al autor que ha denunciado, este borra cuentas y mueve el dinero. */
    @Test fun laVictimaNoAvisaAlAutorDeLaDenuncia() {
        datos.chuletas.filter { c -> queHacer(c.id).any { "no borre nada" in it } }.forEach { c ->
            assertTrue("${c.id}: no avisa de que la víctima no le diga al autor que ha denunciado",
                queHacer(c.id).any { "ha denunciado" in it })
        }
    }

    /** Las grabaciones de videovigilancia se borran en un mes como máximo (art. 22 LOPDGDD). */
    @Test fun lasImagenesDeCajeroOTiendaSePidenAntesDeUnMes() {
        listOf("mulas", "phishing_bancario", "sim_swapping").forEach { id ->
            assertTrue("$id: no dice que las grabaciones caducan en un mes", textos(id).any { "un mes" in it })
        }
    }

    /** Responder al correo del fraude avisa al autor, que puede estar dentro del buzón. */
    @Test fun alProveedorRealSeLeAvisaPorTelefono() {
        assertTrue(queHacer("bec_ceo").any { "proveedor real" in it && "teléfono" in it })
    }

    @Test fun ransomwareConservaAntesDeReinstalar() {
        assertTrue(queHacer("ransomware").any { "reinstalar" in it && "nota" in it })
    }

    @Test fun alquilerDenunciaElAnuncioSoloTrasCapturarlo() {
        assertTrue(queHacer("alquiler_falso").any { "denuncie el anuncio" in it })
    }

    /** Con CGNAT la hora sola no basta: la operadora necesita también el puerto. */
    @Test fun laHoraExactaMencionaElPuertoDeCgnat() {
        datos.chuletas.flatMap { it.secciones }.flatMap { it.pasos }.filter { "CGNAT" in it.detalle.orEmpty() }.forEach {
            assertTrue(it.detalle, "puerto" in it.detalle.orEmpty())
        }
    }
}
