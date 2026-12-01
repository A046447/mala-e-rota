package com.example.malaerota

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.math.BigDecimal
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

internal data class ExchangeRate(
    val date: String,
    val value: BigDecimal,
)

internal data class ConvertedAmount(
    val originalAmount: BigDecimal,
    val currencyCode: String,
    val rate: ExchangeRate,
    val amountInEuro: BigDecimal,
)

/** Retrieves reference rates; the amount is always converted locally on-device. */
internal object CurrencyApi {
    private data class CachedRate(val savedAt: Long, val rate: ExchangeRate)

    private val cache = ConcurrentHashMap<String, CachedRate>()
    private const val CACHE_DURATION_MS = 6 * 60 * 60 * 1000L

    suspend fun rateToEuro(baseCurrency: String): ExchangeRate = withContext(Dispatchers.IO) {
        val base = baseCurrency.trim().uppercase()
        require(base.matches(Regex("[A-Z]{3}"))) { "Escolhe um código de moeda válido." }
        if (base == "EUR") return@withContext ExchangeRate("—", BigDecimal.ONE)

        cache[base]?.let { cached ->
            if (System.currentTimeMillis() - cached.savedAt < CACHE_DURATION_MS) {
                return@withContext cached.rate
            }
        }

        val connection = (URL("https://api.frankfurter.dev/v2/rate/$base/eur").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/json")
        }
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val detail = runCatching { JSONObject(body).optString("message") }.getOrNull().orEmpty()
                val message = if (detail.contains("invalid currency", ignoreCase = true)) {
                    "A Frankfurter não reconhece o código $base."
                } else {
                    "Não foi possível obter a taxa de câmbio ($status)."
                }
                throw IOException(message)
            }
            val response = JSONObject(body)
            val rate = ExchangeRate(
                date = response.getString("date"),
                value = BigDecimal(response.getString("rate")),
            )
            cache[base] = CachedRate(System.currentTimeMillis(), rate)
            rate
        } finally {
            connection.disconnect()
        }
    }
}

