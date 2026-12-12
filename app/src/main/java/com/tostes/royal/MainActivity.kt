package com.tostes.royal

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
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

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = reloadApps()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        state = LauncherState(this) { permissionLauncher.launch(it) }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(this, packageReceiver, filter, ContextCompat.RECEIVER_EXPORTED)

        reloadApps()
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
            state.closeAll()
            state.editOpen = false
        }
    }

    /** Com o teclado do tablet: começou a digitar na tela inicial, abre a busca. */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        state.lastTouch = System.currentTimeMillis()
        if (state.salonOpen) {
            state.exitSalon()
            return true
        }
        if (!state.drawerOpen && !state.editOpen && event.action == KeyEvent.ACTION_DOWN && event.isPrintingKey &&
            !event.isCtrlPressed && !event.isAltPressed
        ) {
            val ch = event.unicodeChar
            if (ch != 0 && !Character.isISOControl(ch) && !Character.isWhitespace(ch)) {
                state.openDrawer(initial = String(Character.toChars(ch)), focus = true)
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
        if (state.drawerOpen || state.notificationsOpen || state.dayPanelOpen || state.editOpen) {
            state.closeAll()
            state.editOpen = false
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(packageReceiver)
        } catch (e: Exception) {
        }
    }
}
