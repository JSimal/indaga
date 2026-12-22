package com.apkinves.toolbox.core.net

import com.apkinves.toolbox.core.util.CoordinateConverter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

@Serializable
private data class OverpassTags(
    val name: String? = null,
    val operator: String? = null,
    val brand: String? = null,
)

@Serializable
private data class OverpassElement(
    val lat: Double? = null,
    val lon: Double? = null,
    val tags: OverpassTags = OverpassTags(),
)

@Serializable
private data class OverpassResponse(val elements: List<OverpassElement> = emptyList())

/**
 * Cajeros automáticos vía OpenStreetMap (Overpass API): datos de comunidad,
 * gratis y sin registro. La cobertura depende de lo mapeada que esté la zona.
 */
object AtmFinderClient {

    data class Atm(val name: String, val distanceKm: Double, val lat: Double, val lon: Double)

    /** Servidores públicos de Overpass, en orden: el principal se satura a menudo. */
    private val SERVIDORES = listOf(
        "https://overpass-api.de/api/interpreter",
        "https://overpass.private.coffee/api/interpreter",
        "https://overpass.kumi.systems/api/interpreter",
    )

    /** Prueba cada servidor en orden y devuelve el primero que responda bien. */
    internal suspend fun <T> primeroQueResponda(servidores: List<String>, intento: suspend (String) -> T): T {
        for (s in servidores) {
            try {
                return intento(s)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                // Esperado: servidor saturado o caído; se prueba el siguiente.
            }
        }
        error("Los servidores de OpenStreetMap están saturados ahora mismo. Prueba en unos minutos; el mapa sigue funcionando.")
    }

    suspend fun findNearby(lat: Double, lon: Double, radiusMeters: Int = 1500): Result<List<Atm>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val query = "[out:json][timeout:15];node[\"amenity\"=\"atm\"](around:$radiusMeters,$lat,$lon);out body;"
                val encoded = URLEncoder.encode(query, "UTF-8")
                val parsed = primeroQueResponda(SERVIDORES) { servidor ->
                    val conn = NetClient.openConnection("$servidor?data=$encoded")
                    conn.connectTimeout = 10000
                    conn.readTimeout = 15000
                    val body = try {
                        if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
                        conn.inputStream.bufferedReader().readText()
                    } finally {
                        conn.disconnect()
                    }
                    // Un servidor saturado puede responder 200 con una página HTML de error: eso no vale.
                    Json { ignoreUnknownKeys = true }.decodeFromString(OverpassResponse.serializer(), body)
                }
                parsed.elements
                    .filter { it.lat != null && it.lon != null }
                    .map {
                        val name = it.tags.operator ?: it.tags.brand ?: it.tags.name ?: "Cajero sin identificar"
                        Atm(name, CoordinateConverter.distanceKm(lat, lon, it.lat!!, it.lon!!), it.lat, it.lon)
                    }
                    .sortedBy { it.distanceKm }
            }
        }
}
