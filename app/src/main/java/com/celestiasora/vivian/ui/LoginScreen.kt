package com.celestiasora.vivian.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celestiasora.vivian.ui.theme.AccentDeep
import com.celestiasora.vivian.ui.theme.Ink
import com.celestiasora.vivian.ui.theme.InkMuted
import com.celestiasora.vivian.ui.theme.InkSoft
import com.celestiasora.vivian.ui.theme.Rose
import com.celestiasora.vivian.ui.theme.SystemSans

private enum class AuthMode { SIGN_IN, SIGN_UP }

@Composable
fun LoginScreen(
    state: AppState,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String) -> Unit,
    onUseToken: (String) -> Unit,
    onDismissError: () -> Unit,
    onConsumeToast: () -> Unit,
) {
    var mode by remember { mutableStateOf(AuthMode.SIGN_IN) }
    var email by remember { mutableStateOf(state.email) }
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var tokenDialog by remember { mutableStateOf(false) }
    var helpExpanded by remember { mutableStateOf(false) }
    var googleOpened by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.toast) {
        val message = state.toast ?: return@LaunchedEffect
        onConsumeToast()
        snackbar.showSnackbar(message)
    }

    val submit = {
        if (mode == AuthMode.SIGN_IN) onSignIn(email, password) else onSignUp(email, password)
    }

    Box(Modifier.fillMaxSize()) {
        LoginBackdrop()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // login-brand
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BrandMark(size = 24.dp, color = Color(0xFF5F5470))
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Vivian",
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Medium,
                        fontSize = 29.sp,
                        letterSpacing = (-1.74).sp,
                        color = Ink,
                    ),
                )
            }

            Spacer(Modifier.height(22.dp))

            // login-card
            Column(
                modifier = Modifier
                    .widthIn(max = 456.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xE6FFFFFF), Color(0x80FFFFFF)),
                        )
                    )
                    .border(1.dp, Color(0x1F241329), RoundedCornerShape(26.dp))
                    .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 25.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                LoginConstellation()

                Spacer(Modifier.height(14.dp))

                Text(
                    text = "PRIVATE ENTRANCE",
                    style = TextStyle(
                        fontFamily = SystemSans,
                        fontSize = 9.sp,
                        letterSpacing = 2.1.sp,
                        color = Color(0xFF8A6FB5),
                    ),
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "ยินดีต้อนรับกลับ",
                    style = TextStyle(fontFamily = Family, fontSize = 30.sp, lineHeight = 38.sp, color = Ink),
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "วิเวียนรอคุณอยู่",
                    style = TextStyle(fontFamily = Family, fontSize = 30.sp, lineHeight = 38.sp, color = Color(0xFF7C6AA8)),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(19.dp))
                Text(
                    text = "คุยกับวิเวียนด้วยข้อความหรือเสียง ทุกความทรงจำของคุณจะถูกเก็บไว้อย่างปลอดภัย",
                    style = TextStyle(
                        fontFamily = Family,
                        fontSize = 16.sp,
                        lineHeight = 25.sp,
                        color = InkSoft,
                    ),
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(26.dp))

                // Mode pills
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    ModePill("เข้าสู่ระบบ", mode == AuthMode.SIGN_IN) {
                        mode = AuthMode.SIGN_IN
                        onDismissError()
                    }
                    ModePill("สมัครสมาชิก", mode == AuthMode.SIGN_UP) {
                        mode = AuthMode.SIGN_UP
                        onDismissError()
                    }
                }

                Spacer(Modifier.height(16.dp))

                WebTextField(
                    value = email,
                    onValueChange = { email = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = "อีเมล",
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                    ),
                )
                Spacer(Modifier.height(10.dp))
                WebTextField(
                    value = password,
                    onValueChange = { password = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = "รหัสผ่าน",
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    trailing = {
                        Text(
                            text = if (visible) "ซ่อน" else "ดู",
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { visible = !visible }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            style = TextStyle(fontFamily = SystemSans, fontSize = 12.sp, color = InkMuted),
                        )
                    },
                )

                if (state.authError != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = state.authError,
                        modifier = Modifier.fillMaxWidth(),
                        style = TextStyle(fontFamily = Family, fontSize = 14.sp, lineHeight = 21.sp, color = Rose),
                        textAlign = TextAlign.Center,
                    )
                }

                Spacer(Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(Ink)
                        .clickable(enabled = !state.signingIn, onClick = submit),
                    contentAlignment = Alignment.Center,
                ) {
                    if (state.signingIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFFF2ECF7),
                        )
                    } else {
                        Text(
                            text = if (mode == AuthMode.SIGN_IN) "เข้าสู่ระบบ" else "สร้างบัญชี",
                            style = TextStyle(
                                fontFamily = Family,
                                fontSize = 18.sp,
                                color = Color(0xFFF2ECF7),
                            ),
                        )
                    }
                }

                if (mode == AuthMode.SIGN_UP) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "เราจะส่งลิงก์ยืนยันไปที่อีเมลของคุณ ยืนยันแล้วจึงเข้าสู่ระบบได้",
                        style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, lineHeight = 16.sp, color = InkSoft),
                        textAlign = TextAlign.Center,
                    )
                }

                Spacer(Modifier.height(16.dp))

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Box(Modifier.weight(1f).height(1.dp).background(Color(0x1F241329)))
                    Text(
                        text = "หรือ",
                        modifier = Modifier.padding(horizontal = 10.dp),
                        style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = InkSoft),
                    )
                    Box(Modifier.weight(1f).height(1.dp).background(Color(0x1F241329)))
                }

                Spacer(Modifier.height(14.dp))

                // google-login-button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(Brush.linearGradient(listOf(Color.White, Color(0xFFF5EEFB))))
                        .border(1.dp, Color.White, RoundedCornerShape(17.dp))
                        .clickable {
                            onDismissError()
                            googleOpened = true
                            val url = "${state.authUrl.trimEnd('/')}/auth/google/start?platform=android"
                            val opened = runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }.isSuccess
                            if (!opened) googleOpened = false
                        }
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GoogleGlyph()
                    Spacer(Modifier.width(13.dp))
                    Text(
                        text = "ดำเนินการต่อด้วย Google",
                        style = TextStyle(fontFamily = Family, fontSize = 17.sp, color = Color(0xFF302439)),
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "→",
                        style = TextStyle(fontFamily = SystemSans, fontSize = 18.sp, color = Color(0xFF756080)),
                    )
                }

                if (googleOpened) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "ทำขั้นตอนในเบราว์เซอร์ให้เสร็จ แล้วกลับมาที่แอปนี้ ระบบจะพากลับเองอัตโนมัติ",
                        style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, lineHeight = 16.sp, color = InkSoft),
                        textAlign = TextAlign.Center,
                    )
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    text = "มีโทเคนอยู่แล้ว? วางโทเคน",
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { tokenDialog = true }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    style = TextStyle(fontFamily = SystemSans, fontSize = 12.sp, color = InkMuted),
                )

                Text(
                    text = if (helpExpanded) "ซ่อนความช่วยเหลือ" else "ความช่วยเหลือในการเข้าสู่ระบบ",
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { helpExpanded = !helpExpanded }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = InkSoft),
                )

                if (helpExpanded) {
                    Spacer(Modifier.height(8.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0x8CFFFFFF))
                            .border(1.dp, Color(0x1F241329), RoundedCornerShape(14.dp))
                            .padding(13.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Text(
                            text = "ถ้า Google ไม่พากลับมาแอปอัตโนมัติ ให้ใช้โทเคนจากเบราว์เซอร์แทน",
                            style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, lineHeight = 16.sp, color = InkSoft),
                        )
                        HelpStep("1", "เปิด vivianlabs.vercel.app/login ในเบราว์เซอร์แล้วเข้าสู่ระบบด้วย Google")
                        HelpStep("2", "เปิด DevTools คอนโซล แล้วพิมพ์ localStorage.getItem(\"vivian_auth_token\")")
                        HelpStep("3", "คัดลอกโทเคนที่ได้ กลับมาแอปนี้ แล้วกด \"วางโทเคน\"")
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "🔒",
                        style = TextStyle(fontSize = 11.sp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "เฉพาะคุณและวิเวียนเท่านั้น",
                        style = TextStyle(fontFamily = SystemSans, fontSize = 12.sp, color = InkSoft),
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Vivian Labs",
                    style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, letterSpacing = 0.4.sp, color = InkSoft),
                )
                Text(
                    text = state.baseUrl.removePrefix("https://"),
                    style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, letterSpacing = 0.4.sp, color = InkSoft),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(6.dp))
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }

    if (tokenDialog) {
        TokenDialog(
            onDismiss = { tokenDialog = false },
            onConfirm = {
                tokenDialog = false
                onUseToken(it)
            },
        )
    }
}

