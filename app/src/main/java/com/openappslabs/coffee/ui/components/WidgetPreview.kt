package com.openappslabs.coffee.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.openappslabs.coffee.R

private val CardShape = RoundedCornerShape(16.dp)

@Composable
fun WidgetPreview(
    shape: Shape,
    backgroundColorProvider: () -> Color,
    iconColorProvider: () -> Color,
    modifier: Modifier = Modifier,
    rotationProvider: () -> Float = { 0f },
    flipScaleProvider: () -> Float = { 1f }
) {
    val iconPainter = painterResource(id = R.drawable.app_icon)

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = CardShape
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier.size(96.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            rotationZ = rotationProvider()
                            scaleX = flipScaleProvider()
                        }
                        .clip(shape)
                        .drawBehind {
                            drawRect(backgroundColorProvider())
                        }
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .drawBehind {
                            with(iconPainter) {
                                draw(
                                    size = size,
                                    colorFilter = ColorFilter.tint(iconColorProvider())
                                )
                            }
                        }
                )
            }
        }
    }
}
