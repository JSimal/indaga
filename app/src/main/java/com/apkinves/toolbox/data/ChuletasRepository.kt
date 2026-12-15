package com.apkinves.toolbox.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Enlace de un paso a una herramienta de la app (ruta de Routes + dato precargado opcional). */
@Serializable
data class AccionChuleta(val texto: String, val ruta: String, val valor: String = "")

@Serializable
data class PasoChuleta(val texto: String, val detalle: String = "", val accion: AccionChuleta? = null)

@Serializable
data class SeccionChuleta(val titulo: String, val pasos: List<PasoChuleta> = emptyList())

@Serializable
data class Chuleta(
    val id: String,
    val titulo: String,
    val resumen: String = "",
    /** "borrador" mientras no la haya revisado alguien con experiencia; "revisada" después. */
    val estado: String = "borrador",
    /** AAAA-MM-DD de la última revisión; vacío si no se ha revisado. */
    val revisada: String = "",
    val secciones: List<SeccionChuleta> = emptyList(),
) {
    val esBorrador get() = estado != "revisada"
}

@Serializable
data class Chuletas(
    val actualizado: String = "",
    val aviso: String = "",
    val chuletas: List<Chuleta> = emptyList(),
)

/**
 * Chuletas por tipo de delito: qué preguntar, qué hacer ya, qué conservar y a
 * quién pedir. Mismo mecanismo que el directorio «¿A quién requerir?»: el
 * JSON va en el APK (funciona sin red) y se actualiza desde `main` del repo
 * si allí hay uno con `actualizado` más reciente.
 *
 * El repositorio es público: solo pautas genéricas, nunca procedimientos
 * internos ni datos de casos. Lo marcado como borrador no está revisado.
 */
class ChuletasRepository(context: Context) {

    private val appContext = context.applicationContext
    private val cache = File(appContext.filesDir, ASSET)
    private val json = Json { ignoreUnknownKeys = true }

    fun cargarLocal(): Chuletas {
        val delApk = runCatching {
            appContext.assets.open(ASSET).bufferedReader().use { json.decodeFromString(Chuletas.serializer(), it.readText()) }
        }.getOrDefault(Chuletas())
        val guardado = runCatching {
            if (cache.exists()) json.decodeFromString(Chuletas.serializer(), cache.readText()) else null
        }.getOrNull()
        return if (guardado != null && guardado.actualizado > delApk.actualizado) guardado else delApk
    }

    suspend fun actualizarDesdeRed(actual: Chuletas): Chuletas? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = com.apkinves.toolbox.core.net.NetClient.openConnection(REMOTE_URL)
            conn.connectTimeout = 6000
            conn.readTimeout = 6000
            val body = try {
                if (conn.responseCode !in 200..299) error("status ${conn.responseCode}")
                conn.inputStream.bufferedReader().readText()
            } finally {
                conn.disconnect()
            }
            val remoto = json.decodeFromString(Chuletas.serializer(), body)
            if (remoto.chuletas.isNotEmpty() && remoto.actualizado > actual.actualizado) {
                cache.writeText(body)
                remoto
            } else {
                null
            }
        }.getOrNull()
    }

    companion object {
        const val ASSET = "chuletas.json"
        const val REMOTE_URL = "https://raw.githubusercontent.com/JSimal/indaga/main/app/src/main/assets/chuletas.json"
    }
}
