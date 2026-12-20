package com.openappslabs.coffee.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.openappslabs.coffee.R

@Composable
fun AboutRow(
    label: String,
    value: String,
    iconPainter: Painter,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    showChevron: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    SectionRow(
        icon = iconPainter,
        title = value,
        eyebrow = label,
        iconTint = tint,
        titleMaxLines = 1,
        modifier = modifier,
        onClick = onClick,
        trailing = if (showChevron) {
            {
                Icon(
                    painter = painterResource(id = R.drawable.external_link),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.outline
                )
            }
        } else {
            null
        }
    )
}