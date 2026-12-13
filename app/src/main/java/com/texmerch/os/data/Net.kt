package com.texmerch.os.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private fun request(url: String, body: String? = null, token: String? = null, timeout: Int = 15000): JSONObject {
    require(url.startsWith("https://")) { "Only https addresses are allowed" }
    val c = URL(url).openConnection() as HttpURLConnection
    try {
        c.connectTimeout = timeout
        c.readTimeout = timeout
        if (!token.isNullOrBlank()) c.setRequestProperty("Authorization", "Bearer $token")
        if (body != null) {
            c.instanceFollowRedirects = false
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            c.outputStream.use { it.write(body.toByteArray()) }
        }
        check(c.responseCode == 200) { "Server answered ${c.responseCode}" }
        return JSONObject(c.inputStream.bufferedReader().use { it.readText() })
    } finally {
        c.disconnect()
    }
}

data class Weather(val city: String, val temp: Double, val humidity: Int, val code: Int, val max: Double, val min: Double, val fetchedAt: Long) {
    val condition: String
        get() = when (code) {
            0 -> "Clear"; 1, 2 -> "Partly cloudy"; 3 -> "Overcast"; 45, 48 -> "Fog"
            in 51..57 -> "Drizzle"; in 61..67 -> "Rain"; in 71..77 -> "Snow"; in 80..82 -> "Showers"
            in 95..99 -> "Thunderstorm"; else -> "Cloudy"
        }

    fun encode(): String = JSONObject().put("city", city).put("temp", temp).put("humidity", humidity)
        .put("code", code).put("max", max).put("min", min).put("at", fetchedAt).toString()

    companion object {
        fun decode(s: String): Weather? = runCatching {
            val o = JSONObject(s)
            Weather(o.getString("city"), o.getDouble("temp"), o.getInt("humidity"), o.getInt("code"), o.getDouble("max"), o.getDouble("min"), o.getLong("at"))
        }.getOrNull()
    }
}

/** Open-Meteo: no API key. Free for non-commercial use; see open-meteo.com for terms. */
object WeatherApi {
    suspend fun fetch(city: String): Weather = withContext(Dispatchers.IO) {
        val name = URLEncoder.encode(city.trim(), "UTF-8")
        val place = request("https://geocoding-api.open-meteo.com/v1/search?name=$name&count=1")
            .optJSONArray("results")?.optJSONObject(0) ?: error("City not found")
        val data = request(
            "https://api.open-meteo.com/v1/forecast?latitude=${place.getDouble("latitude")}&longitude=${place.getDouble("longitude")}" +
                "&current=temperature_2m,relative_humidity_2m,weather_code&daily=temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=1"
        )
        val now = data.getJSONObject("current")
        val daily = data.getJSONObject("daily")
        Weather(
            place.getString("name"), now.getDouble("temperature_2m"), now.getInt("relative_humidity_2m"), now.getInt("weather_code"),
            daily.getJSONArray("temperature_2m_max").getDouble(0), daily.getJSONArray("temperature_2m_min").getDouble(0),
            System.currentTimeMillis()
        )
    }
}

/** Talks only to the user's own backend (see /server). No model API key is ever stored in the app. */
object AiClient {
    suspend fun ask(url: String, token: String, prompt: String): String = withContext(Dispatchers.IO) {
        request(url, JSONObject().put("prompt", prompt).toString(), token, 60000).getString("reply")
    }
}
