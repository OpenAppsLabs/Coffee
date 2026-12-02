package com.openappslabs.coffee.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.openappslabs.coffee.R
import com.openappslabs.coffee.ui.theme.Dimens

private val CardShape = RoundedCornerShape(Dimens.CornerLarge)
private val ButtonSmallShape = RoundedCornerShape(Dimens.CornerSmall)

@Composable
fun WidgetTransform(
    isRotated: Boolean,
    isFlipped: Boolean,
    onRotateClick: () -> Unit,
    onFlipClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val inactiveContainer = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    val inactiveContent = MaterialTheme.colorScheme.onSurface

    Card(
        modifier = modifier.width(64.dp),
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
                contentDescription = "Rotate shape",
                colors = transformButtonColors(isRotated, inactiveContainer, inactiveContent),
                onClick = onRotateClick
            )

            TransformActionButton(
                iconRes = R.drawable.flip_horizontal,
                contentDescription = "Flip shape",
                colors = transformButtonColors(isFlipped, inactiveContainer, inactiveContent),
                onClick = onFlipClick
            )
        }
    }
}

@Composable
private fun transformButtonColors(
    active: Boolean,
    inactiveContainer: Color,
    inactiveContent: Color
): ButtonColors = ButtonDefaults.filledTonalButtonColors(
    containerColor = if (active) MaterialTheme.colorScheme.primaryContainer else inactiveContainer,
    contentColor = if (active) MaterialTheme.colorScheme.onPrimaryContainer else inactiveContent
)

@Composable
private fun TransformActionButton(
    iconRes: Int,
    contentDescription: String,
    colors: ButtonColors,
    onClick: () -> Unit
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(Dimens.ButtonHeightCompact),
        shape = ButtonSmallShape,
        contentPadding = PaddingValues(0.dp),
        colors = colors
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = contentDescription,
            modifier = Modifier.size(Dimens.IconSmall)
        )
    }
}
