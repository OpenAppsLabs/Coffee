package com.openappslabs.coffee.ui.components

import android.os.SystemClock
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.openappslabs.coffee.R
import com.openappslabs.coffee.ui.theme.CoffeeTheme
import com.openappslabs.coffee.ui.theme.Dimens

private val CardShape = RoundedCornerShape(Dimens.CornerLarge)
private val ButtonSmallShape = RoundedCornerShape(Dimens.CornerSmall)
private const val CLICK_COOLDOWN_MS = 350L

@Composable
fun WidgetTransform(
    rotationDegrees: Int,
    isFlipped: Boolean,
    onRotateClick: () -> Unit,
    onFlipClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val normalizedRotation = ((rotationDegrees % 360) + 360) % 360

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = CardShape
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 8.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TransformActionButton(
                iconRes = R.drawable.rotate_cw,
                contentDescription = "Rotate widget shape",
                stateLabel = "$normalizedRotation degrees",
                isActive = normalizedRotation != 0,
                onClick = onRotateClick
            )

            TransformActionButton(
                iconRes = R.drawable.flip_horizontal_2,
                contentDescription = "Flip widget shape horizontally",
                stateLabel = if (isFlipped) "Flipped" else "Default",
                isActive = isFlipped,
                onClick = onFlipClick
            )
        }
    }
}

@Composable
private fun TransformActionButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    stateLabel: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val inactiveContainer = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    var lastClickTimeMs by remember { mutableLongStateOf(Long.MIN_VALUE) }

    FilledTonalButton(
        onClick = {
            val now = SystemClock.elapsedRealtime()
            if (lastClickTimeMs == Long.MIN_VALUE || now - lastClickTimeMs >= CLICK_COOLDOWN_MS) {
                lastClickTimeMs = now
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
        },
        modifier = Modifier
            .size(Dimens.ButtonHeightCompact)
            .semantics { stateDescription = stateLabel },
        shape = ButtonSmallShape,
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = if (isActive) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                inactiveContainer
            },
            contentColor = if (isActive) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        )
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = contentDescription,
            modifier = Modifier.size(Dimens.IconSmall)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun WidgetTransformPreview() {
    CoffeeTheme {
        WidgetTransform(
            rotationDegrees = 90,
            isFlipped = false,
            onRotateClick = {},
            onFlipClick = {}
        )
    }
}
