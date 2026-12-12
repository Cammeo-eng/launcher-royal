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

data class HourForecast(val label: String, val temp: Int, val icon: String, val rain: Int)
data class DayForecast(val label: String, val max: Int, val min: Int, val icon: String, val rain: Int)

data class WeatherDetail(
    val now: Weather,
    val feelsLike: Int,
    val humidity: Int,
    val wind: Int,
    val sunrise: String,
    val sunset: String,
    val hours: List<HourForecast>,
    val days: List<DayForecast>,
)

object WeatherSource {
    private var cache: WeatherDetail? = null
    private var cacheTime = 0L

    suspend fun get(): Weather? = detail()?.now

    suspend fun detail(): WeatherDetail? {
        if (cache != null && System.currentTimeMillis() - cacheTime < 30 * 60_000L) return cache
        val fresh = fetch()
        if (fresh != null) {
            cache = fresh
            cacheTime = System.currentTimeMillis()
        }
        return fresh ?: cache
    }

    private suspend fun fetch(): WeatherDetail? = withContext(Dispatchers.IO) {
        try {
            val url = URL(
                "https://api.open-meteo.com/v1/forecast?latitude=${Config.LATITUDE}&longitude=${Config.LONGITUDE}" +
                    "&current=temperature_2m,apparent_temperature,relative_humidity_2m,wind_speed_10m,weather_code" +
                    "&hourly=temperature_2m,weather_code,precipitation_probability" +
                    "&daily=temperature_2m_max,temperature_2m_min,weather_code,precipitation_probability_max,sunrise,sunset" +
                    "&timezone=America%2FSao_Paulo&forecast_days=7",
            )
            val conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val json = JSONObject(text)
            val current = json.getJSONObject("current")
            val daily = json.getJSONObject("daily")
            val hourly = json.getJSONObject("hourly")
            val (desc, icon) = describe(current.getInt("weather_code"))
            val now = Weather(
                temp = current.getDouble("temperature_2m").roundToInt(),
                max = daily.getJSONArray("temperature_2m_max").getDouble(0).roundToInt(),
                min = daily.getJSONArray("temperature_2m_min").getDouble(0).roundToInt(),
                description = desc,
                icon = icon,
            )
            // Próximas 12 horas a partir de agora
            val hTimes = hourly.getJSONArray("time")
            val nowKey = SimpleDateFormat("yyyy-MM-dd'T'HH:00", Locale.ROOT).format(Date())
            var startIdx = 0
            for (i in 0 until hTimes.length()) if (hTimes.getString(i) >= nowKey) { startIdx = i; break }
            val hours = (startIdx until minOf(startIdx + 12, hTimes.length())).map { i ->
                HourForecast(
                    label = if (i == startIdx) "Agora" else hTimes.getString(i).substring(11, 13) + "h",
                    temp = hourly.getJSONArray("temperature_2m").getDouble(i).roundToInt(),
                    icon = describe(hourly.getJSONArray("weather_code").getInt(i)).second,
                    rain = hourly.getJSONArray("precipitation_probability").optInt(i, 0),
                )
            }
            val dTimes = daily.getJSONArray("time")
            val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
            val weekday = SimpleDateFormat("EEE", Locale("pt", "BR"))
            val days = (0 until dTimes.length()).map { i ->
                val d = dayFmt.parse(dTimes.getString(i))
                DayForecast(
                    label = if (i == 0) "Hoje" else weekday.format(d!!).replace(".", "").replaceFirstChar { it.uppercase() },
                    max = daily.getJSONArray("temperature_2m_max").getDouble(i).roundToInt(),
                    min = daily.getJSONArray("temperature_2m_min").getDouble(i).roundToInt(),
                    icon = describe(daily.getJSONArray("weather_code").getInt(i)).second,
                    rain = daily.getJSONArray("precipitation_probability_max").optInt(i, 0),
                )
            }
            WeatherDetail(
                now = now,
                feelsLike = current.getDouble("apparent_temperature").roundToInt(),
                humidity = current.getDouble("relative_humidity_2m").roundToInt(),
                wind = current.getDouble("wind_speed_10m").roundToInt(),
                sunrise = daily.getJSONArray("sunrise").getString(0).takeLast(5),
                sunset = daily.getJSONArray("sunset").getString(0).takeLast(5),
                hours = hours,
                days = days,
            )
        } catch (e: Exception) {
            null
        }
    }

    fun describe(code: Int): Pair<String, String> = when (code) {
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

/** Dias do mês que têm algum compromisso (para os pontinhos do calendário). */
suspend fun daysWithEvents(context: Context, year: Int, month: Int): Set<Int> = withContext(Dispatchers.IO) {
    if (!AgendaSource.hasPermission(context)) return@withContext emptySet()
    val cal = Calendar.getInstance().apply {
        clear(); set(year, month, 1, 0, 0, 0)
    }
    val start = cal.timeInMillis
    cal.add(Calendar.MONTH, 1)
    val end = cal.timeInMillis
    val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
    ContentUris.appendId(builder, start)
    ContentUris.appendId(builder, end)
    val out = HashSet<Int>()
    try {
        context.contentResolver.query(
            builder.build(),
            arrayOf(CalendarContract.Instances.BEGIN, CalendarContract.Instances.END, CalendarContract.Instances.ALL_DAY),
            null, null, null,
        )?.use { c ->
            val day = 24 * 60 * 60_000L
            while (c.moveToNext()) {
                val allDay = c.getInt(2) == 1
                // Eventos de dia inteiro vêm em UTC: corrige para o fuso local.
                val shift = if (allDay) -java.util.TimeZone.getDefault().getOffset(c.getLong(0)).toLong() else 0L
                var t = maxOf(c.getLong(0) + shift, start)
                val stop = minOf(c.getLong(1) + shift - 1, end - 1)
                var guard = 0
                while (t <= stop && guard < 40) {
                    val d = Calendar.getInstance().apply { timeInMillis = t }
                    if (d.get(Calendar.MONTH) == month) out += d.get(Calendar.DAY_OF_MONTH)
                    t += day
                    guard++
                }
                if (stop < t - day && c.getLong(1) <= c.getLong(0)) {
                    val d = Calendar.getInstance().apply { timeInMillis = c.getLong(0) + shift }
                    if (d.get(Calendar.MONTH) == month) out += d.get(Calendar.DAY_OF_MONTH)
                }
            }
        }
    } catch (e: Exception) {
    }
    out
}

fun quoteOfToday(): String {
    val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    return Config.QUOTES[day % Config.QUOTES.size]
}
