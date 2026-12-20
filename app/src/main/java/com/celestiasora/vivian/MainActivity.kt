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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.celestiasora.vivian.data.AppUpdater
import com.celestiasora.vivian.data.ThemeMode
import com.celestiasora.vivian.ui.NativeLoginScreen
import com.celestiasora.vivian.ui.MainShell
import com.celestiasora.vivian.ui.rememberNativeAppLanguage
import com.celestiasora.vivian.ui.UpdateDialog
import com.celestiasora.vivian.ui.UpdateLaunchTarget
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

    override fun onResume() {
        super.onResume()
        vm.onAppResumed()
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
    val context = LocalContext.current

    LaunchedEffect(state.updateLaunchEvent) {
        val event = state.updateLaunchEvent ?: return@LaunchedEffect
        if (!vm.consumeUpdateLaunchEvent(event)) return@LaunchedEffect
        runCatching {
            val intent = when (event.target) {
                UpdateLaunchTarget.UNKNOWN_SOURCES_SETTINGS -> AppUpdater.unknownSourcesIntent(context)
                UpdateLaunchTarget.INSTALL_APK -> AppUpdater.installApkIntent(context, requireNotNull(event.apkFile))
            }
            context.startActivity(intent)
        }.onFailure { error ->
            vm.reportInstallLaunchFailed(error.message ?: "Unable to launch installer")
        }
    }

    androidx.compose.runtime.CompositionLocalProvider(
        com.celestiasora.vivian.ui.LocalUiLang provides rememberNativeAppLanguage(),
    ) {
        VivianTheme(state.themeMode) {
        val view = LocalView.current
        val darkSignIn = state.token == null && (state.themeMode == ThemeMode.DARK ||
            (state.themeMode == ThemeMode.SYSTEM && isSystemInDarkTheme()))
        SideEffect {
            val window = (view.context as Activity).window
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkSignIn
            controller.isAppearanceLightNavigationBars = !darkSignIn
        }

        if (state.token == null) {
            NativeLoginScreen(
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

        UpdateDialog(
            state = state.updateState,
            onDownload = vm::startUpdateDownload,
            onCancelDownload = vm::cancelUpdateDownload,
            onDismiss = vm::dismissUpdateDialog,
            onOpenSettings = vm::onOpeningInstallSettings,
            onInstall = vm::launchApkInstaller,
        )
        }
    }
}
