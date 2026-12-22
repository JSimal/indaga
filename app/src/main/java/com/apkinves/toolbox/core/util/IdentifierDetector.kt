package com.apkinves.toolbox.core.util

/**
 * «¿Qué tienes?»: reconoce qué tipo de dato ha pegado el usuario y propone
 * las herramientas que sirven para él.
 *
 * Solo afirma lo que se deduce del propio texto (formato, dígitos de
 * control, prefijos). Nunca inventa titulares, bancos ni operadoras: donde
 * haría falta consultar una fuente, lo dice y ofrece la herramienta.
 * Un mismo texto puede encajar en varios tipos (un hash de 64 caracteres
 * puede ser un TxID o un SHA-256): se devuelven todos, el más probable
 * primero.
 */
object IdentifierDetector {

    enum class Estado { VALIDO, INVALIDO, NEUTRO }

    /** Una acción: abrir una pantalla de la app (con el dato ya puesto) o una web externa. */
    data class Accion(val texto: String, val ruta: String? = null, val prefill: String? = null, val url: String? = null)

    data class Deteccion(
        val tipo: String,
        val valor: String,
        val estado: Estado,
        val datos: List<Pair<String, String>>,
        val acciones: List<Accion>,
    )

    // Rutas de la app (mismos valores que Routes, sin depender de la capa de UI).
    private const val R_UNIFIED = "unified"
    private const val R_VALIDATORS = "validators"
    private const val R_PHONE = "phone_prefix"
    private const val R_EMAIL = "email_verify"
    private const val R_URL = "url_expander"
    private const val R_USERNAME = "username_check"
    private const val R_VIN = "vin_decoder"
    private const val R_DIRECTORY = "directory"

    private val reEmail = Regex("^[A-Za-z0-9._%+-]+@([A-Za-z0-9-]+\\.)+[A-Za-z]{2,}$")
    private val reUrl = Regex("^(https?://|www\\.)\\S+$", RegexOption.IGNORE_CASE)
    private val reDominio = Regex("^([a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z]{2,24}$", RegexOption.IGNORE_CASE)
    private val reIpv4 = Regex("^((25[0-5]|2[0-4]\\d|1?\\d?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1?\\d?\\d)$")
    private val reIpv6 = Regex("^[0-9a-f:]{2,39}$", RegexOption.IGNORE_CASE)
    private val reIban = Regex("^[A-Z]{2}\\d{2}[A-Z0-9]{11,30}$")
    internal val reBtc = Regex("^(bc1[a-z0-9]{25,62}|[13][a-km-zA-HJ-NP-Z1-9]{25,34})$")
    internal val reEth = Regex("^0x[0-9a-fA-F]{40}$")
    internal val reTron = Regex("^T[1-9A-HJ-NP-Za-km-z]{33}$")
    internal val reTon = Regex("^(EQ|UQ|kQ|0Q)[A-Za-z0-9_-]{46}$")
    private val reHash64 = Regex("^(0x)?[0-9a-fA-F]{64}$")
    private val reVin = Regex("^[A-HJ-NPR-Z0-9]{17}$")
    private val reUsuario = Regex("^@[A-Za-z0-9._]{2,30}$")
    private val reNifLike = Regex("^([0-9]{8}[A-Z]|[XYZ][0-9]{7}[A-Z]|[A-HJNPQSUVW][0-9]{7}[0-9A-J])$")

    private val acortadores = setOf(
        "bit.ly", "tinyurl.com", "t.co", "goo.gl", "ow.ly", "is.gd", "buff.ly", "cutt.ly",
        "rebrand.ly", "shorturl.at", "rb.gy", "tiny.cc", "s.id", "t.ly", "lnkd.in",
    )

