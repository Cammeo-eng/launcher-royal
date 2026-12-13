package com.tostes.royal

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import androidx.compose.runtime.mutableStateOf
import kotlin.math.roundToInt

data class PlacedWidget(val id: Int, val heightDp: Int)

/**
 * Widgets de verdade dos outros apps (Google Agenda, Spotify, Keep, clima…),
 * hospedados dentro do Royal como num launcher de fábrica.
 */
class WidgetsHost(private val activity: Activity, private val requestBind: (Intent) -> Unit) {
    companion object {
        const val HOST_ID = 4071
        const val REQ_CONFIGURE = 7001
    }

    val manager: AppWidgetManager = AppWidgetManager.getInstance(activity)
    val host = AppWidgetHost(activity, HOST_ID)
    private val sp = activity.getSharedPreferences("royal", Activity.MODE_PRIVATE)

    val placed = mutableStateOf(load())
    private var pending: Pair<Int, AppWidgetProviderInfo>? = null

    private fun load(): List<PlacedWidget> =
        (sp.getString("widgets", "") ?: "").split(",").mapNotNull { part ->
            val bits = part.split(":")
            val id = bits.getOrNull(0)?.toIntOrNull() ?: return@mapNotNull null
            PlacedWidget(id, bits.getOrNull(1)?.toIntOrNull() ?: 180)
        }

    private fun save(list: List<PlacedWidget>) {
        placed.value = list
        sp.edit().putString("widgets", list.joinToString(",") { "${it.id}:${it.heightDp}" }).apply()
    }

    fun start() = try { host.startListening() } catch (e: Exception) { }
    fun stop() = try { host.stopListening() } catch (e: Exception) { }

    /** Todos os widgets disponíveis no tablet, agrupados pelo app. */
    fun providers(): List<AppWidgetProviderInfo> = try {
        manager.installedProviders
            .filter { it.provider.packageName != activity.packageName }
            .sortedBy { AppRepository.labelFor(activity, it.provider.packageName).lowercase() }
    } catch (e: Exception) {
        emptyList()
    }

    fun info(id: Int): AppWidgetProviderInfo? = try { manager.getAppWidgetInfo(id) } catch (e: Exception) { null }

    fun add(provider: AppWidgetProviderInfo) {
        val id = host.allocateAppWidgetId()
        pending = id to provider
        val allowed = try {
            manager.bindAppWidgetIdIfAllowed(id, provider.provider)
        } catch (e: Exception) {
            false
        }
        if (allowed) {
            configureOrFinish()
        } else {
            requestBind(
                Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider.provider),
            )
        }
    }

    /** Resposta da tela "Permitir que o Royal crie widgets?". */
    fun onBindResult(ok: Boolean) {
        if (ok) configureOrFinish() else cancelPending()
    }

    private fun configureOrFinish() {
        val (id, provider) = pending ?: return
        if (provider.configure != null) {
            try {
                host.startAppWidgetConfigureActivityForResult(activity, id, 0, REQ_CONFIGURE, null)
                return
            } catch (e: Exception) {
            }
        }
        finish()
    }

    /** Resposta da tela de configuração do próprio widget. */
    fun onConfigureResult(ok: Boolean) {
        if (ok) finish() else cancelPending()
    }

    private fun finish() {
        val (id, provider) = pending ?: return
        pending = null
        val density = activity.resources.displayMetrics.density
        val h = (provider.minHeight / density).roundToInt().coerceIn(110, 420)
        save(placed.value + PlacedWidget(id, (h + 20).coerceAtMost(440)))
    }

    private fun cancelPending() {
        pending?.let { (id, _) -> try { host.deleteAppWidgetId(id) } catch (e: Exception) { } }
        pending = null
    }

    fun remove(id: Int) {
        try { host.deleteAppWidgetId(id) } catch (e: Exception) { }
        save(placed.value.filter { it.id != id })
    }

    fun resize(id: Int, deltaDp: Int) {
        save(placed.value.map { if (it.id == id) it.copy(heightDp = (it.heightDp + deltaDp).coerceIn(100, 640)) else it })
    }

    fun move(id: Int, toIndex: Int) {
        val list = placed.value.toMutableList()
        val from = list.indexOfFirst { it.id == id }
        if (from < 0) return
        val item = list.removeAt(from)
        list.add(toIndex.coerceIn(0, list.size), item)
        save(list)
    }
}
