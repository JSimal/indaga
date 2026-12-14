package com.apkinves.toolbox.core.net

import com.apkinves.toolbox.core.util.IdentifierDetector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Resumen de una dirección cripto con exploradores públicos sin clave:
 * mempool.space (BTC), Blockscout (Ethereum), TronGrid (TRON) y TonAPI (TON).
 *
 * Solo se muestra lo que devuelve el explorador (saldo, nº de movimientos,
 * fechas, etiqueta pública si la hay). Nunca se deduce a quién pertenece:
 * una etiqueta del explorador es un dato de terceros y se presenta como tal.
 */
object WalletClient {

    enum class Red(val nombre: String) { BTC("Bitcoin"), ETH("Ethereum"), TRON("TRON"), TON("TON") }

    data class Resumen(val red: Red, val filas: List<Pair<String, String>>, val explorador: String)

    fun red(direccion: String): Red? = when {
        IdentifierDetector.reEth.matches(direccion) -> Red.ETH
        IdentifierDetector.reTron.matches(direccion) -> Red.TRON
        IdentifierDetector.reTon.matches(direccion) -> Red.TON
        IdentifierDetector.reBtc.matches(direccion) -> Red.BTC
        else -> null
    }

    private val json = Json { ignoreUnknownKeys = true }
    private val fecha = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale("es", "ES")).withZone(ZoneId.of("Europe/Madrid"))

    private fun get(url: String): JsonElement? {
        val conn = NetClient.openConnection(url)
        conn.connectTimeout = 12000
        conn.readTimeout = 15000
        conn.setRequestProperty("Accept", "application/json")
        conn.setRequestProperty("User-Agent", "INDAGA")
        try {
            val code = conn.responseCode
            if (code == 404) return null
            if (code == 429) error("HTTP 429")
            if (code !in 200..299) error("El explorador respondió $code")
            return json.parseToJsonElement(conn.inputStream.bufferedReader().readText())
        } finally {
            conn.disconnect()
        }
    }

    private fun JsonElement?.o(k: String): JsonElement? = (this as? JsonObject)?.get(k)?.takeIf { it !is JsonNull }
    private fun JsonElement?.s(k: String): String? = o(k)?.jsonPrimitive?.content
    private fun cantidad(entero: String?, decimales: Int, maxDec: Int = 8): String? {
        val v = entero?.toBigIntegerOrNull() ?: return null
        return BigDecimal(v, decimales).setScale(maxDec, RoundingMode.DOWN).stripTrailingZeros().toPlainString()
    }
    private fun cuando(epochSeg: Long?) = epochSeg?.takeIf { it > 0 }?.let { fecha.format(Instant.ofEpochSecond(it)) + " (Península)" }

    suspend fun consultar(direccion: String): Result<Resumen> = withContext(Dispatchers.IO) {
        runCatching {
            val d = direccion.trim()
            when (red(d) ?: error("No parece una dirección de BTC, Ethereum, TRON o TON")) {
                Red.BTC -> btc(d)
                Red.ETH -> eth(d)
                Red.TRON -> tron(d)
                Red.TON -> ton(d)
            }
        }
    }

    private fun btc(a: String): Resumen {
        val r = get("https://mempool.space/api/address/$a") ?: error("El explorador no conoce esa dirección")
        val st = r.o("chain_stats")
        val recibido = st.s("funded_txo_sum")?.toBigInteger() ?: BigInteger.ZERO
        val gastado = st.s("spent_txo_sum")?.toBigInteger() ?: BigInteger.ZERO
        val filas = mutableListOf(
            "Saldo" to "${cantidad((recibido - gastado).toString(), 8)} BTC",
            "Recibido en total" to "${cantidad(recibido.toString(), 8)} BTC",
            "Movimientos" to (st.s("tx_count") ?: "?"),
        )
        val pendientes = r.o("mempool_stats").s("tx_count")?.toIntOrNull() ?: 0
        if (pendientes > 0) filas += "Pendientes de confirmar" to "$pendientes"
        val txs = get("https://mempool.space/api/address/$a/txs") as? JsonArray
        cuando(txs?.firstOrNull().o("status").s("block_time")?.toLongOrNull())?.let { filas += "Último movimiento" to it }
        return Resumen(Red.BTC, filas, "https://mempool.space/address/$a")
    }

    private val USDT_ETH = "0xdac17f958d2ee523a2206206994597c13d831ec7"
    private val USDC_ETH = "0xa0b86991c6218b36c1d19d4a2e9eb0ce3606eb48"

    private fun eth(a: String): Resumen {
        val r = get("https://eth.blockscout.com/api/v2/addresses/$a") ?: error("El explorador no conoce esa dirección")
        val filas = mutableListOf<Pair<String, String>>()
        filas += "Saldo" to "${cantidad(r.s("coin_balance") ?: "0", 18, 6)} ETH"
        // El contador de transacciones de Blockscout no es fiable en wallets muy activas
        // (devuelve 0 en algunas de exchange), así que no se muestra: mejor nada que un dato falso.
        // Saldo de stablecoins por contrato (la lista completa de tokens tarda >40 s en wallets grandes).
        listOf("USDT" to USDT_ETH, "USDC" to USDC_ETH).forEach { (nombre, contrato) ->
            runCatching {
                get("https://eth.blockscout.com/api?module=account&action=tokenbalance&contractaddress=$contrato&address=$a")?.s("result")
            }.getOrNull()?.let { v -> cantidad(v, 6, 2)?.takeIf { it != "0" }?.let { filas += "Saldo $nombre" to it } }
        }
        filas += "Tipo" to if (r.s("is_contract") == "true") "Contrato inteligente" else "Cuenta normal"
        r.s("name")?.let { filas += "Nombre en el explorador" to it }
        (r.o("public_tags") as? JsonArray)?.mapNotNull { it.s("display_name") ?: it.s("label") }?.takeIf { it.isNotEmpty() }
            ?.let { filas += "Etiqueta pública (Blockscout)" to it.joinToString() }
        if (r.s("is_scam") == "true") filas += "Aviso del explorador" to "marcada como estafa"
        return Resumen(Red.ETH, filas, "https://etherscan.io/address/$a")
    }

    private val USDT_TRON = "TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t"

    private fun tron(a: String): Resumen {
        val r = get("https://api.trongrid.io/v1/accounts/$a")
        val cuenta = (r.o("data") as? JsonArray)?.firstOrNull()
            ?: return Resumen(Red.TRON, listOf("Estado" to "Cuenta sin activar: nunca ha recibido TRX"), "https://tronscan.org/#/address/$a")
        val filas = mutableListOf("Saldo" to "${cantidad(cuenta.s("balance") ?: "0", 6, 6)} TRX")
        if (cuenta.s("type") == "Contract") filas += "Tipo" to "Contrato inteligente"
        (cuenta.o("trc20") as? JsonArray)?.forEach { m ->
            m.s(USDT_TRON)?.let { filas += "Saldo USDT (TRC-20)" to (cantidad(it, 6, 2) ?: it) }
        }
        cuando(cuenta.s("create_time")?.toLongOrNull()?.div(1000))?.let { filas += "Activada" to it }
        cuando(cuenta.s("latest_opration_time")?.toLongOrNull()?.div(1000))?.let { filas += "Última operación" to it }
        return Resumen(Red.TRON, filas, "https://tronscan.org/#/address/$a")
    }

    private fun ton(a: String): Resumen {
        val r = get("https://tonapi.io/v2/accounts/$a") ?: error("El explorador no conoce esa dirección")
        val filas = mutableListOf("Saldo" to "${cantidad(r.s("balance") ?: "0", 9, 4)} TON")
        r.s("status")?.let { filas += "Estado" to it }
        cuando(r.s("last_activity")?.toLongOrNull())?.let { filas += "Última actividad" to it }
        (get("https://tonapi.io/v2/accounts/$a/jettons").o("balances") as? JsonArray)?.forEach { b ->
            val j = b.o("jetton")
            if (j.s("verification") == "whitelist" && j.s("symbol")?.startsWith("USD") == true) {
                cantidad(b.s("balance"), j.s("decimals")?.toIntOrNull() ?: 6, 2)?.let { filas += "Saldo ${j.s("symbol")}" to it }
            }
        }
        r.s("name")?.let { filas += "Nombre en el explorador" to it }
        if (r.s("memo_required") == "true") filas += "Requiere memo" to "sí (típico de exchanges: el memo identifica al cliente)"
        if (r.s("is_scam") == "true") filas += "Aviso del explorador" to "marcada como estafa"
        return Resumen(Red.TON, filas, "https://tonviewer.com/$a")
    }
}
