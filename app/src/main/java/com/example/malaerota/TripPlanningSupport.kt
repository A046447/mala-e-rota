package com.example.malaerota

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import kotlin.math.ceil

private val dateFormats = listOf(DateTimeFormatter.ISO_LOCAL_DATE, DateTimeFormatter.ofPattern("dd/MM/yyyy"))

val tripInterestOptions = listOf(
    "Museus e história",
    "Natureza e miradouros",
    "Comida e cafés",
    "Atividades ao ar livre"
)
val tripPaceOptions = listOf("Calmo", "Equilibrado", "Intenso")

fun parseTripDate(value: String): LocalDate? = dateFormats.firstNotNullOfOrNull { format ->
    try { LocalDate.parse(value.trim(), format) } catch (_: DateTimeParseException) { null }
}

fun formatTripDate(value: String): String = parseTripDate(value)
    ?.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) ?: value

fun tripDayCount(trip: Trip): Int {
    val start = parseTripDate(trip.departureDate) ?: return 1
    val end = parseTripDate(trip.returnDate) ?: return 1
    return (java.time.temporal.ChronoUnit.DAYS.between(start, end).toInt() + 1).coerceIn(1, 60)
}

fun tripDateForDay(trip: Trip, day: Int): String {
    val date = parseTripDate(trip.departureDate)?.plusDays((day - 1).coerceAtLeast(0).toLong()) ?: return "Data por definir"
    return date.format(DateTimeFormatter.ofPattern("EEE, d MMM", java.util.Locale.forLanguageTag("pt-PT")))
}

fun suggestedPackingList(trip: Trip): List<PackingEntry> {
    val days = tripDayCount(trip)
    val people = trip.travelers.coerceAtLeast(1)
    val suggestions = mutableListOf(
        Triple("T-shirts", "Roupa", days * people),
        Triple("Roupa interior", "Roupa", days * people),
        Triple("Meias", "Roupa", days * people),
        Triple("Calças", "Roupa", ceil(days / 2.0).toInt() * people),
        Triple("Pijama", "Roupa", people),
        Triple("Escova de dentes", "Higiene", people),
        Triple("Pasta de dentes", "Higiene", 1),
        Triple(
            if (trip.transport.lowercase(java.util.Locale.ROOT).let { "avião" in it || "aviao" in it || "aéreo" in it || "aereo" in it || "flight" in it })
                "Documento de identificação ou passaporte" else "Cartão de cidadão",
            "Documentos", people
        ),
        Triple("Telemóvel", "Eletrónica", people),
        Triple("Carregador", "Eletrónica", people),
        Triple("Medicamentos pessoais", "Saúde", 1)
    )
    val transport = trip.transport.lowercase(java.util.Locale.ROOT)
    when {
        listOf("avião", "aviao", "aéreo", "aereo", "flight").any(transport::contains) -> {
            suggestions += Triple("Bilhete e cartão de embarque", "Documentos", people)
        }
        listOf("comboio", "trem", "train").any(transport::contains) -> {
            suggestions += Triple("Bilhete de comboio", "Documentos", people)
        }
        listOf("autocarro", "ônibus", "onibus", "bus", "coach").any(transport::contains) -> {
            suggestions += Triple("Bilhete de autocarro", "Documentos", people)
        }
        listOf("carro", "automóvel", "automovel", "car").any(transport::contains) -> {
            suggestions += Triple("Carta de condução", "Documentos", 1)
            suggestions += Triple("Documentos do veículo e portagens", "Documentos", 1)
        }
    }
    return suggestions.mapIndexed { index, (name, category, quantity) ->
        PackingEntry(index + 1, name, category = category, quantity = quantity.coerceAtLeast(1),
            essential = name in setOf("Cartão de cidadão", "Medicamentos pessoais"))
    }
}

