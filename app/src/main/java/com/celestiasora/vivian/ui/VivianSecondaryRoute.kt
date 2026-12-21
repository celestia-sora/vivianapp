package com.celestiasora.vivian.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

internal val secondaryCardShape = RoundedCornerShape(22.dp)

@Composable
internal fun VivianSecondaryRoute(
    title: String,
    palette: WebMobilePalette,
    onBack: () -> Unit,
    onClose: () -> Unit,
    content: LazyListScope.() -> Unit,
) {
    Column(
        Modifier.fillMaxSize().background(palette.bg).statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            Modifier.widthIn(max = 800.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SecondaryRoundAction(tr("back"), palette, onBack) { WebIcon(WebGlyph.Back, palette.fg) }
            Text(title, Modifier.weight(1f).padding(horizontal = 7.dp),
                style = webType(22, palette.fg, FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            SecondaryRoundAction(tr("close"), palette, onClose) { WebIcon(WebGlyph.Close, palette.fg) }
        }
        LazyColumn(
            Modifier.widthIn(max = 800.dp).fillMaxWidth().weight(1f).navigationBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
internal fun SecondaryCard(
    palette: WebMobilePalette,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().background(palette.surface, secondaryCardShape)
            .border(1.dp, palette.border, secondaryCardShape).padding(horizontal = 14.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
internal fun SecondaryRoundAction(label: String, palette: WebMobilePalette, action: () -> Unit,
                                  enabled: Boolean = true, glyph: @Composable () -> Unit) {
    VivianGrowthButton(action, Modifier.semantics { contentDescription = label }, enabled = enabled) {
        Box(
            Modifier.fillMaxSize().background(palette.surface, CircleShape).border(1.dp, palette.border, CircleShape),
            contentAlignment = Alignment.Center,
        ) { glyph() }
    }
}

@Composable
internal fun SecondaryRoundIcon(label: String, icon: ImageVector, palette: WebMobilePalette, action: () -> Unit,
                                tint: Color = palette.fg) {
    SecondaryRoundAction(label, palette, action) { Icon(icon, null, Modifier.size(20.dp), tint = tint) }
}

@Composable
internal fun SecondaryDialogAction(label: String, color: Color, enabled: Boolean = true, action: () -> Unit) {
    val feedback = LocalHapticFeedback.current
    TextButton(enabled = enabled, onClick = {
        feedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        action()
    }) {
        Text(label, style = webType(14, if (enabled) color else color.copy(alpha = .42f), FontWeight.SemiBold))
    }
}
