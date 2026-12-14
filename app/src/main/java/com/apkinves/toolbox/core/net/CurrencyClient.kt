package com.apkinves.toolbox.core.net

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Serializable
private data class FrankfurterResponse(val rates: Map<String, Double> = emptyMap())

/**
 * Conversión EUR -> USD (Frankfurter, tipos del BCE, gratis y sin key) y
 * EUR -> USDT/USDC/BTC/ETH. Cripto: CoinGecko (sin key) para hoy y el último
 * año; para fechas más antiguas, cierre diario de Yahoo Finance (no oficial,
 * sin key). Sirve para cuantificar en cripto un perjuicio de una fecha dada.
 */
object CurrencyClient {

    data class ConversionResult(
        val amountEur: Double,
        val usd: Double?,
        val usdt: Double?,
        val usdc: Double?,
        val btc: Double? = null,
        val eth: Double? = null,
        val dateUsed: String,
        val note: String?,
    )

    private val json = Json { ignoreUnknownKeys = true }
    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE // yyyy-MM-dd
    private val coinGeckoDateFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy")

    suspend fun convert(amountEur: Double, date: LocalDate?): ConversionResult = coroutineScope {
        val moreThanAYearAgo = date != null && date.isBefore(LocalDate.now().minusDays(365))

        val usdJob = async { fetchUsdRate(date) }
        suspend fun precio(coinGecko: String, yahoo: String): Double? =
            (if (moreThanAYearAgo) null else fetchCoinPrice(coinGecko, date)) ?: fetchYahooClose(yahoo, date)
        val usdtJob = async { precio("tether", "USDT-EUR") }
        val usdcJob = async { precio("usd-coin", "USDC-EUR") }
        val btcJob = async { precio("bitcoin", "BTC-EUR") }
        val ethJob = async { precio("ethereum", "ETH-EUR") }

        val usdRate = usdJob.await()
        val usdtRate = usdtJob.await()
        val usdcRate = usdcJob.await()
        val btcRate = btcJob.await()
        val ethRate = ethJob.await()

        ConversionResult(
            amountEur = amountEur,
            usd = usdRate?.let { amountEur * it },
            usdt = usdtRate?.let { amountEur / it },
            usdc = usdcRate?.let { amountEur / it },
            btc = btcRate?.let { amountEur / it },
            eth = ethRate?.let { amountEur / it },
            dateUsed = date?.format(dateFormatter) ?: LocalDate.now().format(dateFormatter),
            note = if (moreThanAYearAgo) "Más de un año atrás: las cripto usan el cierre diario de Yahoo Finance (aproximado)." else null,
        )
    }

    private suspend fun fetchUsdRate(date: LocalDate?): Double? = withContext(Dispatchers.IO) {
        runCatching {
            val path = date?.format(dateFormatter) ?: "latest"
            val conn = NetClient.openConnection("https://api.frankfurter.dev/v1/$path?from=EUR&to=USD")
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            conn.instanceFollowRedirects = true
            val body = try {
                conn.inputStream.bufferedReader().readText()
            } finally {
                conn.disconnect()
            }
            json.decodeFromString(FrankfurterResponse.serializer(), body).rates["USD"]
        }.getOrNull()
    }

    /** Cierre diario en EUR de un par de Yahoo Finance (hoy si date == null). */
    private suspend fun fetchYahooClose(symbol: String, date: LocalDate?): Double? = withContext(Dispatchers.IO) {
        runCatching {
            val url = if (date == null) {
                "https://query1.finance.yahoo.com/v8/finance/chart/$symbol?range=1d&interval=1d"
            } else {
                val desde = date.atStartOfDay(java.time.ZoneOffset.UTC).toEpochSecond()
                "https://query1.finance.yahoo.com/v8/finance/chart/$symbol?period1=$desde&period2=${desde + 86400}&interval=1d"
            }
            val conn = NetClient.openConnection(url)
            conn.connectTimeout = 10000
            conn.readTimeout = 10000
            conn.setRequestProperty("User-Agent", "Mozilla/5.0")
            val body = try {
                if (conn.responseCode !in 200..299) return@withContext null
                conn.inputStream.bufferedReader().readText()
            } finally {
                conn.disconnect()
            }
            val r = Json.parseToJsonElement(body).jsonObject["chart"]?.jsonObject?.get("result")
                ?.let { it as? kotlinx.serialization.json.JsonArray }?.firstOrNull()?.jsonObject ?: return@withContext null
            if (date == null) {
                r["meta"]?.jsonObject?.get("regularMarketPrice")?.jsonPrimitive?.content?.toDoubleOrNull()
            } else {
                (r["indicators"]?.jsonObject?.get("quote") as? kotlinx.serialization.json.JsonArray)?.firstOrNull()?.jsonObject
                    ?.get("close")?.let { it as? kotlinx.serialization.json.JsonArray }
                    ?.firstNotNullOfOrNull { it.jsonPrimitive.content.toDoubleOrNull() }
            }
        }.getOrNull()
    }

    /** Precio de 1 unidad de la criptomoneda en EUR, a fecha actual o pasada. */
    private suspend fun fetchCoinPrice(coinId: String, date: LocalDate?): Double? = withContext(Dispatchers.IO) {
        runCatching {
            val url = if (date == null) {
                "https://api.coingecko.com/api/v3/simple/price?ids=$coinId&vs_currencies=eur"
            } else {
                "https://api.coingecko.com/api/v3/coins/$coinId/history?date=${date.format(coinGeckoDateFormatter)}&localization=false"
            }
            val conn = NetClient.openConnection(url)
            conn.connectTimeout = 10000
            conn.readTimeout = 10000
            val body = try {
                if (conn.responseCode !in 200..299) return@withContext null
                conn.inputStream.bufferedReader().readText()
            } finally {
                conn.disconnect()
            }
            val root = Json.parseToJsonElement(body).jsonObject
            if (date == null) {
                (root[coinId] as? JsonObject)?.get("eur")?.jsonPrimitive?.content?.toDoubleOrNull()
            } else {
                val marketData = root["market_data"]?.jsonObject
                marketData?.get("current_price")?.jsonObject?.get("eur")?.jsonPrimitive?.content?.toDoubleOrNull()
            }
        }.getOrNull()
    }
}
