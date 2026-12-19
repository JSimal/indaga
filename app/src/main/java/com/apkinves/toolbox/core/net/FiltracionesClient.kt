package com.apkinves.toolbox.core.net

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.URLEncoder

/**
 * Filtraciones conocidas por Have I Been Pwned.
 *
 * - Por DOMINIO: catálogo público de HIBP (`/api/v3/breaches?domain=`), gratis y
 *   sin clave; se consulta desde la app, por [NetClient] (proxy si está activo).
 *   Dice qué filtraciones ha sufrido ese servicio, NO si un correo concreto está en ellas.
 * - Por CORREO: la API exige clave de pago, así que se abre la web de HIBP con
 *   el correo ya puesto ([urlCorreo]); la consulta la hace el navegador.
 */
object FiltracionesClient {

    data class Filtracion(
        val titulo: String,
        val fecha: String,
        val cuentas: Long,
        val datos: List<String>,
        val verificada: Boolean,
    )

    @Serializable
    private data class Breach(
        val Title: String = "",
        val Name: String = "",
        val BreachDate: String = "",
        val PwnCount: Long = 0,
        val DataClasses: List<String> = emptyList(),
        val IsVerified: Boolean = false,
    )

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun porDominio(dominio: String): Result<List<Filtracion>> = withContext(Dispatchers.IO) {
        runCatching {
            val d = URLEncoder.encode(dominio.trim().lowercase(), "UTF-8")
            val conn = NetClient.openConnection("https://haveibeenpwned.com/api/v3/breaches?domain=$d")
            conn.connectTimeout = 10000
            conn.readTimeout = 15000
            conn.setRequestProperty("User-Agent", "INDAGA") // HIBP rechaza peticiones sin User-Agent
            try {
                if (conn.responseCode !in 200..299) error("Have I Been Pwned respondió HTTP ${conn.responseCode}")
                leer(conn.inputStream.bufferedReader().readText())
            } finally {
                conn.disconnect()
            }
        }
    }

    fun leer(respuesta: String): List<Filtracion> =
        json.decodeFromString<List<Breach>>(respuesta).map {
            Filtracion(it.Title.ifBlank { it.Name }, it.BreachDate, it.PwnCount, it.DataClasses, it.IsVerified)
        }.sortedByDescending { it.fecha }

    /** Web de HIBP con el correo ya puesto: se abre en el navegador y la consulta sale sola. */
    fun urlCorreo(correo: String): String =
        "https://haveibeenpwned.com/account/" + URLEncoder.encode(correo.trim().lowercase(), "UTF-8")

    /**
     * En correos gratuitos (gmail, hotmail…) las filtraciones «del dominio» serían las
     * del propio proveedor y no dicen nada de esa persona: no se muestran.
     */
    fun dominioConSentido(dominio: String): Boolean = dominio.trim().lowercase() !in CORREO_GRATUITO

    private val CORREO_GRATUITO = setOf(
        "gmail.com", "googlemail.com", "hotmail.com", "hotmail.es", "outlook.com", "outlook.es", "live.com", "live.es",
        "msn.com", "yahoo.com", "yahoo.es", "ymail.com", "icloud.com", "me.com", "mac.com", "aol.com", "gmx.com", "gmx.es",
        "gmx.net", "protonmail.com", "proton.me", "pm.me", "tutanota.com", "tuta.io", "yandex.com", "yandex.ru", "mail.ru",
        "zoho.com", "telefonica.net", "terra.es",
    )

    /** Tipos de dato de HIBP en castellano; los no previstos se dejan tal cual. */
    fun tipoDato(clase: String): String = TIPOS[clase] ?: clase

    private val TIPOS = mapOf(
        "Email addresses" to "correos",
        "Passwords" to "contraseñas",
        "Password hints" to "pistas de contraseña",
        "Usernames" to "usuarios",
        "Names" to "nombres",
        "Phone numbers" to "teléfonos",
        "Physical addresses" to "direcciones postales",
        "Dates of birth" to "fechas de nacimiento",
        "IP addresses" to "IPs",
        "Genders" to "sexo",
        "Geographic locations" to "ubicaciones",
        "Credit cards" to "tarjetas",
        "Partial credit card data" to "datos parciales de tarjeta",
        "Bank account numbers" to "cuentas bancarias",
        "Government issued IDs" to "documentos de identidad",
        "Social media profiles" to "perfiles en redes",
        "Job titles" to "puestos de trabajo",
        "Employers" to "empresas",
        "Security questions and answers" to "preguntas de seguridad",
        "Auth tokens" to "tokens de sesión",
        "Device information" to "datos del dispositivo",
        "Purchases" to "compras",
        "Private messages" to "mensajes privados",
        "Website activity" to "actividad en la web",
    )
}
