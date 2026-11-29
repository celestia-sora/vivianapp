package com.celestiasora.vivian.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celestiasora.vivian.BuildConfig
import com.celestiasora.vivian.ui.theme.Accent
import com.celestiasora.vivian.ui.theme.BorderInkSoft
import com.celestiasora.vivian.ui.theme.DangerInk
import com.celestiasora.vivian.ui.theme.Ink
import com.celestiasora.vivian.ui.theme.InkMuted
import com.celestiasora.vivian.ui.theme.InkSoft
import com.celestiasora.vivian.ui.theme.SystemSans

@Composable
fun SettingsScreen(
    state: AppState,
    onBack: () -> Unit,
    onClose: () -> Unit,
    onLanguage: (String) -> Unit,
    onMuted: (Boolean) -> Unit,
    onSaveInstructions: (String) -> Unit,
    onSetBaseUrl: (String) -> Unit,
    onCheckUpdates: () -> Unit,
    onReset: () -> Unit,
    onSignOut: () -> Unit,
) {
    var instructions by remember { mutableStateOf(state.customInstructions) }
    var baseUrl by remember { mutableStateOf(state.baseUrl) }
    var confirmReset by remember { mutableStateOf(false) }
    var confirmSignOut by remember { mutableStateOf(false) }

    LaunchedEffect(state.customInstructions) {
        if (!state.savingInstructions && state.customInstructions != instructions) {
            instructions = state.customInstructions
        }
    }
    LaunchedEffect(state.baseUrl) { baseUrl = state.baseUrl }

    Column(Modifier.fillMaxSize()) {
        PanelHeader(
            eyebrow = "Vivian / Settings",
            title = tr("title.settings"),
            onBack = onBack,
            onClose = onClose,
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 17.dp, end = 17.dp, top = 15.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "account") {
                Section(tr("status.account")) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    androidx.compose.ui.graphics.Brush.linearGradient(
                                        listOf(Color(0xFFE0D6FF), Color(0xFFB98AD6))
                                    )
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = state.email.take(1).uppercase().ifBlank { "V" },
                                style = TextStyle(fontFamily = SystemSans, fontSize = 15.sp, color = Ink),
                            )
                        }
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = state.email.ifBlank { tr("status.tokenSession") },
                                style = TextStyle(fontFamily = SystemSans, fontSize = 13.sp, color = Ink),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = tr("set.loggedIn"),
                                style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = Color(0xFF7C9A86)),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0x8CFFFFFF))
                                .border(1.dp, Color(0x26241329), RoundedCornerShape(999.dp))
                                .clickable { confirmSignOut = true }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Logout,
                                    contentDescription = null,
                                    tint = InkSoft,
                                    modifier = Modifier.size(13.dp),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = tr("set.signOut"),
                                    style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = Ink),
                                )
                            }
                        }
                    }
                }
            }

            item(key = "instructions") {
                Section(tr("set.instructions")) {
                    Text(
                        text = tr("set.instructionsHint"),
                        style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, lineHeight = 17.sp, color = InkSoft),
                    )
                    Spacer(Modifier.height(10.dp))
                    WebTextField(
                        value = instructions,
                        onValueChange = { if (it.length <= 2_000) instructions = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = tr("set.instructionsPh"),
                        singleLine = false,
                        minHeight = 96.dp,
                    )
                    Spacer(Modifier.height(7.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${instructions.length} / 2000",
                            style = TextStyle(
                                fontFamily = SystemSans,
                                fontSize = 10.sp,
                                color = if (instructions.length > 1_900) DangerInk else InkSoft,
                            ),
                        )
                        Spacer(Modifier.weight(1f))
                        val canSave = !state.savingInstructions && instructions.trim() != state.customInstructions.trim()
                        Box(
                            modifier = Modifier
                                .heightIn(min = 34.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (canSave) Ink else Color(0x14241329))
                                .clickable(enabled = canSave) { onSaveInstructions(instructions) }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (state.savingInstructions) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = Color(0xFFF2ECF7),
                                )
                            } else {
                                Text(
                                    text = tr("save"),
                                    style = TextStyle(
                                        fontFamily = SystemSans,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp,
                                        color = if (canSave) Color(0xFFF2ECF7) else InkSoft,
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            item(key = "server") {
                Section(tr("set.server")) {
                    WebTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = "https://vivianlabs.vercel.app",
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = tr("set.serverDefault"),
                            style = TextStyle(fontFamily = SystemSans, fontSize = 10.sp, color = InkSoft),
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .heightIn(min = 32.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0x14241329))
                                .clickable(enabled = baseUrl.trim() != state.baseUrl && baseUrl.isNotBlank()) {
                                    onSetBaseUrl(baseUrl)
                                }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = tr("set.useAddress"),
                                style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = Ink),
                            )
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = tr("set.serverHttpNote"),
                        style = TextStyle(fontFamily = SystemSans, fontSize = 10.sp, color = InkSoft.copy(alpha = 0.8f)),
                    )
                }
            }

            item(key = "updates") {
                Section(tr("set.updates")) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = trFormat("set.versionLabel", BuildConfig.VERSION_NAME),
                            style = TextStyle(fontFamily = SystemSans, fontSize = 12.sp, color = InkSoft),
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .heightIn(min = 34.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0x14241329))
                                .clickable(enabled = !state.checkingUpdates) { onCheckUpdates() }
                                .padding(horizontal = 13.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (state.checkingUpdates) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = Ink,
                                )
                            } else {
                                Text(
                                    text = tr("set.checkUpdates"),
                                    style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = Ink),
                                )
                            }
                        }
                    }
                }
            }

            item(key = "danger") {
                Section(tr("set.resetSection")) {
                    Text(
                        text = tr("set.resetDesc"),
                        style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, lineHeight = 17.sp, color = InkSoft),
                    )
                    Spacer(Modifier.height(11.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .border(1.dp, DangerInk.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                            .clickable(enabled = !state.resetting) { confirmReset = true }
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (state.resetting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = DangerInk,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = DangerInk,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = tr("set.resetBtn"),
                                style = TextStyle(
                                    fontFamily = SystemSans,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    color = DangerInk,
                                ),
                            )
                        }
                    }
                }
            }

            item(key = "footer") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Vivian for Android · ${BuildConfig.VERSION_NAME}",
                        style = TextStyle(fontFamily = SystemSans, fontSize = 10.sp, color = InkSoft.copy(alpha = 0.7f)),
                    )
                    Text(
                        text = tr("set.footer"),
                        style = TextStyle(
                            fontFamily = SystemSans,
                            fontSize = 10.sp,
                            color = InkSoft.copy(alpha = 0.7f),
                        ),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }

    if (confirmReset) {
        ConfirmDialog(
            title = tr("set.resetTitle"),
            body = tr("set.resetBody"),
            confirm = tr("set.resetConfirm"),
            onConfirm = {
                confirmReset = false
                onReset()
            },
            onDismiss = { confirmReset = false },
        )
    }

    if (confirmSignOut) {
        ConfirmDialog(
            title = tr("set.signOutTitle"),
            body = tr("set.signOutBody"),
            confirm = tr("set.signOutConfirm"),
            onConfirm = {
                confirmSignOut = false
                onSignOut()
            },
            onDismiss = { confirmSignOut = false },
        )
    }
}

@Composable
internal fun Section(title: String, content: @Composable () -> Unit) {
    Column {
        SectionLabel(title)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0x80FFFFFF))
                .border(1.dp, BorderInkSoft, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 13.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    body: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = Color(0xFFF9F7FA),
        title = {
            Text(
                text = title,
                style = TextStyle(
                    fontFamily = SystemSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = Ink,
                ),
            )
        },
        text = {
            Text(
                text = body,
                style = TextStyle(fontFamily = SystemSans, fontSize = 13.sp, lineHeight = 20.sp, color = InkSoft),
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirm, color = DangerInk)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("cancel"), color = InkSoft)
            }
        },
    )
}
