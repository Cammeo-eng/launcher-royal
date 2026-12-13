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
data class Folder(val id: String, val name: String, val apps: List<String>)

class LauncherState(
    private val activity: Activity,
    private val requestPermission: (String) -> Unit,
    requestBind: (Intent) -> Unit,
) {
    val widgets = WidgetsHost(activity, requestBind)
    var widgetPickerOpen by mutableStateOf(false)

    /** Página da tela inicial: 0 principal, 1 widgets. */
    var page by mutableStateOf(0)
    var pageRequest by mutableIntStateOf(-1)
    var openFolderId by mutableStateOf<String?>(null)

    val prefs = Prefs(activity)
    val media = MediaWatcher(activity)

    var apps by mutableStateOf<List<AppEntry>>(emptyList())

    var drawerOpen by mutableStateOf(false)
    var notificationsOpen by mutableStateOf(false)
    var dayPanelOpen by mutableStateOf(false)
    var editOpen by mutableStateOf(!prefs.onboarded)

    /** Modo edição: ícones tremendo, arrastar para reorganizar. */
    var editing by mutableStateOf(false)
    var spotlightOpen by mutableStateOf(false)
    var edgeOpen by mutableStateOf(false)
    var shortcutsHelpOpen by mutableStateOf(false)
    var libraryView by mutableStateOf(prefs.libraryView)
    var libraryFilter by mutableStateOf(0)
    var librarySort by mutableStateOf(0)

    /** Aba do painel do dia: 0 Hoje, 1 Clima, 2 Notícias. */
    var dayTab by mutableStateOf(0)

    val reminders = ReminderStore(activity)

    var briefingOpen by mutableStateOf(false)
    var salonOpen by mutableStateOf(false)
        private set
    var collection by mutableStateOf(AppCollection.All)

    /** Quando um ícone foi segurado por último (para não confundir com segurar o fundo). */
    var lastIconLongPress = 0L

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

    fun homeApps(): List<AppEntry> = home.flatMap { t -> folderOf(t)?.apps ?: listOf(t) }.mapNotNull { appFor(it) }

    fun recentApps(max: Int): List<AppEntry> {
        val inDock = dockApps().map { it.pkg }.toSet()
        return recent.filter { it !in inDock }.mapNotNull { appFor(it) }.take(max)
    }

    fun isInDock(app: AppEntry) = dockApps().any { it.pkg == app.pkg }
    fun isOnHome(app: AppEntry) = home.contains(app.pkg) || folders.values.any { app.pkg in it.apps }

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
        folders.values.firstOrNull { app.pkg in it.apps }?.let {
            removeFromFolder(it.id, app.pkg)
            updateHome(home - app.pkg)
            return
        }
        val next = if (isOnHome(app)) home - app.pkg else (home + app.pkg).take(15)
        home = next
        prefs.home = next
    }

    // ---------- Pastas ----------

    var folders by mutableStateOf(loadFolders())
        private set

    private fun loadFolders(): Map<String, Folder> = try {
        val o = org.json.JSONObject(activity.getSharedPreferences("royal", 0).getString("folders", "{}") ?: "{}")
        o.keys().asSequence().associateWith { id ->
            val f = o.getJSONObject(id)
            val arr = f.getJSONArray("apps")
            Folder(id, f.getString("name"), (0 until arr.length()).map { arr.getString(it) })
        }
    } catch (e: Exception) {
        emptyMap()
    }

    private fun saveFolders(map: Map<String, Folder>) {
        folders = map
        val o = org.json.JSONObject()
        map.values.forEach { f ->
            o.put(f.id, org.json.JSONObject().put("name", f.name).put("apps", org.json.JSONArray(f.apps)))
        }
        activity.getSharedPreferences("royal", 0).edit().putString("folders", o.toString()).apply()
    }

    private fun updateHome(list: List<String>) {
        home = list
        prefs.home = list
    }

    fun folderOf(token: String): Folder? = if (token.startsWith("folder:")) folders[token.removePrefix("folder:")] else null

    /** Soltar um app em cima de outro cria uma pasta; em cima de uma pasta, entra nela. */
    fun mergeOnHome(fromToken: String, targetToken: String) {
        if (fromToken == targetToken || fromToken.startsWith("folder:")) return
        val target = folderOf(targetToken)
        if (target != null) {
            saveFolders(folders + (target.id to target.copy(apps = target.apps + fromToken)))
            updateHome(home - fromToken)
        } else {
            val id = System.currentTimeMillis().toString(36)
            val name = suggestFolderName(listOf(targetToken, fromToken))
            saveFolders(folders + (id to Folder(id, name, listOf(targetToken, fromToken))))
            updateHome(home.map { if (it == targetToken) "folder:$id" else it } - fromToken)
        }
    }

    private fun suggestFolderName(pkgs: List<String>): String {
        val cols = pkgs.mapNotNull { appFor(it)?.collection }.distinct()
        return if (cols.size == 1 && cols[0] != AppCollection.Other) cols[0].title else "Pasta"
    }

    fun renameFolder(id: String, name: String) {
        val f = folders[id] ?: return
        saveFolders(folders + (id to f.copy(name = name.ifBlank { "Pasta" })))
    }

    fun removeFromFolder(id: String, pkg: String) {
        val f = folders[id] ?: return
        val rest = f.apps - pkg
        val token = "folder:$id"
        val idx = home.indexOf(token)
        if (rest.size >= 2) {
            saveFolders(folders + (id to f.copy(apps = rest)))
            updateHome(home.toMutableList().apply { add((idx + 1).coerceIn(0, size), pkg) })
        } else {
            // Pasta com um app só deixa de existir
            saveFolders(folders - id)
            updateHome(home.flatMap { if (it == token) rest + pkg else listOf(it) })
            openFolderId = null
        }
    }

    // ---------- Modo edição ----------

    fun moveHome(fromPkg: String, toPkg: String) {
        val list = home.toMutableList()
        val from = list.indexOf(fromPkg)
        val to = list.indexOf(toPkg)
        if (from < 0 || to < 0 || from == to) return
        list.add(to, list.removeAt(from))
        home = list
        prefs.home = list
    }

    fun moveDock(fromPkg: String, toPkg: String) {
        val list = dock.toMutableList()
        val from = list.indexOfFirst { resolve(it) == fromPkg }
        val to = list.indexOfFirst { resolve(it) == toPkg }
        if (from < 0 || to < 0 || from == to) return
        list.add(to, list.removeAt(from))
        dock = list
        prefs.dock = list
    }

    fun removeFromHome(app: AppEntry) {
        home = home - app.pkg
        prefs.home = home
    }

    fun removeFromDock(app: AppEntry) {
        dock = dock.filter { resolve(it) != app.pkg }
        prefs.dock = dock
    }

    fun chooseLibraryView(list: Boolean) {
        libraryView = list
        prefs.libraryView = list
    }

    // ---------- Atalhos dos apps (segurar o ícone) ----------

    private val launcherApps by lazy { activity.getSystemService(android.content.pm.LauncherApps::class.java) }

    fun shortcutsFor(app: AppEntry): List<android.content.pm.ShortcutInfo> = try {
        if (launcherApps.hasShortcutHostPermission()) {
            val q = android.content.pm.LauncherApps.ShortcutQuery()
                .setPackage(app.pkg)
                .setQueryFlags(
                    android.content.pm.LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        android.content.pm.LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        android.content.pm.LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED,
                )
            (launcherApps.getShortcuts(q, android.os.Process.myUserHandle()) ?: emptyList())
                .filter { it.isEnabled }
                .sortedBy { it.rank }
                .take(4)
        } else {
            emptyList()
        }
    } catch (e: Exception) {
        emptyList()
    }

    fun shortcutIcon(info: android.content.pm.ShortcutInfo): androidx.compose.ui.graphics.ImageBitmap? = try {
        launcherApps.getShortcutIconDrawable(info, activity.resources.displayMetrics.densityDpi)
            ?.let { with(AppRepository) { it.toImage(72) } }
    } catch (e: Exception) {
        null
    }

    fun startShortcut(info: android.content.pm.ShortcutInfo) {
        try {
            launcherApps.startShortcut(info, null, null)
            recordRecent(info.`package`)
        } catch (e: Exception) {
            toast("Não consegui abrir esse atalho")
        }
        closeAll()
    }

    // ---------- Brilho e volume (com indicador elegante) ----------

    /** Indicador flutuante: "volume" ou "brilho", com o nível de 0 a 1. */
    var hudKind by mutableStateOf<String?>(null)
    var hudLevel by mutableStateOf(0f)
    var hudTick by mutableIntStateOf(0)

    fun showHud(kind: String, level: Float) {
        hudKind = kind
        hudLevel = level.coerceIn(0f, 1f)
        hudTick++
    }

    /** Muda o brilho só desta tela, na hora, enquanto o dedo arrasta (curva perceptual). */
    fun previewBrightness(v: Float) {
        val lp = activity.window.attributes
        lp.screenBrightness = (v * v).coerceIn(0.01f, 1f)
        activity.window.attributes = lp
    }

    /** Grava o brilho no sistema ao soltar o dedo e devolve o controle ao Android. */
    fun commitBrightness(v: Float) {
        try {
            val cr = activity.contentResolver
            Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
            Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, (v * v * 255).toInt().coerceIn(1, 255))
        } catch (e: Exception) {
        }
        if (!salonOpen) {
            val lp = activity.window.attributes
            lp.screenBrightness = android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            activity.window.attributes = lp
        }
    }

    /** Teclas de volume: ajusta em silêncio (sem a barra do sistema) e mostra o indicador do Royal. */
    fun stepVolume(up: Boolean) {
        val am = activity.getSystemService(android.media.AudioManager::class.java)
        val stream = android.media.AudioManager.STREAM_MUSIC
        am.adjustStreamVolume(
            stream,
            if (up) android.media.AudioManager.ADJUST_RAISE else android.media.AudioManager.ADJUST_LOWER,
            0,
        )
        val max = am.getStreamMaxVolume(stream).coerceAtLeast(1)
        showHud("volume", am.getStreamVolume(stream).toFloat() / max)
    }

    // ---------- Ferramentas ----------

    private var torchOn = false

    fun toggleTorch(): Boolean {
        return try {
            val cm = activity.getSystemService(android.hardware.camera2.CameraManager::class.java)
            val id = cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
            if (id == null) {
                toast("Este tablet não tem lanterna")
                false
            } else {
                torchOn = !torchOn
                cm.setTorchMode(id, torchOn)
                torchOn
            }
        } catch (e: Exception) {
            toast("Não consegui ligar a lanterna")
            false
        }
    }

    fun screenshot() {
        closeAll()
        val service = LockService.instance
        if (service == null) {
            toast("Ative “Royal” em Acessibilidade para tirar print por aqui")
            start(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            return
        }
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ service.screenshot() }, 600)
    }

    fun openFirst(vararg intents: Intent) {
        for (i in intents) if (start(i, quiet = true)) {
            closeAll()
            return
        }
        toast("Não encontrei um app para isso")
    }

    fun openPackage(vararg pkgs: String): Boolean {
        for (p in pkgs) {
            val i = activity.packageManager.getLaunchIntentForPackage(p) ?: continue
            if (start(i, quiet = true)) {
                closeAll()
                return true
            }
        }
        return false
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
        editing = false
        spotlightOpen = false
        edgeOpen = false
        notificationsOpen = false
        dayPanelOpen = false
        query = initial
        focusSearch = focus
        drawerOpen = true
    }

    /** Boletim: aparece no primeiro acesso de cada dia. */
    fun openSpotlight(initial: String = "") {
        closeAll()
        editing = false
        query = initial
        focusSearch = true
        spotlightOpen = true
    }

    /** Teclado acoplado e tela deitada: modo MacBook. Em pé: modo iPad. */
    fun search(initial: String = "", landscape: Boolean) {
        if (landscape) openSpotlight(initial) else openDrawer(initial, focus = true)
    }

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
        widgetPickerOpen = false
        openFolderId = null
        spotlightOpen = false
        edgeOpen = false
        shortcutsHelpOpen = false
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