    fun detectar(entrada: String): List<Deteccion> {
        val t = entrada.trim().trim('"', '\'', '<', '>')
        if (t.isEmpty()) return emptyList()
        val sinEspacios = t.replace(" ", "").replace("-", "")
        val resultados = mutableListOf<Deteccion>()

        // Email
        if (reEmail.matches(t)) {
            val dominio = t.substringAfter('@').lowercase()
            resultados += Deteccion(
                "Email", t, Estado.NEUTRO,
                listOf("Dominio" to dominio),
                listOf(
                    Accion("Verificar el email y analizar cabeceras", R_EMAIL, t),
                    Accion("Investigar el dominio $dominio", R_UNIFIED, dominio),
                    Accion("¿A quién pedir los datos?", R_DIRECTORY, proveedorCorreo(dominio)),
                ),
            )
        }

        // URL o dominio
        if (reUrl.matches(t)) {
            val host = t.removePrefix("http://").removePrefix("https://").removePrefix("HTTP://").removePrefix("HTTPS://")
                .substringBefore('/').substringBefore('?').substringBefore(':').removePrefix("www.").lowercase()
            val acortada = host in acortadores
            resultados += Deteccion(
                if (acortada) "Enlace acortado" else "Enlace", t, Estado.NEUTRO,
                listOfNotNull("Dominio" to host, if (acortada) "Aviso" to "Es un acortador: mira adónde lleva antes de abrirlo" else null),
                listOf(
                    Accion("Ver adónde redirige (sin abrirlo)", R_URL, t),
                    Accion("Investigar el dominio $host", R_UNIFIED, host),
                ),
            )
        } else if (!t.contains('@') && reDominio.matches(t) && !reIpv4.matches(t)) {
            val dominio = t.lowercase().removePrefix("www.")
            resultados += Deteccion(
                "Dominio", dominio, Estado.NEUTRO, emptyList(),
                listOf(
                    Accion("WHOIS, DNS, hosting, certificados y más", R_UNIFIED, dominio),
                    Accion("¿A quién pedir los datos?", R_DIRECTORY, dominio.substringBeforeLast('.').substringAfterLast('.')),
                ),
            )
        }

        // IP
        if (reIpv4.matches(t) || (t.count { it == ':' } >= 2 && reIpv6.matches(t))) {
            val privada = esIpPrivada(t)
            resultados += Deteccion(
                if (t.contains(':')) "Dirección IPv6" else "Dirección IPv4", t,
                if (privada) Estado.INVALIDO else Estado.NEUTRO,
                if (privada) listOf("Aviso" to "Es una IP privada o reservada: no identifica a nadie en Internet") else emptyList(),
                listOf(Accion("Proveedor, ubicación, puertos y listas negras", R_UNIFIED, t)),
            )
        }

        // IBAN
        val ibanCand = sinEspacios.uppercase()
        if (reIban.matches(ibanCand)) {
            val r = Validators.validateIban(ibanCand)
            val datos = mutableListOf("País" to ibanCand.take(2), "Comprobación" to r.message)
            if (r.valid && ibanCand.startsWith("ES") && ibanCand.length == 24) {
                datos += "Código de entidad" to ibanCand.substring(4, 8)
                datos += "Oficina" to ibanCand.substring(8, 12)
            }
            resultados += Deteccion(
                "IBAN", formatearIban(ibanCand), if (r.valid) Estado.VALIDO else Estado.INVALIDO, datos,
                listOf(
                    Accion("Abrir en Validadores", R_VALIDATORS, ibanCand),
                    Accion("¿A quién pedir los datos?", R_DIRECTORY, "banco"),
                ),
            )
        }

        // Wallets cripto
        detectarWallet(t)?.let { resultados += it }

        // Hash de 64 hex: TxID o SHA-256
        if (reHash64.matches(t) && !reEth.matches(t)) {
            val h = t.removePrefix("0x")
            resultados += Deteccion(
                "Hash de 64 caracteres", t, Estado.NEUTRO,
                listOf("Puede ser" to "un TxID de Bitcoin/Ethereum/TRON o un SHA-256 de un archivo"),
                listOf(
                    Accion("Buscar como TxID de Bitcoin", url = "https://mempool.space/tx/$h"),
                    Accion("Buscar como TxID de Ethereum", url = "https://etherscan.io/tx/0x$h"),
                    Accion("Buscar como TxID de TRON", url = "https://tronscan.org/#/transaction/$h"),
                ),
            )
        }

        // NIF / NIE / CIF
        if (reNifLike.matches(t.uppercase())) {
            val r = Validators.validateSpanishId(t)
            resultados += Deteccion(
                r.type, t.uppercase(), if (r.valid) Estado.VALIDO else Estado.INVALIDO,
                listOf("Comprobación" to r.message),
                listOf(Accion("Abrir en Validadores", R_VALIDATORS, t.uppercase())),
            )
        }

        // Tarjeta
        val digitos = t.filter { it.isDigit() }
        if (t.all { it.isDigit() || it == ' ' || it == '-' } && digitos.length in 13..19) {
            val luhn = Validators.luhnCheck(digitos)
            if (luhn) {
                resultados += Deteccion(
                    "Número de tarjeta", digitos.chunked(4).joinToString(" "), Estado.VALIDO,
                    listOf("Comprobación" to "Pasa el algoritmo de Luhn", "BIN (6 primeros)" to digitos.take(6)),
                    listOf(Accion("Ver emisor (BIN) en Validadores", R_VALIDATORS, digitos)),
                )
            }
        }

        // Teléfono
        detectarTelefono(t, digitos)?.let { resultados += it }

        // VIN
        if (reVin.matches(t.uppercase()) && t.any { it.isLetter() } && t.any { it.isDigit() }) {
            resultados += Deteccion(
                "Número de bastidor (VIN)", t.uppercase(), Estado.NEUTRO, emptyList(),
                listOf(Accion("Fabricante, país y año", R_VIN, t.uppercase())),
            )
        }

        // Usuario
        if (reUsuario.matches(t)) {
            val u = t.removePrefix("@")
            resultados += Deteccion(
                "Nombre de usuario", u, Estado.NEUTRO, emptyList(),
                listOf(Accion("¿En qué plataformas existe?", R_USERNAME, u)),
            )
        }

        return resultados
    }

