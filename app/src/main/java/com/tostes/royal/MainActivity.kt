package com.tostes.royal

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.tostes.royal.ui.LauncherRoot
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var state: LauncherState

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            state.resumeTick++
        }

    private val bindLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
            state.widgets.onBindResult(res.resultCode == RESULT_OK)
        }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == WidgetsHost.REQ_CONFIGURE) state.widgets.onConfigureResult(resultCode == RESULT_OK)
    }

    override fun onStart() {
        super.onStart()
        state.widgets.start()
    }

    override fun onStop() {
        super.onStop()
        state.widgets.stop()
    }

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = reloadApps()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        state = LauncherState(this, { permissionLauncher.launch(it) }, { bindLauncher.launch(it) })

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(this, packageReceiver, filter, ContextCompat.RECEIVER_EXPORTED)

        // Abre na hora com os ícones guardados; em seguida confere se algo mudou.
        lifecycleScope.launch {
            val cached = AppRepository.cached(this@MainActivity)
            if (cached.isNotEmpty() && state.apps.isEmpty()) state.apps = cached
            reloadApps()
        }
        setContent { LauncherRoot(state) }
    }

    private fun reloadApps() {
        lifecycleScope.launch {
            state.apps = AppRepository.load(this@MainActivity)
        }
    }

    private fun hideStatusBar() {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.statusBars())
    }

    override fun onResume() {
        super.onResume()
        hideStatusBar()
        state.resumeTick++
        state.lastTouch = System.currentTimeMillis()
        state.media.start()
        state.maybeShowBriefing()
    }

    override fun onPause() {
        super.onPause()
        state.exitSalon()
        state.media.stop()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideStatusBar()
    }

    /** Apertar o botão Home com algo aberto volta para a tela inicial limpa. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            state.exitSalon()
            state.editing = false
            state.closeAll()
            state.editOpen = false
        }
    }

    /** Com o teclado do tablet: começou a digitar na tela inicial, abre a busca. */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        state.lastTouch = System.currentTimeMillis()
        if (state.salonOpen) {
            if (event.action == KeyEvent.ACTION_UP) state.exitSalon()
            return true
        }
        val landscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val down = event.action == KeyEvent.ACTION_DOWN

        // Volume com o indicador do Royal (na tela inicial)
        if (event.keyCode == KeyEvent.KEYCODE_VOLUME_UP || event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            if (down) state.stepVolume(event.keyCode == KeyEvent.KEYCODE_VOLUME_UP)
            return true
        }
        val cmd = event.isCtrlPressed || event.isMetaPressed

        // Atalhos de teclado, estilo MacBook
        if (down && cmd) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_K, KeyEvent.KEYCODE_F -> { state.search("", landscape); return true }
                KeyEvent.KEYCODE_A -> { state.openDrawer(focus = true); return true }
                KeyEvent.KEYCODE_N -> { state.closeAll(); state.notificationsOpen = true; return true }
                KeyEvent.KEYCODE_D -> { state.closeAll(); state.dayTab = 0; state.dayPanelOpen = true; return true }
                KeyEvent.KEYCODE_E -> { state.closeAll(); state.edgeOpen = true; return true }
                KeyEvent.KEYCODE_L -> { state.closeAll(); state.lockScreen(); return true }
                KeyEvent.KEYCODE_SLASH -> { state.closeAll(); state.shortcutsHelpOpen = true; return true }
                KeyEvent.KEYCODE_W -> { state.closeAll(); state.editing = false; return true }
                in KeyEvent.KEYCODE_1..KeyEvent.KEYCODE_9 -> {
                    state.dockApps().getOrNull(event.keyCode - KeyEvent.KEYCODE_1)?.let { state.launch(it) }
                    return true
                }
            }
        }
        if (event.keyCode == KeyEvent.KEYCODE_SEARCH && down) {
            state.search("", landscape)
            return true
        }
        if (event.keyCode == KeyEvent.KEYCODE_ESCAPE && down) {
            state.closeAll()
            state.editing = false
            state.briefingOpen = false
            return true
        }

        // Começou a digitar na tela inicial: abre a busca (Spotlight deitado, gaveta em pé)
        val anythingOpen = state.drawerOpen || state.editOpen || state.spotlightOpen || state.dayPanelOpen ||
            state.notificationsOpen
        if (!anythingOpen && down && event.isPrintingKey && !cmd && !event.isAltPressed) {
            val ch = event.unicodeChar
            if (ch != 0 && !Character.isISOControl(ch) && !Character.isWhitespace(ch)) {
                state.search(String(Character.toChars(ch)), landscape)
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // Na tela inicial o "voltar" só fecha o que estiver aberto (tratado no Compose).
        state.exitSalon()
        state.briefingOpen = false
        state.editing = false
        state.closeAll()
        state.editOpen = false
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(packageReceiver)
        } catch (e: Exception) {
        }
    }
}
