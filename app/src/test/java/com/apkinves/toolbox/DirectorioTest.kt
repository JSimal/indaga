package com.apkinves.toolbox

import com.apkinves.toolbox.core.util.PreservationRequest
import com.apkinves.toolbox.data.Directory
import com.apkinves.toolbox.data.Firmante
import kotlinx.serialization.json.Json
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Directorio y petición de conservación: que nada de lo que dicen haga perder pruebas. */
class DirectorioTest {
    private val dir = Json { ignoreUnknownKeys = true }
        .decodeFromString(Directory.serializer(), File("src/main/assets/directorio.json").readText())

    @Test fun redesYMensajeriaAvisanDeNoDenunciarElPerfilAntes() {
        dir.entradas.filter { it.tipo == "Redes sociales" || it.tipo == "Mensajería" }.forEach { e ->
            assertTrue("${e.id}: no avisa de pedir la conservación antes de que la víctima denuncie el perfil",
                "denuncia el perfil" in e.notas)
        }
    }

    @Test fun mensajeriaCifradaRemiteAlMovilDeLaVictima() {
        listOf("whatsapp", "telegram").forEach { id ->
            val e = dir.entradas.first { it.id == id }
            assertTrue("$id: no dice que la víctima exporte el chat", "exporte el chat" in e.notas)
        }
    }

    @Test fun metaConservaSoloSiSeLePide() {
        assertTrue(dir.entradas.first { it.id == "meta" }.conservacion.startsWith("Si se les pide"))
    }

    @Test fun laPeticionCubreQueElAutorBorreLaCuenta() {
        val e = dir.entradas.first { it.id == "meta" }
        val d = PreservationRequest.Datos("https://www.facebook.com/ejemplo", "1/2026", "estafa", Firmante("", "", "", ""))
        assertTrue("incluso si la cuenta se elimina" in PreservationRequest.texto(e, d, PreservationRequest.Idioma.ES))
        assertTrue("even if the account is deleted" in PreservationRequest.texto(e, d, PreservationRequest.Idioma.EN))
    }

    /** En WhatsApp o Telegram no hay URL de perfil: lo que se captura es el número o el usuario. */
    @Test fun elAvisoDeCapturarNoExigeUnaUrl() {
        dir.entradas.filter { "denuncia el perfil" in it.notas }.forEach { e ->
            assertTrue("${e.id}: el aviso pide solo la URL", "número" in e.notas.substringAfter("denuncia el perfil"))
        }
    }

    /** La titularidad de un número la puede pedir la Policía Judicial sin auto (art. 588 ter m LECrim). */
    @Test fun operadoraDistingueTitularidadDeTrafico() {
        assertTrue("588 ter m" in dir.entradas.first { it.id == "operadora_es" }.notas)
    }
}
