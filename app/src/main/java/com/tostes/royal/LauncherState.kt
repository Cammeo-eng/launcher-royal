package com.tostes.royal

import android.app.Activity
import android.app.ActivityOptions
import android.app.SearchManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Tudo o que a interface precisa saber e fazer, num lugar só. */
class LauncherState(private val activity: Activity, private val requestPermission: (String) -> Unit) {
    val prefs = Prefs(activity)
    val media = MediaWatcher(activity)

    var apps by mutableStateOf<List<AppEntry>>(emptyList())

    var drawerOpen by mutableStateOf(false)
    var notificationsOpen by mutableStateOf(false)
    var dayPanelOpen by mutableStateOf(false)
    var editOpen by mutableStateOf(!prefs.onboarded)

    var briefingOpen by mutableStateOf(false)
    var salonOpen by mutableStateOf(false)
        private set
    var collection by mutableStateOf(AppCollection.All)

    /** Último toque na tela (para o modo salão). */
    var lastTouch = System.currentTimeMillis()

    var query by mutableStateOf("")
    var focusSearch by mutableStateOf(false)

    var dock by mutableStateOf(prefs.dock)
        private set
    var home by mutableStateOf(prefs.home)
        private set
    var recent by mutableStateOf(prefs.recent)
        private set
    var accent by mutableStateOf(prefs.accent)
        private set
    var blackBackground by mutableStateOf(prefs.blackBackground)
        private set

    /** Muda quando o usuário volta ao launcher, para rechecar permissões. */
    var resumeTick by mutableIntStateOf(0)

    private val cameraPkg: String? by lazy { AppRepository.cameraPackage(activity) }

    private fun resolve(token: String): String? = if (token == "CAMERA") cameraPkg else token

    fun appFor(pkg: String?): AppEntry? = if (pkg == null) null else apps.firstOrNull { it.pkg == pkg }

    fun dockApps(): List<AppEntry> = dock.mapNotNull { appFor(resolve(it)) }.distinctBy { it.pkg }

    fun homeApps(): List<AppEntry> = home.mapNotNull { appFor(it) }

    fun recentApps(max: Int): List<AppEntry> {
        val inDock = dockApps().map { it.pkg }.toSet()
        return recent.filter { it !in inDock }.mapNotNull { appFor(it) }.take(max)
    }

    fun isInDock(app: AppEntry) = dockApps().any { it.pkg == app.pkg }
    fun isOnHome(app: AppEntry) = home.contains(app.pkg)

    // ---------- Ações ----------

    fun launch(app: AppEntry, bounds: android.graphics.Rect? = null) {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(ComponentName(app.pkg, app.cls))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        val options = bounds?.let {
            intent.sourceBounds = it
            ActivityOptions.makeScaleUpAnimation(
                activity.window.decorView, it.left, it.top, it.width(), it.height(),
            ).toBundle()
        }
        try {
            activity.startActivity(intent, options)
            recordRecent(app.pkg)
        } catch (e: Exception) {
            toast("Não consegui abrir ${app.label}")
        }
        closeAll()
    }

    private fun recordRecent(pkg: String) {
        val list = (listOf(pkg) + recent.filter { it != pkg }).take(8)
        recent = list
        prefs.recent = list
    }

    fun toggleDock(app: AppEntry) {
        val current = dock.filter { resolve(it) != app.pkg }
        val next = if (isInDock(app)) current else (current + app.pkg).take(10)
        dock = next
        prefs.dock = next
    }

    fun toggleHome(app: AppEntry) {
        val next = if (isOnHome(app)) home - app.pkg else (home + app.pkg).take(12)
        home = next
        prefs.home = next
    }

    fun appInfo(app: AppEntry) = start(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.pkg}")),
    )

    fun uninstall(app: AppEntry) = start(
        Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.pkg}")),
    )

    fun webSearch(text: String) {
        val i = Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, text)
        if (!start(i, quiet = true)) {
            start(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(text))))
        }
        closeAll()
    }

    fun setAccentColor(value: Long) {
        accent = value
        prefs.accent = value
    }

    fun setBlack(value: Boolean) {
        blackBackground = value
        prefs.blackBackground = value
    }

    fun finishOnboarding() {
        prefs.onboarded = true
        editOpen = false
    }

    fun ask(permission: String) = requestPermission(permission)

    fun openDrawer(initial: String = "", focus: Boolean = false) {
        notificationsOpen = false
        dayPanelOpen = false
        query = initial
        focusSearch = focus
        drawerOpen = true
    }

    /** Boletim: aparece no primeiro acesso de cada dia. */
    fun maybeShowBriefing() {
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT).format(java.util.Date())
        if (prefs.lastBriefing != today && prefs.onboarded) {
            prefs.lastBriefing = today
            briefingOpen = true
        }
    }

    /** Relógio de salão: tela acesa com brilho baixo enquanto carrega. */
    fun enterSalon() {
        if (salonOpen) return
        closeAll()
        briefingOpen = false
        salonOpen = true
        activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val lp = activity.window.attributes
        lp.screenBrightness = 0.18f
        activity.window.attributes = lp
    }

    fun exitSalon() {
        if (!salonOpen) return
        salonOpen = false
        lastTouch = System.currentTimeMillis()
        activity.window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val lp = activity.window.attributes
        lp.screenBrightness = android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        activity.window.attributes = lp
    }

    fun closeAll() {
        collection = AppCollection.All
        drawerOpen = false
        notificationsOpen = false
        dayPanelOpen = false
        query = ""
        focusSearch = false
    }

    fun lockScreen() {
        val service = LockService.instance
        if (service != null && service.lock()) return
        toast("Ative “Royal” em Acessibilidade para bloquear com toque duplo")
        start(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    fun start(intent: Intent, quiet: Boolean = false): Boolean = try {
        activity.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        if (!quiet) toast("Não encontrei esse ajuste neste tablet")
        false
    } catch (e: SecurityException) {
        if (!quiet) toast("O Android não deixou abrir isso")
        false
    }

    fun toast(text: String) = Toast.makeText(activity, text, Toast.LENGTH_SHORT).show()

    val context get() = activity
}
