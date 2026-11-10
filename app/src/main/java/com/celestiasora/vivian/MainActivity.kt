package com.celestiasora.vivian

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.celestiasora.vivian.data.ThemeMode
import com.celestiasora.vivian.ui.LoginScreen
import com.celestiasora.vivian.ui.MainShell
import com.celestiasora.vivian.ui.VivianViewModel
import com.celestiasora.vivian.ui.theme.VivianTheme

class MainActivity : ComponentActivity() {

    private val vm: VivianViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        splash.setKeepOnScreenCondition { vm.state.value.booting }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        handleIntent(intent)
        setContent { Root(vm) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "vivian" && data.host == "auth") {
            vm.handleDeepLink(data.toString())
        }
    }
}

@Composable
private fun Root(vm: VivianViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val background by vm.background.collectAsStateWithLifecycle()

    VivianTheme(state.themeMode) {
        val view = LocalView.current
        // Match the resolved palette so system-bar icons stay legible in SYSTEM mode.
        val dark = when (state.themeMode) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
        }
        SideEffect {
            val window = (view.context as Activity).window
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }

        if (state.token == null) {
            LoginScreen(
                state = state,
                onSignIn = vm::signIn,
                onSignUp = vm::signUp,
                onUseToken = vm::useToken,
                onDismissError = vm::dismissAuthError,
                onConsumeToast = vm::consumeToast,
            )
        } else {
            MainShell(vm = vm, state = state, background = background)
        }
    }
}
