/*
 * Copyright (C) 2022 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.settingslib.spa.widget.ui

import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.border
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.material3.SwitchColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import com.android.settingslib.spa.framework.compose.contentDescription
import com.android.settingslib.spa.framework.util.wrapOnSwitchWithLog

@Composable
internal fun SettingsSwitch(
    checked: Boolean?,
    changeable: () -> Boolean,
    contentDescription: String? = null,
    onCheckedChange: ((newChecked: Boolean) -> Unit)? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    if (checked != null) {
        ESwitch(
            checked = checked,
            onCheckedChange = wrapOnSwitchWithLog(onCheckedChange),
            modifier = Modifier.contentDescription(contentDescription),
            enabled = changeable(),
            interactionSource = interactionSource,
        )
    } else {
        ESwitch(
            checked = false,
            onCheckedChange = null,
            enabled = false,
            interactionSource = interactionSource,
        )
    }
}

private val ThumbSize = 24.dp
private val PressedThumbSize = 28.dp
private val DisabledUncheckedThumbSize = 16.dp
private val ThumbSlot = 32.dp
private val StateLayerSize = 40.dp
private val TrackWidth = 52.dp
private val TrackHeight = 32.dp
private val TrackShape = RoundedCornerShape(16.dp)
private val BorderWidth = 2.dp
private const val DISABLED_CONTAINER_ALPHA = 0.10f
private const val DISABLED_CONTENT_ALPHA = 0.38f

@Composable
public fun ESwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    thumbContent: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    colors: SwitchColors = ESwitchDefaults.colors(),
    interactionSource: MutableInteractionSource? = null
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsFocusedAsState()
    val focusRingColor = MaterialTheme.colorScheme.secondary
    val toggleableModifier =
        if (onCheckedChange != null) {
            Modifier.minimumInteractiveComponentSize()
                .toggleable(
                    value = checked,
                    onValueChange = onCheckedChange,
                    enabled = enabled,
                    role = Role.Switch,
                    interactionSource = source,
                    indication = null
                )
        } else {
            Modifier
        }

    val transition = updateTransition(targetState = checked, label = "switch")
    val thumbOffsetX by
        transition.animateDp(
            transitionSpec = {
                spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            },
            label = "Thumb offset"
        ) { state ->
            if (state) TrackWidth - ThumbSlot else 0.dp
        }

    Box(
        modifier =
            modifier
                .then(toggleableModifier)
                .wrapContentSize(Alignment.Center)
                .requiredSize(TrackWidth, TrackHeight)
                .focusRing(focused, focusRingColor, TrackShape)
                .background(color = colors.trackColor(enabled, checked), shape = TrackShape)
                .border(BorderWidth, colors.borderColor(enabled, checked), TrackShape)
    ) {
        SwitchThumb(
            modifier = Modifier.offset { IntOffset(thumbOffsetX.roundToPx(), 0) },
            interactionSource = source,
            size = thumbSize(enabled, checked, pressed),
            color = colors.thumbColor(enabled, checked),
            iconColor = colors.iconColor(enabled, checked),
            content = thumbContent
        )
    }
}

private fun thumbSize(enabled: Boolean, checked: Boolean, pressed: Boolean): Dp = when {
    enabled && pressed -> PressedThumbSize
    !enabled && !checked -> DisabledUncheckedThumbSize
    else -> ThumbSize
}

@Composable
private fun SwitchThumb(
    size: Dp,
    color: Color,
    iconColor: Color,
    content: (@Composable () -> Unit)?,
    interactionSource: MutableInteractionSource,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(ThumbSlot)
            .indication(
                interactionSource,
                ripple(bounded = false, radius = StateLayerSize / 2, color = MaterialTheme.colorScheme.onSurface)
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.size(size).clip(CircleShape).background(color = color),
            contentAlignment = Alignment.Center
        ) {
            if (content != null) {
                CompositionLocalProvider(LocalContentColor provides iconColor, content = content)
            }
        }
    }
}

private class ESwitchPalette(
    val switchHandle: Color,
    val switchTrackOff: Color,
    val switchTrackOn: Color,
) {
    companion object {
        val Light = ESwitchPalette(
            switchHandle = Color(0xFFFFFFFF),
            switchTrackOff = Color(0xFFC8CDD0),
            switchTrackOn = Color(0xFF2CC766),
        )
        val Dark = ESwitchPalette(
            switchHandle = Color(0xFFFFFFFF),
            switchTrackOff = Color(0xFF5F5F5F),
            switchTrackOn = Color(0xFF2CC766),
        )

        val current: ESwitchPalette
            @Composable get() = if (isSystemInDarkTheme()) Dark else Light
    }
}

public object ESwitchDefaults {
    @Composable
    public fun colors(
        checkedThumbColor: Color = ESwitchPalette.current.switchHandle,
        checkedTrackColor: Color = ESwitchPalette.current.switchTrackOn,
        checkedBorderColor: Color = Color.Transparent,
        checkedIconColor: Color = ESwitchPalette.current.switchTrackOn,
        uncheckedThumbColor: Color = ESwitchPalette.current.switchHandle,
        uncheckedTrackColor: Color = ESwitchPalette.current.switchTrackOff,
        uncheckedBorderColor: Color = Color.Transparent,
        uncheckedIconColor: Color = ESwitchPalette.current.switchTrackOff,
        disabledCheckedThumbColor: Color = MaterialTheme.colorScheme.surface,
        disabledCheckedTrackColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_CONTAINER_ALPHA),
        disabledCheckedBorderColor: Color = Color.Transparent,
        disabledCheckedIconColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_CONTENT_ALPHA),
        disabledUncheckedThumbColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_CONTENT_ALPHA),
        disabledUncheckedTrackColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_CONTAINER_ALPHA),
        disabledUncheckedBorderColor: Color = MaterialTheme.colorScheme.onSurface.copy(
            alpha = DISABLED_CONTAINER_ALPHA
        ),
        disabledUncheckedIconColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_CONTENT_ALPHA)
    ): SwitchColors = SwitchColors(
        checkedThumbColor = checkedThumbColor,
        checkedTrackColor = checkedTrackColor,
        checkedBorderColor = checkedBorderColor,
        checkedIconColor = checkedIconColor,
        uncheckedThumbColor = uncheckedThumbColor,
        uncheckedTrackColor = uncheckedTrackColor,
        uncheckedBorderColor = uncheckedBorderColor,
        uncheckedIconColor = uncheckedIconColor,
        disabledCheckedThumbColor = disabledCheckedThumbColor,
        disabledCheckedTrackColor = disabledCheckedTrackColor,
        disabledCheckedBorderColor = disabledCheckedBorderColor,
        disabledCheckedIconColor = disabledCheckedIconColor,
        disabledUncheckedThumbColor = disabledUncheckedThumbColor,
        disabledUncheckedTrackColor = disabledUncheckedTrackColor,
        disabledUncheckedBorderColor = disabledUncheckedBorderColor,
        disabledUncheckedIconColor = disabledUncheckedIconColor
    )
}

private fun SwitchColors.thumbColor(enabled: Boolean, checked: Boolean): Color = when {
    enabled && checked -> checkedThumbColor
    enabled -> uncheckedThumbColor
    checked -> disabledCheckedThumbColor
    else -> disabledUncheckedThumbColor
}

private fun SwitchColors.trackColor(enabled: Boolean, checked: Boolean): Color = when {
    enabled && checked -> checkedTrackColor
    enabled -> uncheckedTrackColor
    checked -> disabledCheckedTrackColor
    else -> disabledUncheckedTrackColor
}

private fun SwitchColors.borderColor(enabled: Boolean, checked: Boolean): Color = when {
    enabled && checked -> checkedBorderColor
    enabled -> uncheckedBorderColor
    checked -> disabledCheckedBorderColor
    else -> disabledUncheckedBorderColor
}

private fun SwitchColors.iconColor(enabled: Boolean, checked: Boolean): Color = when {
    enabled && checked -> checkedIconColor
    enabled -> uncheckedIconColor
    checked -> disabledCheckedIconColor
    else -> disabledUncheckedIconColor
}

private val FocusRingWidth = 3.dp
private val FocusRingOffset = 2.dp

private fun Modifier.focusRing(focused: Boolean, color: Color, shape: Shape, offset: Dp = FocusRingOffset): Modifier =
    drawWithContent {
        drawContent()
        if (focused) {
            val inset = (offset + FocusRingWidth / 2).toPx()
            val ringSize = Size(size.width + inset * 2, size.height + inset * 2)
            val outline = shape.grow(inset, size, this).createOutline(ringSize, layoutDirection, this)
            translate(-inset, -inset) {
                drawOutline(outline, color, style = Stroke(FocusRingWidth.toPx()))
            }
        }
    }

private fun Shape.grow(by: Float, size: Size, density: Density): Shape = if (this is CornerBasedShape) {
    copy(
        topStart = CornerSize((topStart.toPx(size, density) + by).coerceAtLeast(0f)),
        topEnd = CornerSize((topEnd.toPx(size, density) + by).coerceAtLeast(0f)),
        bottomEnd = CornerSize((bottomEnd.toPx(size, density) + by).coerceAtLeast(0f)),
        bottomStart = CornerSize((bottomStart.toPx(size, density) + by).coerceAtLeast(0f))
    )
} else {
    this
}