    private fun detectarWallet(t: String): Deteccion? {
        val (red, explorador) = when {
            reEth.matches(t) -> "Ethereum / EVM (también BSC, Polygon, Arbitrum…)" to "https://etherscan.io/address/$t"
            reTron.matches(t) -> "TRON" to "https://tronscan.org/#/address/$t"
            reTon.matches(t) -> "TON" to "https://tonviewer.com/$t"
            reBtc.matches(t) -> "Bitcoin" to "https://mempool.space/address/$t"
            else -> return null
        }
        return Deteccion(
            "Dirección de criptomonedas", t, Estado.NEUTRO,
            listOf("Red (por el formato)" to red),
            listOf(
                Accion("Consultar saldo y movimientos", "wallet", t),
                Accion("Ver movimientos en el explorador", url = explorador),
                Accion("¿A qué exchange se le pide?", R_DIRECTORY, "exchange"),
            ),
        )
    }

    private fun detectarTelefono(t: String, digitos: String): Deteccion? {
        if (!t.all { it.isDigit() || it in " +-().".toSet() }) return null
        val internacional = t.startsWith("+") || t.startsWith("00")
        val esp = !internacional && digitos.length == 9 && digitos.first() in "6789"
        if (!internacional && !esp) return null
        if (digitos.length !in 8..15) return null
        val normalizado = if (esp) "+34$digitos" else "+" + digitos.removePrefix("00")
        val datos = mutableListOf<Pair<String, String>>()
        val pais = PhonePrefixLookup.lookup(normalizado)
        if (pais != null) datos += "País (por el prefijo)" to "${pais.country} (+${pais.prefix.trimStart('+')})"
        val nacional = if (normalizado.startsWith("+34")) normalizado.removePrefix("+34") else null
        if (nacional != null && nacional.length == 9) {
            TelefonoEs.analizar(normalizado)?.let { a ->
                datos += "Tipo de línea" to a.tipo
                datos += "Qué significa" to a.detalle
                a.aviso?.let { datos += "Aviso" to it }
            }
            datos += "Operadora" to "El prefijo no la dice (portabilidad): hay que requerirla"
        }
        return Deteccion(
            "Teléfono", normalizado, Estado.NEUTRO, datos,
            listOf(
                Accion("País y longitud del número", R_PHONE, normalizado),
                Accion("¿A quién pedir los datos?", R_DIRECTORY, if (nacional != null) "operadora" else "telefono"),
            ),
        )
    }

    private fun proveedorCorreo(dominio: String): String = when {
        dominio.startsWith("gmail.") || dominio == "googlemail.com" -> "gmail"
        dominio.startsWith("hotmail.") || dominio.startsWith("outlook.") || dominio.startsWith("live.") -> "outlook"
        dominio.startsWith("icloud.") || dominio.startsWith("me.com") -> "icloud"
        dominio.startsWith("yahoo.") -> "yahoo"
        else -> dominio.substringBeforeLast('.')
    }

    private fun esIpPrivada(ip: String): Boolean {
        if (ip.contains(':')) return ip.lowercase().let { it == "::1" || it.startsWith("fe80") || it.startsWith("fc") || it.startsWith("fd") }
        val p = ip.split('.').map { it.toInt() }
        return p[0] == 10 || p[0] == 127 || (p[0] == 172 && p[1] in 16..31) || (p[0] == 192 && p[1] == 168) ||
            (p[0] == 100 && p[1] in 64..127) || (p[0] == 169 && p[1] == 254) || p[0] == 0 || p[0] >= 224
    }

    private fun formatearIban(iban: String) = iban.chunked(4).joinToString(" ")
}
