package com.celestiasora.vivian.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celestiasora.vivian.ui.theme.Lavender
import com.celestiasora.vivian.ui.theme.LavenderSoft
import com.celestiasora.vivian.ui.theme.Orchid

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

    // The sign-up confirmation arrives as a toast while this screen is shown.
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
        StageBackground(scene = null)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 26.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(28.dp))
            VivianOrb(128.dp)
            Spacer(Modifier.height(20.dp))
            Text(
                text = "Vivian",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "เพื่อนคู่ใจที่จำทุกเรื่องราวของคุณ",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp),
            )
            Spacer(Modifier.height(26.dp))

            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(14.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        AuthTab("เข้าสู่ระบบ", mode == AuthMode.SIGN_IN, Modifier.weight(1f)) {
                            mode = AuthMode.SIGN_IN
                            onDismissError()
                        }
                        AuthTab("สมัครสมาชิก", mode == AuthMode.SIGN_UP, Modifier.weight(1f)) {
                            mode = AuthMode.SIGN_UP
                            onDismissError()
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("อีเมล") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("รหัสผ่าน") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(onDone = { submit() }),
                        trailingIcon = {
                            IconButton(onClick = { visible = !visible }) {
                                Icon(
                                    imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (state.authError != null) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = state.authError,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = submit,
                        enabled = !state.signingIn,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Lavender,
                            contentColor = Color(0xFF241329),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    ) {
                        if (state.signingIn) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF241329),
                            )
                        } else {
                            Text(
                                text = if (mode == AuthMode.SIGN_IN) "เข้าสู่ระบบ" else "สร้างบัญชี",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                    if (mode == AuthMode.SIGN_UP) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "เราจะส่งลิงก์ยืนยันไปที่อีเมลของคุณ ยืนยันแล้วจึงเข้าสู่ระบบได้",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(glassBorder())
                )
                Text(
                    text = "หรือ",
                    modifier = Modifier.padding(horizontal = 12.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Box(
                    Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(glassBorder())
                )
            }
            Spacer(Modifier.height(14.dp))
            OutlinedButton(
                onClick = {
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
                },
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, glassBorder()),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                GoogleGlyph()
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "ดำเนินการต่อด้วย Google",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            if (googleOpened) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "ทำขั้นตอนในเบราว์เซอร์ให้เสร็จ แล้วกลับมาที่แอปนี้ ระบบจะพากลับเองอัตโนมัติ",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(14.dp))
            TextButton(onClick = { tokenDialog = true }) {
                Text(
                    text = "มีโทเคนอยู่แล้ว? วางโทเคน",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(Modifier.height(4.dp))
            TextButton(onClick = { helpExpanded = !helpExpanded }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "ความช่วยเหลือในการเข้าสู่ระบบ",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (helpExpanded) {
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "ถ้า Google ไม่พากลับมาแอปอัตโนมัติ ให้ใช้โทเคนจากเบราว์เซอร์แทน",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        HelpStep("1", "เปิด vivianlabs.vercel.app/login ในเบราว์เซอร์แล้วเข้าสู่ระบบด้วย Google")
                        HelpStep("2", "เปิด DevTools คอนโซล แล้วพิมพ์ localStorage.getItem(\"vivian_auth_token\")")
                        HelpStep("3", "คัดลอกโทเคนที่ได้ กลับมาแอปนี้ แล้วกด \"วางโทเคน\"")
                        Text(
                            text = "อีเมล + รหัสผ่านไม่ต้องใช้วิธีนี้",
                            style = MaterialTheme.typography.labelMedium,
                            color = readableAccent(Orchid),
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = "Vivian Labs · เซิร์ฟเวอร์ ${state.baseUrl.removePrefix("https://")}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                textAlign = TextAlign.Center,
            )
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

@Composable
private fun AuthTab(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) Lavender.copy(alpha = 0.92f) else Color.Transparent,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) Color(0xFF241329) else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GoogleGlyph() {
    Box(
        modifier = Modifier
            .size(20.dp)
            .background(Color.White, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "G",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF4285F4),
        )
    }
}

@Composable
private fun HelpStep(number: String, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .background(Lavender.copy(alpha = 0.18f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun TokenDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var value by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text("วางโทเคนเซสชัน") },
        text = {
            Column {
                Text(
                    text = "รองรับทั้งโทเคนล้วน ๆ และข้อความที่มีคำว่า Bearer",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(value) }, enabled = value.isNotBlank()) {
                Text("เข้าสู่ระบบ", color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("ยกเลิก", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
    )
}

/** Thin wrapper so the login screen can be previewed without any state. */
@Composable
fun LoginBackgroundAccent(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(2.dp)
            .background(Brush.horizontalGradient(listOf(Color.Transparent, Lavender, Color.Transparent)))
    )
}

@Composable
fun AuthBadge(text: String) {
    Surface(
        shape = CircleShape,
        color = Orchid.copy(alpha = 0.16f),
    ) {
        Text(
            text = text.uppercase(),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = LavenderSoft,
            letterSpacing = 1.sp,
        )
    }
}
