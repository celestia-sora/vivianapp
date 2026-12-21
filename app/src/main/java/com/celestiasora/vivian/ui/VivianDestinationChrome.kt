package com.celestiasora.vivian.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Menu destinations use the same fixed tap target and local press layer as More and Companion. */
@Composable
internal fun VivianDestinationAction(
    palette: WebMobilePalette,
    action: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean? = null,
    role: Role = Role.Button,
    background: Color = palette.surface,
    border: Color = palette.border,
    padding: PaddingValues = PaddingValues(horizontal = 13.dp, vertical = 8.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val press = rememberVivianControlPress(enabled = enabled, scaleUp = 1.025f)
    val activate = { press.activate(); action() }
    val input = if (selected == null) Modifier.clickable(
        interactionSource = press.interactions, indication = null, enabled = enabled, role = role,
        onClick = activate,
    ) else Modifier.selectable(
        selected = selected, interactionSource = press.interactions, indication = null,
        enabled = enabled, role = role, onClick = activate,
    )
    Box(modifier.heightIn(min = 48.dp).then(input), propagateMinConstraints = true) {
        val shape = RoundedCornerShape(19.dp)
        Row(
            press.visual.clip(shape).background(background, shape).border(1.dp, border, shape).padding(padding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            content = content,
        )
    }
}

@Composable
internal fun VivianDestinationRound(
    glyph: WebGlyph,
    label: String,
    palette: WebMobilePalette,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    VivianGrowthButton(
        action = onClick, enabled = enabled, modifier = Modifier.semantics { contentDescription = label },
    ) {
        Box(
            Modifier.fillMaxSize().clip(CircleShape).background(palette.surface)
                .border(1.dp, palette.border, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            WebIcon(glyph, if (enabled) palette.fg else palette.muted)
        }
    }
}