/** Itim for the Itim-only copy, without importing the theme object everywhere. */
private val Family = com.celestiasora.vivian.ui.theme.Itim

@Composable
private fun LoginConstellation() {
    Box(
        modifier = Modifier
            .width(240.dp)
            .height(174.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val c = center
            val tilt = -27f
            // outer orbit
            rotate(tilt, pivot = c) {
                drawOval(
                    color = Color(0x558A6FB5),
                    topLeft = Offset(c.x - 114.dp.toPx(), c.y - 54.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(228.dp.toPx(), 108.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
            rotate(tilt, pivot = c) {
                drawCircle(
                    color = Color(0x2E8A6FB5),
                    radius = 87.5.dp.toPx(),
                    center = c,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
        }

        // login-moon
        Box(
            modifier = Modifier
                .width(108.dp)
                .height(108.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(Color(0xE6FFFFFF), Color(0x66E0D6FF))))
                .border(1.dp, Color(0x668A6FB5), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            CrescentMoon(Modifier.size(64.dp))
        }

        // login-stars
        Text(
            text = "✦",
            modifier = Modifier.align(Alignment.TopStart).padding(start = 18.dp, top = 42.dp),
            style = TextStyle(fontSize = 20.sp, color = Color(0xFF8A6FB5)),
        )
        Text(
            text = "✦",
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 26.dp),
            style = TextStyle(fontSize = 25.sp, color = Color(0xFF8A6FB5)),
        )
        Text(
            text = "✦",
            modifier = Modifier.align(Alignment.TopEnd).padding(end = 64.dp, top = 12.dp),
            style = TextStyle(fontSize = 11.sp, color = Color(0xFFB06A94)),
        )
    }
}

@Composable
private fun ModePill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) Color(0xFFE0D6FF) else Color(0x73FFFFFF))
            .border(
                1.dp,
                if (selected) Color(0x80B98AD6) else Color(0x26241329),
                RoundedCornerShape(999.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = TextStyle(fontFamily = SystemSans, fontSize = 12.sp, color = Ink),
        )
    }
}

@Composable
private fun GoogleGlyph() {
    Canvas(Modifier.size(22.dp)) {
        val sw = size.minDimension * 0.19f
        val d = size.minDimension - sw
        val topLeft = Offset(sw / 2f, sw / 2f)
        val arcSize = androidx.compose.ui.geometry.Size(d, d)
        val style = Stroke(width = sw, cap = androidx.compose.ui.graphics.StrokeCap.Butt)
        drawArc(Color(0xFFEA4335), 180f, 90f, false, topLeft, arcSize, style = style)
        drawArc(Color(0xFFFBBC05), 120f, 60f, false, topLeft, arcSize, style = style)
        drawArc(Color(0xFF34A853), 40f, 80f, false, topLeft, arcSize, style = style)
        drawArc(Color(0xFF4285F4), -45f, 85f, false, topLeft, arcSize, style = style)
        drawRoundRect(
            color = Color(0xFF4285F4),
            topLeft = Offset(size.width * 0.5f, size.height / 2f - sw / 2f),
            size = androidx.compose.ui.geometry.Size(size.width * 0.5f, sw),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(sw * 0.2f),
        )
    }
}

@Composable
private fun HelpStep(number: String, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .background(Color(0x33B98AD6), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = number,
                style = TextStyle(fontFamily = SystemSans, fontSize = 10.sp, color = AccentDeep),
            )
        }
        Spacer(Modifier.width(9.dp))
        Text(
            text = text,
            style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, lineHeight = 16.sp, color = Ink),
        )
    }
}

