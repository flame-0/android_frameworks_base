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

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import foundation.e.elib.R
import kotlin.math.roundToInt
import com.android.settingslib.spa.framework.util.wrapOnSwitchWithLog

@Composable
internal fun SettingsSwitch(
    checked: Boolean?,
    changeable: () -> Boolean,
    onCheckedChange: ((newChecked: Boolean) -> Unit)? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    if (checked != null) {
        ESwitch(
            checked = checked,
            onCheckedChange = wrapOnSwitchWithLog(onCheckedChange),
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

@Composable
fun ESwitch(checked: Boolean, onCheckedChange: ((newChecked: Boolean) -> Unit)? = null, enabled: Boolean, interactionSource: MutableInteractionSource) {
    val thumbSize = 24.dp
    val trackWidth = 52.dp
    val trackHeight = 28.dp
    val switchPadding = 2.dp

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
            if (state) trackWidth - thumbSize - switchPadding else switchPadding
        }

    Box(
        modifier =
            Modifier.width(trackWidth)
                .height(trackHeight)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    color =
                        if (checked && enabled) colorResource(R.color.e_switch_track_on)
                        else colorResource(R.color.e_switch_track_off)
                )
                .clickable(
                    enabled = enabled,  // Handle whether switch can be clicked
                    onClick = { onCheckedChange?.invoke(!checked) },
                    interactionSource = interactionSource,
                    indication = null
                )
    ) {
        Box(
            modifier =
                Modifier.size(thumbSize)
                    .offset {
                        IntOffset(thumbOffsetX.roundToPx(), switchPadding.toPx().roundToInt())
                    }
                    .clip(CircleShape)
                    .background(
                        color =
                            if (checked && enabled) colorResource(R.color.e_switch_thumb_on)
                            else colorResource(R.color.e_switch_thumb_off)
                    )
                    .clickable(
                        enabled = enabled,  // Handle whether switch can be clicked
                        onClick = { onCheckedChange?.invoke(!checked) },
                        interactionSource = interactionSource,
                        indication = null
                    )
        )
    }
}
