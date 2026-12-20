package com.celestiasora.vivian.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celestiasora.vivian.data.ThemeMode

private data class GatewayPalette(
    val bg: Color, val surface: Color, val highlight: Color, val fg: Color,
    val muted: Color, val accent: Color, val onAccent: Color, val border: Color,
)

private val lightGateway = GatewayPalette(
    Color(0xfffff6fa), Color(0xfffffbfd), Color(0xfffbe0ed), Color(0xff301c29),
    Color(0xff614a5b), Color(0xffa33567), Color.White, Color(0x21461937),
)
private val darkGateway = GatewayPalette(
    Color(0xff19191b), Color(0xff262629), Color(0xff42353f), Color(0xfff7f4f6),
    Color(0xffc5bdc4), Color(0xfff5c4dc), Color(0xff271923), Color(0x29f8f0f5),
)

private enum class GatewayMode { CHOOSER, EMAIL, REGISTER, TOKEN }

/** Native counterpart of /login. OAuth still enters the Android-specific provider flow. */
@Composable
fun NativeLoginScreen(
    state: AppState,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String) -> Unit,
    onUseToken: (String) -> Unit,
    onDismissError: () -> Unit,
    onConsumeToast: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val language = LocalUiLang.current
    val dark = when (state.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colors = if (dark) darkGateway else lightGateway
    var mode by rememberSaveable { mutableStateOf(GatewayMode.CHOOSER) }
    var email by remember { mutableStateOf(state.email) }
    var password by remember { mutableStateOf("") }
    var token by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showOther by rememberSaveable { mutableStateOf(false) }
    var languageOpen by remember { mutableStateOf(false) }
    var launchFailed by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.toast) {
        val message = state.toast ?: return@LaunchedEffect
        snackbar.showSnackbar(message)
        onConsumeToast()
    }

    fun changeMode(next: GatewayMode) {
        mode = next
        password = ""
        token = ""
        showPassword = false
        launchFailed = false
        onDismissError()
    }

    BackHandler(enabled = mode != GatewayMode.CHOOSER && !state.signingIn) {
        changeMode(GatewayMode.CHOOSER)
    }

    fun submit() {
        if (state.signingIn) return
        when (mode) {
            GatewayMode.CHOOSER -> {
                onDismissError()
                launchFailed = runCatching {
                    val uri = Uri.parse("${state.authUrl.trimEnd('/')}/auth/google/start?platform=android")
                    context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }.isFailure
            }
            GatewayMode.EMAIL -> onSignIn(email, password)
            GatewayMode.REGISTER -> onSignUp(email, password)
            GatewayMode.TOKEN -> if (token.isNotBlank()) onUseToken(token)
        }
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(
            if (dark) Brush.verticalGradient(listOf(colors.bg, colors.bg))
            else Brush.radialGradient(listOf(colors.highlight, colors.bg)),
        ).safeDrawingPadding().imePadding(),
    ) {
        val visibleHeight = maxHeight
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .heightIn(min = visibleHeight).padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp)).background(colors.surface)
                    .border(1.dp, colors.border, RoundedCornerShape(24.dp)).padding(23.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (state.booting && mode == GatewayMode.CHOOSER) {
                    CircularProgressIndicator(Modifier.size(22.dp), color = colors.accent, strokeWidth = 2.dp)
                    Spacer(Modifier.height(12.dp))
                    Text(gatewayText("checking"), color = colors.muted, fontSize = 16.sp)
                } else {
                    Text("👋", fontSize = 32.sp, modifier = Modifier.clearIconSemantics())
                    Spacer(Modifier.height(12.dp))
                    Text(
                        when (mode) {
                            GatewayMode.CHOOSER -> gatewayText("title")
                            GatewayMode.EMAIL -> tr("login.email")
                            GatewayMode.REGISTER -> tr("login.createAccount")
                            GatewayMode.TOKEN -> tr("login.pasteTitle")
                        },
                        modifier = Modifier.semantics { heading() },
                        color = colors.fg, fontSize = 24.sp, lineHeight = 32.sp,
                        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(10.dp))
                    when (mode) {
                        GatewayMode.CHOOSER -> Text(
                            gatewayText("body"), color = colors.muted, fontSize = 16.sp,
                            lineHeight = 26.sp, textAlign = TextAlign.Center,
                        )
                        GatewayMode.EMAIL, GatewayMode.REGISTER -> {
                            GatewayField(email, { email = it }, tr("login.email"), colors,
                                KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next))
                            Spacer(Modifier.height(10.dp))
                            GatewayField(
                                password, { password = it }, tr("login.password"), colors,
                                KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                                KeyboardActions(onDone = { submit() }), secret = !showPassword,
                                trailing = {
                                    TextButton(onClick = { showPassword = !showPassword }) {
                                        Text(tr(if (showPassword) "login.hide" else "login.show"), color = colors.accent)
                                    }
                                },
                            )
                            if (mode == GatewayMode.REGISTER) {
                                Text(tr("login.signUpNote"), Modifier.padding(top = 8.dp), color = colors.muted,
                                    fontSize = 12.sp, lineHeight = 18.sp, textAlign = TextAlign.Center)
                            }
                        }
                        GatewayMode.TOKEN -> {
                            Text(tr("login.pasteNote"), color = colors.muted, fontSize = 13.sp, lineHeight = 19.sp)
                            Spacer(Modifier.height(10.dp))
                            GatewayField(token, { token = it }, gatewayText("token"), colors,
                                KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                                KeyboardActions(onDone = { submit() }), secret = true)
                        }
                    }
                    val error = if (launchFailed) gatewayText("browserError") else state.authError
                    error?.let {
                        Text(it, Modifier.padding(top = 12.dp), color = colors.accent, fontSize = 14.sp,
                            lineHeight = 20.sp, textAlign = TextAlign.Center)
                    }
                    Spacer(Modifier.height(23.dp))
                    GatewayButton(
                        if (mode == GatewayMode.REGISTER) tr("login.createAccount") else tr("login.signIn"),
                        colors, primary = true, busy = state.signingIn,
                        enabled = mode != GatewayMode.TOKEN || token.isNotBlank(),
                        onClick = ::submit,
                    )
                    if (mode == GatewayMode.CHOOSER) {
                        Spacer(Modifier.height(16.dp))
                        val languageShape = RoundedCornerShape(12.dp)
                        Box {
                            OutlinedButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    languageOpen = true
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.fg),
                                border = androidx.compose.foundation.BorderStroke(1.dp, colors.border),
                                shape = languageShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.heightIn(min = 44.dp),
                            ) { Text("${gatewayText("language")}: ${language.nativeName} ⌄", fontSize = 14.sp) }
                            DropdownMenu(
                                expanded = languageOpen, onDismissRequest = { languageOpen = false },
                                modifier = Modifier.background(colors.surface),
                            ) {
                                supportedNativeLanguages.forEach { code ->
                                    val choice = uiLangFor(code)
                                    DropdownMenuItem(
                                        text = { Text(choice.nativeName, color = colors.fg) },
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            saveNativeAppLanguage(context, code)
                                            languageOpen = false
                                        },
                                    )
                                }
                            }
                        }
                        GatewayButton(gatewayText(if (showOther) "hideOther" else "other"), colors,
                            onClick = { showOther = !showOther })
                        if (showOther) {
                            GatewayButton(gatewayText("email"), colors, enabled = !state.signingIn,
                                onClick = { changeMode(GatewayMode.EMAIL) })
                            GatewayButton(tr("login.createAccount"), colors, enabled = !state.signingIn,
                                onClick = { changeMode(GatewayMode.REGISTER) })
                            GatewayButton(gatewayText("token"), colors, enabled = !state.signingIn,
                                onClick = { changeMode(GatewayMode.TOKEN) })
                        }
                    } else {
                        GatewayButton(gatewayText("back"), colors, enabled = !state.signingIn,
                            onClick = { changeMode(GatewayMode.CHOOSER) })
                    }
                }
            }
        }
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp))
    }
}

