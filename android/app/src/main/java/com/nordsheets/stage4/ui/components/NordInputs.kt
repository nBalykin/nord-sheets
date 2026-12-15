package com.nordsheets.stage4.ui.components

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nordsheets.stage4.ui.theme.NordColors

/**
 * Shared snappy animation transitions for stage UI panels.
 */
object NordAnimSpecs {
    val PanelEnter: EnterTransition =
        fadeIn(tween(durationMillis = 150, easing = FastOutSlowInEasing)) +
            expandVertically(tween(durationMillis = 180, easing = FastOutSlowInEasing))

    val PanelExit: ExitTransition =
        fadeOut(tween(durationMillis = 120, easing = FastOutSlowInEasing)) +
            shrinkVertically(tween(durationMillis = 150, easing = FastOutSlowInEasing))
}

private val NordInputShape = RoundedCornerShape(12.dp)
private val SegmentedActiveBg = Color(0xFF2F333C)

/**
 * Unified dark Material 3 input field with animated floating label and soft rounded container.
 */
@Composable
fun NordTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    textStyle: TextStyle = LocalTextStyle.current
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        placeholder = placeholder?.let {
            {
                Text(
                    text = it,
                    color = NordColors.TextDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        keyboardOptions = keyboardOptions,
        textStyle = textStyle,
        shape = NordInputShape,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = NordColors.InputBg,
            focusedContainerColor = NordColors.InputBgFocused,
            unfocusedBorderColor = NordColors.InputBorder,
            focusedBorderColor = NordColors.NordRedBright,
            unfocusedLabelColor = NordColors.TextMuted,
            focusedLabelColor = NordColors.NordRedOnTonal,
            unfocusedPlaceholderColor = NordColors.TextDim,
            focusedPlaceholderColor = NordColors.TextDim,
            unfocusedTextColor = NordColors.TextPrimary,
            focusedTextColor = NordColors.TextPrimary,
            cursorColor = NordColors.NordRedBright
        ),
        modifier = modifier
    )
}

/**
 * Full-width OLED pill segmented selector matching the Nord Stage 4 hardware aesthetic.
 */
@Composable
fun NordSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = NordColors.Oled,
        shape = CircleShape,
        border = BorderStroke(1.dp, NordColors.Border),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { index, title ->
                val selected = index == selectedIndex
                val interactionSource = remember(index) { MutableInteractionSource() }
                Surface(
                    color = if (selected) SegmentedActiveBg else Color.Transparent,
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) { onSelect(index) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = title,
                            color = if (selected) NordColors.TextPrimary else NordColors.TextMuted,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
