package com.tostes.royal

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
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

    suspend fun load(context: Context): List<AppEntry> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        @Suppress("DEPRECATION")
        val infos = pm.queryIntentActivities(intent, 0)
        val collator = Collator.getInstance(Locale("pt", "BR"))
        infos
            .filter { it.activityInfo.packageName != context.packageName }
            .mapNotNull { ri ->
                try {
                    AppEntry(
                        label = ri.loadLabel(pm).toString(),
                        pkg = ri.activityInfo.packageName,
                        cls = ri.activityInfo.name,
                        icon = ri.loadIcon(pm).toImage(),
                        collection = collectionOf(ri.activityInfo.applicationInfo),
                        installed = try {
                            @Suppress("DEPRECATION")
                            pm.getPackageInfo(ri.activityInfo.packageName, 0).firstInstallTime
                        } catch (e: Exception) {
                            0L
                        },
                    )
                } catch (e: Exception) {
                    null
                }
            }
            .distinctBy { it.key }
            .sortedWith { a, b -> collator.compare(a.label, b.label) }
    }

    /** Cantos do quadrado suavizado dos ícones (fração do tamanho). */
    const val ICON_CORNER = 0.235f

    /**
     * Ícone original do app num quadrado de cantos suavizados (estilo iPad),
     * em vez da máscara redonda do sistema. Ícones antigos (não adaptativos) ficam como são.
     */
    fun Drawable.toImage(px: Int = ICON_PX): ImageBitmap {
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
            return bmp.asImageBitmap()
        }
        return toBitmap(px, px).asImageBitmap()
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
