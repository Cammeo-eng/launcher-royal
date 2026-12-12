package com.tostes.royal

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
                    )
                } catch (e: Exception) {
                    null
                }
            }
            .distinctBy { it.key }
            .sortedWith { a, b -> collator.compare(a.label, b.label) }
    }

    fun Drawable.toImage(px: Int = ICON_PX): ImageBitmap = toBitmap(px, px).asImageBitmap()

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
