package com.tostes.royal

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class Weather(val temp: Int, val max: Int, val min: Int, val description: String, val icon: String)

object WeatherSource {
    private var cache: Weather? = null
    private var cacheTime = 0L

    suspend fun get(): Weather? {
        if (cache != null && System.currentTimeMillis() - cacheTime < 30 * 60_000L) return cache
        val fresh = fetch()
        if (fresh != null) {
            cache = fresh
            cacheTime = System.currentTimeMillis()
        }
        return fresh ?: cache
    }

    private suspend fun fetch(): Weather? = withContext(Dispatchers.IO) {
        try {
            val url = URL(
                "https://api.open-meteo.com/v1/forecast?latitude=${Config.LATITUDE}&longitude=${Config.LONGITUDE}" +
                    "&current=temperature_2m,weather_code&daily=temperature_2m_max,temperature_2m_min" +
                    "&timezone=America%2FSao_Paulo&forecast_days=1",
            )
            val conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val json = JSONObject(text)
            val current = json.getJSONObject("current")
            val daily = json.getJSONObject("daily")
            val code = current.getInt("weather_code")
            val (desc, icon) = describe(code)
            Weather(
                temp = current.getDouble("temperature_2m").roundToInt(),
                max = daily.getJSONArray("temperature_2m_max").getDouble(0).roundToInt(),
                min = daily.getJSONArray("temperature_2m_min").getDouble(0).roundToInt(),
                description = desc,
                icon = icon,
            )
        } catch (e: Exception) {
            null
        }
    }

    private fun describe(code: Int): Pair<String, String> = when (code) {
        0 -> "Céu limpo" to Icons.Sun
        1 -> "Quase limpo" to Icons.Sun
        2 -> "Parcialmente nublado" to Icons.Cloud
        3 -> "Nublado" to Icons.Cloud
        45, 48 -> "Neblina" to Icons.Cloud
        in 51..57 -> "Garoa" to Icons.Rain
        in 61..67, in 80..82 -> "Chuva" to Icons.Rain
        in 71..77, 85, 86 -> "Neve" to Icons.Cloud
        in 95..99 -> "Tempestade" to Icons.Storm
        else -> "—" to Icons.Cloud
    }
}

data class AgendaEvent(val title: String, val begin: Long, val allDay: Boolean) {
    val timeLabel: String
        get() = if (allDay) "Dia todo" else SimpleDateFormat("HH:mm", Locale("pt", "BR")).format(Date(begin))
}

object AgendaSource {
    fun hasPermission(context: Context) =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    suspend fun today(context: Context, limit: Int = 6): List<AgendaEvent> = withContext(Dispatchers.IO) {
        if (!hasPermission(context)) return@withContext emptyList()
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = start + 24 * 60 * 60_000L
        val now = System.currentTimeMillis()
        val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(builder, start)
        ContentUris.appendId(builder, end)
        val projection = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
        )
        val out = mutableListOf<AgendaEvent>()
        try {
            context.contentResolver.query(
                builder.build(), projection, null, null, "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { c ->
                while (c.moveToNext()) {
                    val title = c.getString(0) ?: continue
                    val begin = c.getLong(1)
                    val endT = c.getLong(2)
                    val allDay = c.getInt(3) == 1
                    if (!allDay && endT < now) continue
                    out += AgendaEvent(title, begin, allDay)
                }
            }
        } catch (e: Exception) {
        }
        out.take(limit)
    }
}

fun quoteOfToday(): String {
    val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    return Config.QUOTES[day % Config.QUOTES.size]
}
