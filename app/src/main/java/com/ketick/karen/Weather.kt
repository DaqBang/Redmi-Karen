package com.ketick.karen

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

data class Wx(val temp: Int, val code: Int)

/** Open-Meteo: percuma, tiada API key. */
suspend fun fetchWeather(lat: Double, lon: Double): Wx? = withContext(Dispatchers.IO) {
    runCatching {
        val url = URL(
            "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,weather_code"
        )
        val conn = url.openConnection() as HttpURLConnection
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        try {
            val txt = conn.inputStream.bufferedReader().use { it.readText() }
            val cur = JSONObject(txt).getJSONObject("current")
            Wx(cur.getDouble("temperature_2m").roundToInt(), cur.getInt("weather_code"))
        } finally {
            conn.disconnect()
        }
    }.getOrNull()
}

/** Kod cuaca WMO ke label pendek. */
fun wxLabel(code: Int): String = when (code) {
    0 -> "CERAH"
    1, 2, 3 -> "BERAWAN"
    45, 48 -> "KABUS"
    in 51..57 -> "GERIMIS"
    in 61..67, in 80..82 -> "HUJAN"
    in 71..77, 85, 86 -> "SALJI"
    in 95..99 -> "RIBUT"
    else -> "-"
}
