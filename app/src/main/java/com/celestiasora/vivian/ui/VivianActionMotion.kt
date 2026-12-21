package com.celestiasora.vivian.ui

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.semantics.Role

/**
 * One gesture owner: the same InteractionSource drives both the native action and the spring.
 * Keyboard/accessibility activations kick the same release impulse. bounce() is deliberately
 * silent: callbacks keep their existing haptics. Cancellation/disabled controls never activate.
 */
internal fun Modifier.springClick(
    enabled: Boolean = true, role: Role? = null, onClick: () -> Unit,
): Modifier = composed {
    val press = rememberVivianControlPress(enabled)
    Modifier.clickable(press.interactions, LocalIndication.current, enabled = enabled, role = role) {
        press.bounce(); onClick()
    }.then(press.visual)
}

internal fun Modifier.springSelect(
    selected: Boolean, role: Role, onClick: () -> Unit,
): Modifier = composed {
    val press = rememberVivianControlPress()
    Modifier.selectable(selected, press.interactions, LocalIndication.current, role = role) {
        press.bounce(); onClick()
    }.then(press.visual)
}

internal fun Modifier.springToggle(
    value: Boolean, role: Role, onValueChange: (Boolean) -> Unit,
): Modifier = composed {
    val press = rememberVivianControlPress()
    Modifier.toggleable(value, press.interactions, LocalIndication.current, role = role) {
        press.bounce(); onValueChange(it)
    }.then(press.visual)
}

@Composable
internal fun SpringIconButton(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable () -> Unit,
) {
    val press = rememberVivianControlPress(enabled)
    IconButton(onClick = { press.bounce(); onClick() }, modifier = press.visual.then(modifier),
        enabled = enabled, interactionSource = press.interactions, content = content)
}

@Composable
internal fun SpringTextButton(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val press = rememberVivianControlPress(enabled)
    TextButton(onClick = { press.bounce(); onClick() }, modifier = modifier.then(press.visual),
        enabled = enabled, interactionSource = press.interactions, content = content)
}

@Composable
internal fun SpringMenuItem(
    text: @Composable () -> Unit, onClick: () -> Unit, trailingIcon: (@Composable () -> Unit)? = null,
) {
    val press = rememberVivianControlPress()
    DropdownMenuItem(text = text, onClick = { press.bounce(); onClick() }, modifier = press.visual,
        trailingIcon = trailingIcon, interactionSource = press.interactions)
}
