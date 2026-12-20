package com.celestiasora.vivian.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The field and its decoration are ordinary Compose layout, without a Material measure-slot contract. */
@Composable
internal fun VivianSafeInput(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    ink: Color,
    muted: Color,
    line: Color,
    accent: Color,
    surface: Color = Color.Transparent,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    minLines: Int = 1,
    style: TextStyle = TextStyle(fontSize = 16.sp),
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    Column(modifier) {
        Text(label, Modifier.padding(start = 12.dp, bottom = 5.dp), color = if (focused) accent else muted, fontSize = 13.sp)
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .background(surface, shape).border(1.dp, if (focused) accent else line, shape)
                .padding(start = 13.dp, end = if (trailing == null) 13.dp else 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f).padding(vertical = 11.dp)) {
                BasicTextField(
                    value = value,
                    onValueChange = onChange,
                    modifier = Modifier.fillMaxWidth().then(fieldModifier).onFocusChanged { focused = it.isFocused }
                        .semantics { contentDescription = label },
                    enabled = enabled,
                    singleLine = singleLine,
                    minLines = minLines,
                    maxLines = if (singleLine) 1 else Int.MAX_VALUE,
                    textStyle = style.copy(color = ink),
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    visualTransformation = visualTransformation,
                    cursorBrush = SolidColor(accent),
                )
            }
            trailing?.invoke()
        }
    }
}
