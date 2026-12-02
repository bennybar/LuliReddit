package com.bennybar.luli_for_reddit.feature.auth

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.bennybar.luli_for_reddit.feature.compose.rememberMirroredState

/**
 * The Bloom input: filled (surfaceContainerHighest), radius 18, no border
 * until focused (2dp primary) — the Flutter theme's InputDecoration.
 */
@Composable
internal fun BloomTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    supportingText: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    prefix: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    plain: Boolean = false, // no autocorrect / suggestions (ids, usernames)
    enabled: Boolean = true,
    /** From keyboardMediaReceiver: also take GIFs / stickers from the keyboard. */
    mediaReceiver: Modifier? = null,
    shape: Shape = RoundedCornerShape(18.dp),
) {
    val cs = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val fieldModifier = modifier.fillMaxWidth().then(if (focused) Modifier.border(2.dp, cs.primary, shape) else Modifier)
    val keyboardOptions = if (plain) {
        KeyboardOptions(autoCorrectEnabled = false, capitalization = KeyboardCapitalization.None)
    } else {
        KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
    }
    val colors = TextFieldDefaults.colors(
        focusedContainerColor = cs.surfaceContainerHighest,
        unfocusedContainerColor = cs.surfaceContainerHighest,
        disabledContainerColor = cs.surfaceContainerHighest,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent,
    )
    if (mediaReceiver != null) {
        // Keyboard media needs the state-based field.
        TextField(
            state = rememberMirroredState(value, onValueChange),
            modifier = fieldModifier.then(mediaReceiver),
            interactionSource = interaction,
            enabled = enabled,
            label = label?.let { { Text(it) } },
            placeholder = placeholder?.let { { Text(it) } },
            supportingText = supportingText?.let { { Text(it, maxLines = 2) } },
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            prefix = prefix?.let { { Text(it) } },
            lineLimits = if (singleLine) TextFieldLineLimits.SingleLine else TextFieldLineLimits.MultiLine(minLines, maxLines),
            shape = shape,
            keyboardOptions = keyboardOptions,
            colors = colors,
        )
        return
    }
    // A filled field with the label inside: an outlined field's floating label
    // cuts a notch that shows as a box over the filled background.
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = fieldModifier,
        interactionSource = interaction,
        enabled = enabled,
        label = label?.let { { Text(it) } },
        placeholder = placeholder?.let { { Text(it) } },
        supportingText = supportingText?.let { { Text(it, maxLines = 2) } },
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        prefix = prefix?.let { { Text(it) } },
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        shape = shape,
        keyboardOptions = keyboardOptions,
        colors = colors,
    )
}

/** Bloom card: surfaceContainerLow, radius 28, flat. */
@Composable
internal fun BloomCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    content: @Composable () -> Unit,
) {
    val colors = CardDefaults.cardColors(containerColor = color)
    val shape = RoundedCornerShape(28.dp)
    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier, shape = shape, colors = colors) { content() }
    } else {
        Card(modifier = modifier, shape = shape, colors = colors) { content() }
    }
}
