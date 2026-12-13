package com.tostes.royal

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.FileOutputStream
import org.json.JSONArray
import org.json.JSONObject
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.provider.MediaStore
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale

data class AppEntry(
    val label: String,
    val pkg: String,
    val cls: String,
    val icon: ImageBitmap,
    val collection: AppCollection = AppCollection.Other,
    val installed: Long = 0L,
) {
    val key: String get() = "$pkg/$cls"
}

object AppRepository {
    private const val ICON_PX = 160

    private const val CACHE_VERSION = 2

    private fun iconDir(context: Context) = File(context.cacheDir, "icons").apply { mkdirs() }
    private fun listFile(context: Context) = File(context.filesDir, "apps_v$CACHE_VERSION.json")

    /**
     * Abertura instantânea: lê a lista e os ícones já prontos do último uso,
     * sem precisar redesenhar nada. Depois o load() confere se algo mudou.
     */
    suspend fun cached(context: Context): List<AppEntry> = withContext(Dispatchers.IO) {
        try {
            val arr = JSONArray(listFile(context).readText())
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                val f = File(iconDir(context), o.getString("icon"))
                val bmp = BitmapFactory.decodeFile(f.path) ?: return@mapNotNull null
                AppEntry(
                    label = o.getString("label"),
                    pkg = o.getString("pkg"),
                    cls = o.getString("cls"),
                    icon = bmp.asImageBitmap(),
                    collection = try { AppCollection.valueOf(o.getString("col")) } catch (e: Exception) { AppCollection.Other },
                    installed = o.optLong("installed", 0L),
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun load(context: Context): List<AppEntry> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        @Suppress("DEPRECATION")
        val infos = pm.queryIntentActivities(intent, 0)
        val collator = Collator.getInstance(Locale("pt", "BR"))
        val dir = iconDir(context)
        val out = JSONArray()
        val list = infos
            .filter { it.activityInfo.packageName != context.packageName }
            .mapNotNull { ri ->
                try {
                    val pkg = ri.activityInfo.packageName
                    @Suppress("DEPRECATION")
                    val info = try { pm.getPackageInfo(pkg, 0) } catch (e: Exception) { null }
                    val updated = info?.lastUpdateTime ?: 0L
                    // O ícone só é redesenhado quando o app foi instalado ou atualizado.
                    val name = (pkg + "_" + ri.activityInfo.name + "_" + updated).hashCode().toUInt().toString(16) + ".png"
                    val file = File(dir, name)
                    val bmp = (if (file.exists()) BitmapFactory.decodeFile(file.path) else null)
                        ?: ri.loadIcon(pm).toBitmapImage().also { b ->
                            try {
                                FileOutputStream(file).use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
                            } catch (e: Exception) {
                            }
                        }
                    val entry = AppEntry(
                        label = ri.loadLabel(pm).toString(),
                        pkg = pkg,
                        cls = ri.activityInfo.name,
                        icon = bmp.asImageBitmap(),
                        collection = collectionOf(ri.activityInfo.applicationInfo),
                        installed = info?.firstInstallTime ?: 0L,
                    )
                    out.put(
                        JSONObject()
                            .put("label", entry.label).put("pkg", entry.pkg).put("cls", entry.cls)
                            .put("icon", name).put("col", entry.collection.name).put("installed", entry.installed),
                    )
                    entry
                } catch (e: Exception) {
                    null
                }
            }
            .distinctBy { it.key }
            .sortedWith { a, b -> collator.compare(a.label, b.label) }
        try {
            listFile(context).writeText(out.toString())
        } catch (e: Exception) {
        }
        list
    }

    /** Cantos do quadrado suavizado dos ícones (fração do tamanho). */
    const val ICON_CORNER = 0.235f

    /**
     * Ícone original do app num quadrado de cantos suavizados (estilo iPad),
     * em vez da máscara redonda do sistema. Ícones antigos (não adaptativos) ficam como são.
     */
    fun Drawable.toImage(px: Int = ICON_PX): ImageBitmap = toBitmapImage(px).asImageBitmap()

    fun Drawable.toBitmapImage(px: Int = ICON_PX): Bitmap {
        if (this is AdaptiveIconDrawable) {
            val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val r = px * ICON_CORNER
            val clip = Path().apply { addRoundRect(RectF(0f, 0f, px.toFloat(), px.toFloat()), r, r, Path.Direction.CW) }
            canvas.clipPath(clip)
            // As camadas adaptativas têm 108dp, das quais só os 72dp do meio aparecem.
            val extra = (px * 0.25f).toInt()
            val bounds = Rect(-extra, -extra, px + extra, px + extra)
            background?.let { it.bounds = bounds; it.draw(canvas) } ?: canvas.drawColor(android.graphics.Color.WHITE)
            foreground?.let { it.bounds = bounds; it.draw(canvas) }
            return bmp
        }
        return toBitmap(px, px)
    }

    fun cameraPackage(context: Context): String? {
        val pm = context.packageManager
        @Suppress("DEPRECATION")
        return pm.resolveActivity(
            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
            PackageManager.MATCH_DEFAULT_ONLY,
        )?.activityInfo?.packageName
    }

    private val iconCache = HashMap<String, ImageBitmap?>()

    /** Ícone de um pacote qualquer (usado nas notificações). */
    fun iconFor(context: Context, pkg: String): ImageBitmap? = iconCache.getOrPut(pkg) {
        try {
            context.packageManager.getApplicationIcon(pkg).toImage(96)
        } catch (e: Exception) {
            null
        }
    }

    fun labelFor(context: Context, pkg: String): String = try {
        val pm = context.packageManager
        @Suppress("DEPRECATION")
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    } catch (e: Exception) {
        pkg
    }
}
