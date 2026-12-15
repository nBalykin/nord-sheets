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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.Dp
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
    textStyle: TextStyle = LocalTextStyle.current,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null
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
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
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
            unfocusedLeadingIconColor = NordColors.TextMuted,
            focusedLeadingIconColor = NordColors.TextPrimary,
            unfocusedTrailingIconColor = NordColors.TextMuted,
            focusedTrailingIconColor = NordColors.TextPrimary,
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
    modifier: Modifier = Modifier,
    disabledIndices: Set<Int> = emptySet(),
    lockedIndices: Set<Int> = emptySet()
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
                val enabled = index !in disabledIndices
                val locked = index in lockedIndices
                val interactionSource = remember(index) { MutableInteractionSource() }
                Surface(
                    color = if (selected) SegmentedActiveBg else Color.Transparent,
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(CircleShape)
                        .clickable(
                            enabled = enabled,
                            interactionSource = interactionSource,
                            indication = null
                        ) { onSelect(index) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (locked) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = if (enabled) NordColors.Amber else NordColors.TextDim,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = title,
                            color = when {
                                !enabled -> NordColors.TextDim
                                selected -> NordColors.TextPrimary
                                else -> NordColors.TextMuted
                            },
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

/**
 * Shared island section container with header title and optional trailing badge or action.
 */
@Composable
fun NordSectionCard(
    title: String,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 14.dp,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        color = NordColors.Card,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, NordColors.Border),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = horizontalPadding, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    color = NordColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                trailing?.invoke()
            }
            content()
        }
    }
}

/**
 * Unified dark dropdown trigger matching NordTextField geometry and contrast.
 */
@Composable
fun NordDropdownField(
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    locked: Boolean = false,
    trailingText: String? = null,
    expanded: Boolean = false
) {
    Surface(
        onClick = onClick,
        color = if (expanded) NordColors.InputBgFocused else NordColors.InputBg,
        shape = NordInputShape,
        border = BorderStroke(1.dp, if (expanded) NordColors.NordRedBright else NordColors.InputBorder),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (locked) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Защищён",
                    tint = NordColors.Amber,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = value,
                color = NordColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (trailingText != null) {
                Text(
                    text = trailingText,
                    color = NordColors.TextMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = NordColors.TextMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Subtle pill count badge for section card headers.
 */
@Composable
fun NordCountBadge(
    text: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false
) {
    Surface(
        color = if (accent) NordColors.NordRedTonal else NordColors.SurfaceHighest,
        shape = CircleShape,
        modifier = modifier
    ) {
        Text(
            text = text,
            color = if (accent) NordColors.NordRedOnTonal else NordColors.TextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}
