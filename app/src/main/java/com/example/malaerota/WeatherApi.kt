package com.example.malaerota

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap

internal data class WeatherConditions(
    val location: String,
    val temperatureC: Double,
    val feelsLikeC: Double,
    val humidityPercent: Int,
    val precipitationMm: Double,
    val windKmh: Double,
    val weatherCode: Int,
)

data class PackingSuggestion(
    val name: String,
    val category: String,
    val quantity: Int,
    val reason: String,
)

/** Checklist based on trip duration, transport and the latest weather lookup. */
internal fun packingSuggestions(trip: Trip, weather: WeatherConditions?): List<PackingSuggestion> {
    val days = runCatching {
        val start = LocalDate.parse(trip.departureDate)
        val end = LocalDate.parse(trip.returnDate)
        java.time.temporal.ChronoUnit.DAYS.between(start, end).toInt().plus(1).coerceIn(1, 60)
    }.getOrDefault(1)
    val suggestions = linkedMapOf<String, PackingSuggestion>()
    fun add(name: String, category: String, quantity: Int = 1, reason: String) {
        suggestions[name.lowercase()] = PackingSuggestion(name, category, quantity.coerceAtLeast(1), reason)
    }

    add("Documento de identificação", "Documentos", reason = "Essencial para a viagem")
    add("Carregador do telemóvel", "Eletrónica", reason = "Útil durante toda a viagem")
    add("Artigos de higiene", "Higiene", reason = "Quantidade ajustada a $days ${if (days == 1) "dia" else "dias"}")
    add("Roupa interior", "Roupa", days, "Uma muda por dia")
    add("Camisolas", "Roupa", ((days + 1) / 2).coerceAtLeast(1), "Quantidade ajustada à duração")

    val transport = trip.transport.lowercase()
    when {
        "avi" in transport -> add("Bilhete ou cartão de embarque", "Documentos", reason = "Ter o bilhete acessível")
        "comboio" in transport || "trem" in transport -> add("Bilhete de comboio", "Documentos", reason = "Ter o bilhete acessível")
        "autocarro" in transport || "onibus" in transport || "ônibus" in transport -> add("Bilhete de autocarro", "Documentos", reason = "Ter o bilhete acessível")
        "carro" in transport -> add("Carta de condução", "Documentos", reason = "Necessária para conduzir")
    }

    if (weather != null) {
        if (weather.temperatureC >= 25) {
            add("Protetor solar", "Higiene", reason = "Temperatura atual elevada no destino")
            add("Boné ou chapéu", "Roupa", reason = "Ajuda a proteger do sol")
        }
        if (weather.temperatureC < 12 || weather.feelsLikeC < 10) {
            add("Casaco quente", "Roupa", reason = "Temperatura atual baixa no destino")
        }
        if (weather.precipitationMm >= 0.5 || weather.weatherCode in setOf(51, 53, 55, 61, 63, 65, 80, 81, 82, 95, 96, 99)) {
            add("Guarda-chuva", "Outros", reason = "Há precipitação nas condições atuais")
        }
        if (weather.windKmh >= 35) {
            add("Casaco corta-vento", "Roupa", reason = "Vento forte nas condições atuais")
        }
    }
    return suggestions.values.toList()
}

/** Current weather lookup for trip destinations using Open-Meteo's public APIs. */
internal object WeatherApi {
    private data class CachedWeather(val savedAt: Long, val value: WeatherConditions)

    private val cache = ConcurrentHashMap<String, CachedWeather>()
    private const val CACHE_DURATION_MS = 15 * 60 * 1000L

    suspend fun currentAt(destination: String): WeatherConditions = withContext(Dispatchers.IO) {
        val query = destination.trim()
        require(query.isNotEmpty()) { "Indica um destino para consultar o tempo." }
        cache[query]?.let { cached ->
            if (System.currentTimeMillis() - cached.savedAt < CACHE_DURATION_MS) {
                return@withContext cached.value
            }
        }

        val encodedQuery = URLEncoder.encode(query, "UTF-8")
        val geocoding = getJson(
            "https://geocoding-api.open-meteo.com/v1/search" +
                "?name=$encodedQuery&count=1&language=pt&format=json"
        )
        val locations = geocoding.optJSONArray("results")
            ?: throw IOException("Não encontrei esse destino. Experimenta indicar também o país.")
        if (locations.length() == 0) {
            throw IOException("Não encontrei esse destino. Experimenta indicar também o país.")
        }

        val place = locations.getJSONObject(0)
        val latitude = place.getDouble("latitude")
        val longitude = place.getDouble("longitude")
        val locationName = listOf(
            place.optString("name"),
            place.optString("country")
        ).filter { it.isNotBlank() }.distinct().joinToString(", ")

        val forecast = getJson(
            "https://api.open-meteo.com/v1/forecast" +
                "?latitude=$latitude&longitude=$longitude" +
                "&current=temperature_2m,relative_humidity_2m,apparent_temperature,precipitation,weather_code,wind_speed_10m" +
                "&timezone=auto"
        )
        val current = forecast.getJSONObject("current")
        val result = WeatherConditions(
            location = locationName.ifBlank { query },
            temperatureC = current.getDouble("temperature_2m"),
            feelsLikeC = current.getDouble("apparent_temperature"),
            humidityPercent = current.getInt("relative_humidity_2m"),
            precipitationMm = current.getDouble("precipitation"),
            windKmh = current.getDouble("wind_speed_10m"),
            weatherCode = current.getInt("weather_code"),
        )
        cache[query] = CachedWeather(System.currentTimeMillis(), result)
        result
    }

    private fun getJson(address: String): JSONObject {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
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
                throw IOException("O serviço meteorológico respondeu com erro ($status).")
            }
            return JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }
}

internal fun weatherDescription(code: Int): String = when (code) {
    0 -> "Céu limpo"
    1 -> "Maioritariamente limpo"
    2 -> "Parcialmente nublado"
    3 -> "Nublado"
    45, 48 -> "Nevoeiro"
    51, 53, 55 -> "Chuvisco"
    56, 57 -> "Chuvisco gelado"
    61, 63, 65 -> "Chuva"
    66, 67 -> "Chuva gelada"
    71, 73, 75, 77 -> "Neve"
    80, 81, 82 -> "Aguaceiros"
    85, 86 -> "Aguaceiros de neve"
    95, 96, 99 -> "Trovoada"
    else -> "Condição meteorológica variável"
}



