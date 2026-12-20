package com.celestiasora.vivian.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celestiasora.vivian.BuildConfig
import com.celestiasora.vivian.data.UpdateErrorKind
import com.celestiasora.vivian.ui.theme.AccentDeep
import com.celestiasora.vivian.ui.theme.BorderInkSoft
import com.celestiasora.vivian.ui.theme.DangerInk
import com.celestiasora.vivian.ui.theme.Ink
import com.celestiasora.vivian.ui.theme.InkMuted
import com.celestiasora.vivian.ui.theme.InkSoft
import com.celestiasora.vivian.ui.theme.PanelPaper
import com.celestiasora.vivian.ui.theme.SystemSans
import java.util.Locale

@Composable
fun UpdateDialog(
    state: UpdateUiState,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit,
    onInstall: () -> Unit,
) {
    when (state) {
        UpdateUiState.Idle -> Unit

        is UpdateUiState.Available -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                shape = RoundedCornerShape(24.dp),
                containerColor = PanelPaper,
                title = { DialogTitle(tr("update.title")) },
                text = {
                    Column {
                        Row(Modifier.fillMaxWidth()) {
                            Text(
                                text = trFormat("update.versionArrow", BuildConfig.VERSION_NAME, state.release.versionName),
                                style = TextStyle(
                                    fontFamily = SystemSans,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = InkMuted,
                                ),
                                modifier = Modifier.weight(1f),
                            )
                            if (state.release.sizeBytes > 0L) {
                                Text(
                                    text = formatMegabytes(state.release.sizeBytes),
                                    style = TextStyle(fontFamily = SystemSans, fontSize = 12.sp, color = InkSoft),
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        val notes = state.release.notes.ifBlank { tr("update.notesEmpty") }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 200.dp)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            Text(
                                text = notes,
                                style = TextStyle(
                                    fontFamily = SystemSans,
                                    fontSize = 13.sp,
                                    lineHeight = 20.sp,
                                    color = InkSoft,
                                ),
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = onDownload) {
                        Text(tr("update.downloadBtn"), color = AccentDeep, fontWeight = FontWeight.SemiBold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text(tr("update.laterBtn"), color = InkSoft)
                    }
                },
            )
        }

        is UpdateUiState.Downloading -> {
            AlertDialog(
                onDismissRequest = {},
                shape = RoundedCornerShape(24.dp),
                containerColor = PanelPaper,
                title = { DialogTitle(tr("update.downloadingTitle")) },
                text = {
                    Column(Modifier.fillMaxWidth()) {
                        Text(
                            text = "v${state.release.versionName}",
                            style = TextStyle(
                                fontFamily = SystemSans,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = InkMuted,
                            ),
                        )
                        Spacer(Modifier.height(12.dp))
                        if (state.progress in 0..100) {
                            LinearProgressIndicator(
                                progress = { state.progress / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = AccentDeep,
                                trackColor = BorderInkSoft,
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = AccentDeep,
                                trackColor = BorderInkSoft,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        val statusText = when {
                            state.totalBytes > 0L && state.progress >= 0 ->
                                "${state.progress}% · ${formatMegabytes(state.downloadedBytes)} / ${formatMegabytes(state.totalBytes)}"
                            state.downloadedBytes > 0L ->
                                formatMegabytes(state.downloadedBytes)
                            else -> tr("update.preparingDownload")
                        }
                        Text(
                            text = statusText,
                            style = TextStyle(fontFamily = SystemSans, fontSize = 12.sp, color = InkSoft),
                        )
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = onCancelDownload) {
                        Text(tr("update.cancelBtn"), color = DangerInk)
                    }
                },
            )
        }

        is UpdateUiState.PermissionRequired -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                shape = RoundedCornerShape(24.dp),
                containerColor = PanelPaper,
                title = { DialogTitle(tr("update.permissionTitle")) },
                text = {
                    Column {
                        Text(
                            text = tr("update.permissionBody"),
                            style = TextStyle(fontFamily = SystemSans, fontSize = 13.sp, lineHeight = 20.sp, color = InkSoft),
                        )
                        if (state.deniedAfterReturn) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = tr("update.permissionDenied"),
                                style = TextStyle(
                                    fontFamily = SystemSans,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    color = DangerInk,
                                ),
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = onOpenSettings) {
                        Text(tr("update.openSettingsBtn"), color = AccentDeep, fontWeight = FontWeight.SemiBold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text(tr("update.laterBtn"), color = InkSoft)
                    }
                },
            )
        }

        is UpdateUiState.ReadyToInstall -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                shape = RoundedCornerShape(24.dp),
                containerColor = PanelPaper,
                title = { DialogTitle(tr("update.readyTitle")) },
                text = {
                    Text(
                        text = trFormat("update.readyBody", state.release.versionName),
                        style = TextStyle(fontFamily = SystemSans, fontSize = 13.sp, lineHeight = 20.sp, color = InkSoft),
                    )
                },
                confirmButton = {
                    TextButton(onClick = onInstall) {
                        Text(tr("update.installBtn"), color = AccentDeep, fontWeight = FontWeight.SemiBold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text(tr("update.laterBtn"), color = InkSoft)
                    }
                },
            )
        }

        is UpdateUiState.Error -> {
            val message = when (state.kind) {
                UpdateErrorKind.OFFLINE -> tr("update.errOffline")
                UpdateErrorKind.CHANNEL_UNAVAILABLE -> tr("update.errChannelUnavailable")
                UpdateErrorKind.PREVIEW_BUILD -> tr("update.errPreviewBuild")
                UpdateErrorKind.SIGN_IN_REQUIRED -> tr("update.errSignIn")
                UpdateErrorKind.RATE_LIMITED -> tr("update.errRateLimit")
                UpdateErrorKind.NO_APK_ASSET -> tr("update.errNoAsset")
                UpdateErrorKind.INCOMPLETE -> tr("update.errIncomplete")
                UpdateErrorKind.CHECKSUM_MISMATCH -> tr("update.errChecksum")
                UpdateErrorKind.DOWNLOAD_FAILED, UpdateErrorKind.HTTP ->
                    listOfNotNull(tr("update.errDownload"), state.detail?.takeIf { it.isNotBlank() }).joinToString("\n")
            }
            AlertDialog(
                onDismissRequest = onDismiss,
                shape = RoundedCornerShape(24.dp),
                containerColor = PanelPaper,
                title = { DialogTitle(tr("update.errorTitle")) },
                text = {
                    Text(
                        text = message,
                        style = TextStyle(fontFamily = SystemSans, fontSize = 13.sp, lineHeight = 20.sp, color = InkSoft),
                    )
                },
                confirmButton = {
                    if (state.release != null) {
                        TextButton(onClick = onDownload) {
                            Text(tr("update.retryBtn"), color = AccentDeep, fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        TextButton(onClick = onDismiss) {
                            Text(tr("close"), color = Ink)
                        }
                    }
                },
                dismissButton = {
                    if (state.release != null) {
                        TextButton(onClick = onDismiss) {
                            Text(tr("close"), color = InkSoft)
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun DialogTitle(text: String) {
    Text(
        text = text,
        style = TextStyle(
            fontFamily = SystemSans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            color = Ink,
        ),
    )
}

private fun formatMegabytes(bytes: Long): String =
    String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
