package com.openappslabs.coffee.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.openappslabs.coffee.R

private val CardShape = RoundedCornerShape(16.dp)

@Composable
fun WidgetPreview(
    shape: Shape,
    backgroundColor: Color,
    iconColor: Color,
    modifier: Modifier = Modifier,
    borderColor: Color = Color.Transparent,
    rotationProvider: () -> Float = { 0f },
    scaleXProvider: () -> Float = { 1f },
    onClick: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val cardColors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    )
    val content: @Composable ColumnScope.() -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier.size(100.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            scaleX = scaleXProvider()
                        }
                        .graphicsLayer {
                            rotationZ = rotationProvider()
                        }
                        .clip(shape)
                        .background(backgroundColor)
                        .then(
                            if (borderColor.alpha > 0f) {
                                Modifier.border(width = 1.dp, color = borderColor, shape = shape)
                            } else {
                                Modifier
                            }
                        )
                )
                Icon(
                    painter = painterResource(id = R.drawable.app_icon),
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    }

    if (onClick != null) {
        Card(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
            modifier = modifier.fillMaxWidth(),
            colors = cardColors,
            shape = CardShape,
            content = content
        )
    } else {
        Card(
            modifier = modifier.fillMaxWidth(),
            colors = cardColors,
            shape = CardShape,
            content = content
        )
    }
}