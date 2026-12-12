package com.tostes.royal

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.mutableStateOf
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class Reminder(val id: Long, val text: String, val done: Boolean, val at: Long?) {
    val whenLabel: String?
        get() {
            val t = at ?: return null
            val cal = Calendar.getInstance()
            val today = cal.get(Calendar.DAY_OF_YEAR)
            cal.timeInMillis = t
            val day = cal.get(Calendar.DAY_OF_YEAR)
            val hour = SimpleDateFormat("HH:mm", Locale("pt", "BR")).format(Date(t))
            return when (day - today) {
                0 -> "Hoje, $hour"
                1 -> "Amanhã, $hour"
                else -> SimpleDateFormat("dd/MM, HH:mm", Locale("pt", "BR")).format(Date(t))
            }
        }
}

/** Lembretes simples, guardados no próprio tablet, com aviso no horário (opcional). */
class ReminderStore(private val context: Context) {
    private val prefs = Prefs(context)
    val items = mutableStateOf(load())

    private fun load(): List<Reminder> = try {
        val arr = JSONArray(prefs.reminders)
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Reminder(
                id = o.getLong("id"),
                text = o.getString("text"),
                done = o.optBoolean("done", false),
                at = if (o.has("at") && !o.isNull("at")) o.getLong("at") else null,
            )
        }
    } catch (e: Exception) {
        emptyList()
    }

    private fun save(list: List<Reminder>) {
        items.value = list
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject().apply {
                    put("id", it.id)
                    put("text", it.text)
                    put("done", it.done)
                    put("at", it.at ?: JSONObject.NULL)
                },
            )
        }
        prefs.reminders = arr.toString()
    }

    /** Pendentes primeiro (os com horário em ordem), concluídos por último. */
    fun sorted(): List<Reminder> =
        items.value.sortedWith(compareBy<Reminder> { it.done }.thenBy { it.at ?: Long.MAX_VALUE }.thenByDescending { it.id })

    fun add(text: String, at: Long?) {
        if (text.isBlank()) return
        val r = Reminder(System.currentTimeMillis(), text.trim(), false, at)
        save(items.value + r)
        if (at != null) schedule(r)
    }

    fun toggle(id: Long) {
        save(items.value.map { if (it.id == id) it.copy(done = !it.done) else it })
        items.value.firstOrNull { it.id == id }?.let { if (it.done) cancel(it) else if (it.at != null) schedule(it) }
    }

    fun remove(id: Long) {
        items.value.firstOrNull { it.id == id }?.let { cancel(it) }
        save(items.value.filter { it.id != id })
    }

    fun clearDone() = save(items.value.filter { !it.done })

    private fun pending(r: Reminder): PendingIntent {
        val i = Intent(context, ReminderReceiver::class.java)
            .putExtra("id", r.id)
            .putExtra("text", r.text)
        return PendingIntent.getBroadcast(
            context,
            (r.id % Int.MAX_VALUE).toInt(),
            i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun schedule(r: Reminder) {
        val at = r.at ?: return
        if (at < System.currentTimeMillis()) return
        try {
            context.getSystemService(AlarmManager::class.java)
                .setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(r))
        } catch (e: Exception) {
        }
    }

    private fun cancel(r: Reminder) {
        try {
            context.getSystemService(AlarmManager::class.java).cancel(pending(r))
        } catch (e: Exception) {
        }
    }

    companion object {
        fun needsNotificationPermission(context: Context) =
            Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

        /** Atalhos de horário: "em 1 hora", "hoje 20h", "amanhã 9h". */
        fun inOneHour(): Long = System.currentTimeMillis() + 60 * 60_000L

        fun todayAt(hour: Int): Long = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        fun tomorrowAt(hour: Int): Long = todayAt(hour) + 24 * 60 * 60_000L
    }
}

/** Mostra a notificação do lembrete no horário marcado. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val text = intent.getStringExtra("text") ?: return
        val id = intent.getLongExtra("id", 0L)
        val nm = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel("lembretes", "Lembretes", NotificationManager.IMPORTANCE_HIGH),
            )
        }
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(context, "lembretes")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Lembrete")
            .setContentText(text)
            .setColor(0xFFC9A96E.toInt())
            .setAutoCancel(true)
            .setContentIntent(open)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        try {
            NotificationManagerCompat.from(context).notify((id % Int.MAX_VALUE).toInt(), n)
        } catch (e: SecurityException) {
        }
    }
}