@Composable
private fun GatewayField(
    value: String, onChange: (String) -> Unit, label: String, colors: GatewayPalette,
    options: KeyboardOptions, actions: KeyboardActions = KeyboardActions.Default,
    secret: Boolean = false, trailing: (@Composable () -> Unit)? = null,
) {
    OutlinedTextField(
        value, onChange, modifier = Modifier.fillMaxWidth(), label = { Text(label) },
        singleLine = true, shape = RoundedCornerShape(12.dp), keyboardOptions = options,
        keyboardActions = actions, trailingIcon = trailing,
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = colors.fg, unfocusedTextColor = colors.fg,
            focusedLabelColor = colors.accent, unfocusedLabelColor = colors.muted,
            focusedBorderColor = colors.accent, unfocusedBorderColor = colors.border, cursorColor = colors.accent,
        ),
    )
}

@Composable
private fun GatewayButton(
    label: String, colors: GatewayPalette, primary: Boolean = false,
    busy: Boolean = false, enabled: Boolean = true, onClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(50)
    Box(
        Modifier.heightIn(min = 48.dp).clip(shape)
            .background(if (primary) colors.accent else Color.Transparent)
            .clickable(enabled = enabled && !busy, role = Role.Button, onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }).padding(horizontal = 17.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (busy) {
            CircularProgressIndicator(Modifier.size(18.dp), color = colors.onAccent, strokeWidth = 2.dp)
        } else {
            Text(label, color = (if (primary) colors.onAccent else colors.muted)
                .let { if (enabled) it else it.copy(alpha = .58f) },
                fontSize = if (primary) 16.sp else 14.sp, lineHeight = 19.sp,
                fontWeight = if (primary) FontWeight.SemiBold else FontWeight.Normal, textAlign = TextAlign.Center)
        }
    }
}