@Composable
private fun TokenDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var value by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = Color(0xFFF9F7FA),
        title = { Text("วางโทเคนเซสชัน", style = TextStyle(fontFamily = Family, fontSize = 22.sp, color = Ink)) },
        text = {
            Column {
                Text(
                    text = "รองรับทั้งโทเคนล้วน ๆ และข้อความที่มีคำว่า Bearer",
                    style = TextStyle(fontFamily = SystemSans, fontSize = 12.sp, lineHeight = 18.sp, color = InkSoft),
                )
                Spacer(Modifier.height(12.dp))
                WebTextField(
                    value = value,
                    onValueChange = { value = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = "Bearer …",
                    singleLine = false,
                    minHeight = 90.dp,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(value) }, enabled = value.isNotBlank()) {
                Text("เข้าสู่ระบบ", color = AccentDeep)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("ยกเลิก", color = InkSoft)
            }
        },
    )
}

/** Thin wrapper kept for previews. */
@Composable
fun LoginBackgroundAccent(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(2.dp)
            .background(Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFFB98AD6), Color.Transparent)))
    )
}

@Composable
fun AuthBadge(text: String) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color(0x2EB98AD6))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text.uppercase(),
            style = TextStyle(fontFamily = SystemSans, fontSize = 10.sp, letterSpacing = 1.sp, color = InkMuted),
        )
    }
}
