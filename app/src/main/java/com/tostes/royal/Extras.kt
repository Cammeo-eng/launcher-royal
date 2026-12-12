package com.tostes.royal

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

// ---------------------------------------------------------------- Coleções

/** Coleções automáticas da gaveta, a partir da categoria que cada app declara. */
enum class AppCollection(val title: String) {
    All("Todos"),
    Social("Social"),
    Media("Música e vídeo"),
    Photos("Fotos"),
    Work("Trabalho"),
    Travel("Notícias e mapas"),
    Games("Jogos"),
    Other("Outros"),
}

fun collectionOf(info: ApplicationInfo): AppCollection {
    @Suppress("DEPRECATION")
    if ((info.flags and ApplicationInfo.FLAG_IS_GAME) != 0) return AppCollection.Games
    return when (info.category) {
        ApplicationInfo.CATEGORY_SOCIAL -> AppCollection.Social
        ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO -> AppCollection.Media
        ApplicationInfo.CATEGORY_IMAGE -> AppCollection.Photos
        ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppCollection.Work
        ApplicationInfo.CATEGORY_NEWS, ApplicationInfo.CATEGORY_MAPS -> AppCollection.Travel
        ApplicationInfo.CATEGORY_GAME -> AppCollection.Games
        else -> AppCollection.Other
    }
}

// ---------------------------------------------------------------- Contatos

data class Contact(val id: Long, val lookup: String, val name: String, val photo: ImageBitmap?) {
    val initials: String
        get() = name.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1).uppercase() }

    fun open(state: LauncherState) {
        val uri = ContactsContract.Contacts.getLookupUri(id, lookup)
        state.start(Intent(Intent.ACTION_VIEW, uri))
        state.closeAll()
    }
}

object ContactsSource {
    fun hasPermission(context: Context) =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    private val projection = arrayOf(
        ContactsContract.Contacts._ID,
        ContactsContract.Contacts.LOOKUP_KEY,
        ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
        ContactsContract.Contacts.PHOTO_THUMBNAIL_URI,
    )

    suspend fun favorites(context: Context, limit: Int = 6): List<Contact> = withContext(Dispatchers.IO) {
        if (!hasPermission(context)) return@withContext emptyList()
        read(
            context,
            ContactsContract.Contacts.CONTENT_URI,
            "${ContactsContract.Contacts.STARRED} = 1",
            limit,
        )
    }

    suspend fun search(context: Context, text: String, limit: Int = 4): List<Contact> = withContext(Dispatchers.IO) {
        if (!hasPermission(context) || text.isBlank()) return@withContext emptyList()
        read(
            context,
            Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_FILTER_URI, Uri.encode(text)),
            null,
            limit,
        )
    }

    private fun read(context: Context, uri: Uri, selection: String?, limit: Int): List<Contact> {
        val out = mutableListOf<Contact>()
        try {
            context.contentResolver.query(
                uri, projection, selection, null,
                "${ContactsContract.Contacts.DISPLAY_NAME_PRIMARY} COLLATE LOCALIZED ASC",
            )?.use { c ->
                while (c.moveToNext() && out.size < limit) {
                    val name = c.getString(2) ?: continue
                    val photoUri = c.getString(3)
                    out += Contact(
                        id = c.getLong(0),
                        lookup = c.getString(1) ?: "",
                        name = name,
                        photo = photoUri?.let { loadPhoto(context, Uri.parse(it)) },
                    )
                }
            }
        } catch (e: Exception) {
        }
        return out
    }

    private fun loadPhoto(context: Context, uri: Uri): ImageBitmap? = try {
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
    } catch (e: Exception) {
        null
    }

    @Suppress("unused")
    private fun contactUri(id: Long) = ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, id)
}

// ---------------------------------------------------------------- Calculadora

/** Faz contas digitadas na busca: "2450*0,1", "(30+12)/4", "15% de 200" vira 15%*200. */
object Calc {
    private val allowed = Regex("^[0-9+\\-*/x×÷().,%^ ]+$")

    fun evaluate(input: String): String? {
        var text = input.trim().lowercase(Locale.ROOT).replace(" de ", "*")
        if (!allowed.matches(text)) return null
        if (!text.any { it.isDigit() }) return null
        if (!text.any { it in "+-*/x×÷%^" } || text.matches(Regex("^-?[0-9.,]+$"))) return null
        text = text.replace("x", "*").replace("×", "*").replace("÷", "/").replace(" ", "")
        // vírgula é o decimal brasileiro; ponto vira separador de milhar quando há vírgula
        text = if (text.contains(',')) text.replace(".", "").replace(',', '.') else text
        return try {
            val p = Parser(text)
            val v = p.parseExpression()
            if (p.pos != text.length || v.isNaN() || v.isInfinite()) null else format(v)
        } catch (e: Exception) {
            null
        }
    }

    private fun format(v: Double): String {
        val bd = BigDecimal(v).setScale(8, RoundingMode.HALF_UP).stripTrailingZeros()
        val df = DecimalFormat("#,##0.########", DecimalFormatSymbols(Locale("pt", "BR")))
        return df.format(bd)
    }

    private class Parser(val s: String) {
        var pos = 0

        fun parseExpression(): Double {
            var v = parseTerm()
            while (pos < s.length) {
                when (s[pos]) {
                    '+' -> { pos++; v += parseTerm() }
                    '-' -> { pos++; v -= parseTerm() }
                    else -> return v
                }
            }
            return v
        }

        fun parseTerm(): Double {
            var v = parsePower()
            while (pos < s.length) {
                when (s[pos]) {
                    '*' -> { pos++; v *= parsePower() }
                    '/' -> { pos++; v /= parsePower() }
                    else -> return v
                }
            }
            return v
        }

        fun parsePower(): Double {
            val b = parseUnary()
            if (pos < s.length && s[pos] == '^') {
                pos++
                return Math.pow(b, parsePower())
            }
            return b
        }

        fun parseUnary(): Double {
            if (pos < s.length && s[pos] == '-') { pos++; return -parseUnary() }
            if (pos < s.length && s[pos] == '+') { pos++; return parseUnary() }
            var v = parseAtom()
            while (pos < s.length && s[pos] == '%') { pos++; v /= 100.0 }
            return v
        }

        fun parseAtom(): Double {
            if (pos < s.length && s[pos] == '(') {
                pos++
                val v = parseExpression()
                if (pos < s.length && s[pos] == ')') pos++
                return v
            }
            val start = pos
            while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
            if (start == pos) throw IllegalArgumentException("número esperado")
            return s.substring(start, pos).toDouble()
        }
    }
}