private fun Modifier.clearIconSemantics() = this.clearAndSetSemantics { }

@Composable
private fun gatewayText(key: String): String {
    val index = when (LocalUiLang.current) {
        UiLang.TH -> 0
        UiLang.EN -> 1
        UiLang.JA -> 2
        UiLang.KO -> 3
        UiLang.ZH -> 4
    }
    return requireNotNull(gatewayCopy[key])[index]
}

private val gatewayCopy = mapOf(
    "title" to listOf("เข้าสู่ระบบ Vivian", "Sign in to Vivian", "Vivian にログイン", "Vivian에 로그인", "登录 Vivian"),
    "body" to listOf("กดปุ่มด้านล่างเพื่อเข้าสู่ระบบ แล้วเจอกันใน Vivian Labs นะ!", "Use the button below to sign in. See you in Vivian Labs!", "下のボタンでログイン。Vivian Labs で会いましょう！", "아래 버튼으로 로그인해요. Vivian Labs에서 만나요!", "点下方按钮登录，Vivian Labs 见！"),
    "checking" to listOf("กำลังเช็กการเข้าสู่ระบบ…", "Checking your sign-in…", "ログインを確認中…", "로그인을 확인 중…", "正在检查登录状态…"),
    "language" to listOf("ภาษาแอป", "App language", "アプリ言語", "앱 언어", "应用语言"),
    "other" to listOf("วิธีเข้าสู่ระบบอื่น", "Other sign-in methods", "その他のログイン方法", "다른 로그인 방법", "其他登录方式"),
    "hideOther" to listOf("ซ่อนวิธีอื่น", "Hide other methods", "その他の方法を閉じる", "다른 방법 숨기기", "隐藏其他方式"),
    "email" to listOf("เข้าสู่ระบบด้วยอีเมล", "Sign in with email", "メールでログイン", "이메일로 로그인", "用电子邮件登录"),
    "token" to listOf("ใช้โทเคน", "Use a token", "トークンを使う", "토큰 사용", "使用令牌"),
    "back" to listOf("กลับ", "Back", "戻る", "뒤로", "返回"),
    "browserError" to listOf("เปิดเบราว์เซอร์ไม่ได้ ลองอีกครั้งนะ", "Couldn't open a browser. Try again.", "ブラウザーを開けませんでした。もう一度お試しください。", "브라우저를 열 수 없어요. 다시 시도해 주세요.", "无法打开浏览器，请重试。"),
)