internal fun weatherPackingSuggestions(weather: WeatherConditions): List<String> = buildList {
    if (weather.precipitationMm >= 0.2 || weather.weatherCode in 51..67 || weather.weatherCode in 80..82) {
        add("Leva um guarda-chuva ou impermeável: há possibilidade de chuva.")
    }
    if (weather.temperatureC < 14) add("Inclui um casaco quente: a temperatura está baixa.")
    if (weather.temperatureC >= 24) add("Considera levar roupa leve, protetor solar e óculos de sol.")
}

internal fun tripWeatherPackingSuggestions(weather: TripWeatherSummary): List<String> = buildList {
    if (weather.precipitationProbabilityMax >= 40) add("Guarda-chuva ou impermeável (probabilidade de chuva até ${weather.precipitationProbabilityMax}%).")
    if (weather.minimumC < 10) add("Casaco quente (mínima prevista de ${weather.minimumC.toInt()} °C).")
    else if (weather.minimumC < 15) add("Casaco leve para as manhãs e noites mais frescas.")
    if (weather.maximumC >= 25) {
        add("Roupa leve e protetor solar (máxima prevista de ${weather.maximumC.toInt()} °C).")
        add("Óculos de sol.")
    }
}

data class PlaceSuggestion(val name: String, val category: String, val detail: String)

enum class PlaceSearchType { ACTIVITIES, ACCOMMODATION }

/** Finds named attractions and places to eat from OpenStreetMap around the destination. */
internal object PlacesApi {
    private data class CachedPlaces(val savedAt: Long, val values: List<PlaceSuggestion>)
    private val cache = ConcurrentHashMap<String, CachedPlaces>()
    private const val CACHE_MS = 6 * 60 * 60 * 1000L

