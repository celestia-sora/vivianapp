package com.celestiasora.vivian

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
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

    // The single language setting drives the interface translation app-wide.
    androidx.compose.runtime.CompositionLocalProvider(
        com.celestiasora.vivian.ui.LocalUiLang provides com.celestiasora.vivian.ui.uiLangFor(state.language),
    ) {
        VivianTheme(state.themeMode) {
        val view = LocalView.current
        // The web build is light-only, so the system bars always use dark icons.
        SideEffect {
            val window = (view.context as Activity).window
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = true
            controller.isAppearanceLightNavigationBars = true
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
}
