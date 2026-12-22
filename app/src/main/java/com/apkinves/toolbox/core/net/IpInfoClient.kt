package com.apkinves.toolbox.core.net

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL

@Serializable
data class IpInfo(
    val status: String = "",
    val message: String = "",
    val query: String = "",
    val country: String = "",
    val countryCode: String = "",
    val regionName: String = "",
    val city: String = "",
    val zip: String = "",
    val lat: Double = 0.0,
    val lon: Double = 0.0,
    val timezone: String = "",
    val isp: String = "",
    val org: String = "",
    val `as`: String = "",
    val proxy: Boolean = false,
    val hosting: Boolean = false,
    val mobile: Boolean = false,
)

/**
 * ip-api.com: API HTTP gratuita, sin registro ni API key, ~45 req/min.
 */
object IpInfoClient {

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * ip-api.com primero: es la única fuente gratuita que dice si una IP es de
     * proxy/VPN, centro de datos o red móvil, pero solo va por http. Si falla,
     * ipwho.is (https), que da ubicación y proveedor pero no esas marcas: en ese
     * caso quedan en false y no se afirma nada sobre ellas.
     */
    suspend fun lookup(ip: String): IpInfo = withContext(Dispatchers.IO) {
        try {
            ipApi(ip)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            if (ip.isBlank()) throw e // «mi IP»: ipwho.is no la necesita, pero el respaldo es para consultas de terceros
            ipwho(ip)
        }
    }

    private fun ipApi(ip: String): IpInfo {
        val fields = "status,message,query,country,countryCode,regionName,city,zip,lat,lon," +
            "timezone,isp,org,as,proxy,hosting,mobile"
        val conn = NetClient.openConnection("http://ip-api.com/json/$ip?fields=$fields")
        conn.connectTimeout = 7000
        conn.readTimeout = 7000
        try {
            return json.decodeFromString(IpInfo.serializer(), conn.inputStream.bufferedReader().readText())
        } finally {
            conn.disconnect()
        }
    }

    private fun ipwho(ip: String): IpInfo {
        val conn = NetClient.openConnection("https://ipwho.is/$ip")
        conn.connectTimeout = 7000
        conn.readTimeout = 7000
        try {
            return desdeIpwho(conn.inputStream.bufferedReader().readText())
        } finally {
            conn.disconnect()
        }
    }

    @kotlinx.serialization.Serializable
    private data class Ipwho(
        val success: Boolean = false,
        val message: String = "",
        val ip: String = "",
        val country: String = "",
        val country_code: String = "",
        val region: String = "",
        val city: String = "",
        val postal: String = "",
        val latitude: Double = 0.0,
        val longitude: Double = 0.0,
        val connection: Conexion = Conexion(),
        val timezone: Zona = Zona(),
    ) {
        @kotlinx.serialization.Serializable data class Conexion(val asn: Long = 0, val org: String = "", val isp: String = "")
        @kotlinx.serialization.Serializable data class Zona(val id: String = "")
    }

    /** Respuesta de ipwho.is al formato de ip-api (sin marcas de proxy/hosting/móvil). */
    internal fun desdeIpwho(cuerpo: String): IpInfo {
        val w = json.decodeFromString(Ipwho.serializer(), cuerpo)
        if (!w.success) return IpInfo(status = "fail", message = w.message)
        return IpInfo(
            status = "success", query = w.ip, country = w.country, countryCode = w.country_code,
            regionName = w.region, city = w.city, zip = w.postal, lat = w.latitude, lon = w.longitude,
            timezone = w.timezone.id, isp = w.connection.isp, org = w.connection.org,
            `as` = if (w.connection.asn > 0) "AS${w.connection.asn} ${w.connection.org}".trim() else "",
        )
    }
}