    suspend fun find(
        destination: String,
        type: PlaceSearchType = PlaceSearchType.ACTIVITIES,
        interests: List<String> = emptyList()
    ): List<PlaceSuggestion> = withContext(Dispatchers.IO) {
        val query = destination.trim()
        require(query.isNotEmpty()) { "Indica um destino para procurar locais." }
        val selectedInterests = interests.intersect(tripInterestOptions.toSet())
        val cacheKey = "${type.name}:${query.lowercase()}:${selectedInterests.sorted().joinToString()}"
        cache[cacheKey]?.let { cached ->
            if (System.currentTimeMillis() - cached.savedAt < CACHE_MS) return@withContext cached.values
        }
        val encoded = URLEncoder.encode(query, "UTF-8")
        val geocoding = getJson("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=pt&format=json")
        val location = geocoding.optJSONArray("results")?.optJSONObject(0)
            ?: throw IOException("Não encontrei esse destino. Experimenta acrescentar o país.")
        val lat = location.getDouble("latitude")
        val lon = location.getDouble("longitude")
        val queryText = when (type) {
            PlaceSearchType.ACTIVITIES -> {
                val wantsAll = selectedInterests.isEmpty()
                val clauses = buildList {
                    if (wantsAll || "Museus e história" in selectedInterests) {
                        add("node(around:6000,$lat,$lon)[tourism~\"^(attraction|museum|artwork|gallery)$\"][name];")
                        add("way(around:6000,$lat,$lon)[tourism~\"^(attraction|museum|artwork|gallery)$\"][name];")
                        add("node(around:6000,$lat,$lon)[historic][name];")
                        add("way(around:6000,$lat,$lon)[historic][name];")
                    }
                    if (wantsAll || "Natureza e miradouros" in selectedInterests) {
                        add("node(around:6000,$lat,$lon)[tourism=\"viewpoint\"][name];")
                        add("way(around:6000,$lat,$lon)[tourism=\"viewpoint\"][name];")
                        add("node(around:6000,$lat,$lon)[leisure~\"^(park|garden)$\"][name];")
                        add("way(around:6000,$lat,$lon)[leisure~\"^(park|garden)$\"][name];")
                    }
                    if (wantsAll || "Comida e cafés" in selectedInterests) {
                        add("node(around:6000,$lat,$lon)[amenity~\"^(restaurant|cafe)$\"][name];")
                        add("way(around:6000,$lat,$lon)[amenity~\"^(restaurant|cafe)$\"][name];")
                    }
                    if (wantsAll || "Atividades ao ar livre" in selectedInterests) {
                        add("node(around:6000,$lat,$lon)[sport][name];")
                        add("way(around:6000,$lat,$lon)[sport][name];")
                        add("node(around:6000,$lat,$lon)[leisure~\"^(park|sports_centre|stadium)$\"][name];")
                        add("way(around:6000,$lat,$lon)[leisure~\"^(park|sports_centre|stadium)$\"][name];")
                    }
                }
                "[out:json][timeout:20];(${clauses.joinToString("\n")});out center tags 30;"
            }
            PlaceSearchType.ACCOMMODATION -> """
                [out:json][timeout:20];
                (node(around:10000,$lat,$lon)[tourism~"^(hotel|hostel|guest_house|motel|apartment|chalet)$"][name];
                 way(around:10000,$lat,$lon)[tourism~"^(hotel|hostel|guest_house|motel|apartment|chalet)$"][name];);
                out center tags 30;
            """.trimIndent()
        }
        val encodedQuery = URLEncoder.encode(queryText, "UTF-8")
        val data = getPlacesElements(encodedQuery)
        val result = mutableListOf<PlaceSuggestion>()
        for (i in 0 until data.length()) {
            val tags = data.optJSONObject(i)?.optJSONObject("tags") ?: continue
            val name = tags.optString("name").trim()
            if (name.isBlank()) continue
            val tourism = tags.optString("tourism")
            val amenity = tags.optString("amenity")
            val category = when {
                tourism == "hotel" -> "Hotel"
                tourism == "hostel" -> "Hostel"
                tourism == "guest_house" -> "Casa de hóspedes"
                tourism == "motel" -> "Motel"
                tourism == "apartment" -> "Apartamento turístico"
                tourism == "chalet" -> "Chalé"
                tourism == "museum" -> "Museu"
                tourism == "viewpoint" -> "Miradouro"
                tourism == "gallery" -> "Galeria"
                tags.optString("historic").isNotBlank() -> "História e património"
                tourism.isNotBlank() -> "Ponto de interesse"
                amenity == "cafe" -> "Café"
                amenity == "restaurant" -> "Restaurante"
                tags.optString("sport").isNotBlank() -> "Atividade ao ar livre"
                tags.optString("leisure") == "park" -> "Parque"
                tags.optString("leisure") == "garden" -> "Jardim"
                tags.optString("leisure").isNotBlank() -> "Atividade ao ar livre"
                else -> "Local a visitar"
            }
            val detail = listOf(tags.optString("addr:street"), tags.optString("addr:city"))
                .filter { it.isNotBlank() }.joinToString(", ").ifBlank { "Sugestão do OpenStreetMap" }
            result += PlaceSuggestion(name, category, detail)
        }
        result.distinctBy { it.name.lowercase() }.take(30).also { values ->
            cache[cacheKey] = CachedPlaces(System.currentTimeMillis(), values)
        }
    }

    private fun getJson(address: String): JSONObject {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 25_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "MalaERota/1.0 (Android academic project)")
        }
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) throw IOException("A pesquisa de locais falhou ($status). Tenta novamente mais tarde.")
            return JSONObject(body)
        } finally { connection.disconnect() }
    }

    private fun getPlacesElements(encodedQuery: String) = run {
        var lastError: Exception? = null
        for (endpoint in listOf(
            "https://ovp.dresel.systems/api/interpreter",
            "https://overpass-api.de/api/interpreter",
        )) {
            try {
                return@run getJson("$endpoint?data=$encodedQuery").optJSONArray("elements")
                    ?: throw IOException("A resposta da pesquisa de locais não é válida.")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                lastError = error
            }
        }
        throw IOException("Não foi possível carregar sugestões de locais. Tenta novamente mais tarde.", lastError)
    }
}
