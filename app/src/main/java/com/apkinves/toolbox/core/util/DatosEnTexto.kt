package com.apkinves.toolbox.core.util

/**
 * Saca de un texto libre (lo leído por OCR de una captura, un chat pegado…)
 * todos los datos que reconoce «¿Qué tienes?»: IBAN, wallets, teléfonos,
 * correos, enlaces, dominios, IP, TxID, NIF/NIE, tarjetas…
 *
 * Reutiliza [IdentifierDetector] sobre cada candidato, así que cada dato trae
 * sus mismas comprobaciones (dígito de control, red de la wallet) y sus
 * mismas acciones. Lo único propio de aquí es encontrar candidatos en un
 * texto largo: los IBAN y las tarjetas vienen en grupos de 4 separados por
 * espacios, y el OCR mete puntuación pegada a las palabras.
 *
 * No corrige nada: si el OCR leyó mal un carácter, el IBAN saldrá inválido
 * o la wallet no se reconocerá. Por eso la pantalla enseña el texto leído
 * para cotejarlo con la imagen.
 */
object DatosEnTexto {

    // IBAN escrito en grupos: «ES91 2100 0418 4502 0005 1332».
    private val reIbanAgrupado = Regex("\\b[A-Z]{2}\\d{2}(?:[ ]?[A-Z0-9]{4}){2,7}(?:[ ]?[A-Z0-9]{1,4})?\\b")
    // Tarjeta en grupos: «4111 1111 1111 1111».
    private val reTarjetaAgrupada = Regex("(?<!\\d)(?:\\d{4}[ -]){3}\\d{1,7}(?!\\d)")
    // Lo que se quita de los extremos de cada palabra (no «.»/«@»/«:»/«/», que forman parte de datos).
    private const val BORDES = ",;()[]{}«»\"'“”‘’¿?¡!<>*"

    /** gTLD habituales; con ellos y los de dos letras se filtra el ruido tipo «importe.total». */
    private val GTLD = setOf(
        "com", "net", "org", "info", "biz", "io", "app", "dev", "xyz", "online", "site", "shop", "store",
        "top", "club", "live", "tech", "pro", "vip", "link", "click", "website", "space", "fun", "icu",
        "cloud", "finance", "money", "bank", "trade", "exchange", "capital", "invest", "market", "group",
        "global", "world", "life", "today", "email", "page", "help", "support", "services", "solutions",
    )

    fun extraer(texto: String): List<IdentifierDetector.Deteccion> {
        val candidatos = LinkedHashSet<String>()

        val e = TextExtractor.extract(texto)
        candidatos += e.urls
        candidatos += e.emails
        reIbanAgrupado.findAll(texto).forEach { candidatos += it.value.replace(" ", "") }
        reTarjetaAgrupada.findAll(texto).forEach { candidatos += it.value }
        texto.split(Regex("\\s+")).forEach { p ->
            val limpia = p.trim { it in BORDES }.trimEnd('.', ':')
            if (limpia.length >= 4) candidatos += limpia
        }
        // Teléfonos al final: un IBAN o una tarjeta también son «muchos dígitos».
        candidatos += e.phones

        val vistos = HashSet<String>()
        val salida = mutableListOf<IdentifierDetector.Deteccion>()
        for (c in candidatos) {
            for (d in IdentifierDetector.detectar(c)) {
                if (d.tipo == "Dominio" && !tldPlausible(d.valor)) continue
                val clave = d.tipo + "|" + d.valor.replace(" ", "").lowercase()
                // Un número que ya salió como IBAN o tarjeta no se repite como teléfono.
                val digitos = d.valor.filter(Char::isDigit)
                if (d.tipo == "Teléfono" && salida.any { it.tipo != "Teléfono" && it.valor.filter(Char::isDigit).contains(digitos.takeLast(9)) }) continue
                if (vistos.add(clave)) salida += d
            }
        }
        // Lo más útil primero: lo que se pide a bancos y exchanges.
        return salida.sortedBy { orden(it.tipo) }
    }

    private fun tldPlausible(dominio: String): Boolean {
        val tld = dominio.substringAfterLast('.').lowercase()
        return tld.length == 2 || tld in GTLD
    }

    private fun orden(tipo: String): Int = when {
        tipo == "IBAN" -> 0
        tipo == "Dirección de criptomonedas" -> 1
        tipo.startsWith("Hash") -> 2
        tipo == "Teléfono" -> 3
        tipo == "Número de tarjeta" -> 4
        tipo == "Email" -> 5
        tipo.startsWith("Enlace") || tipo == "Dominio" -> 6
        tipo.startsWith("Dirección IP") -> 7
        else -> 8
    }
}
