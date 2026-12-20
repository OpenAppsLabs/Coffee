package com.openappslabs.coffee.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import com.openappslabs.coffee.R
import com.openappslabs.coffee.ui.theme.Dimens

@Composable
fun PermissionCard(
    icon: Painter,
    title: String,
    granted: Boolean,
    explanation: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    SectionRow(
        icon = icon,
        title = title,
        subtitle = explanation,
        modifier = modifier,
        onClick = if (granted) null else onClick,
        trailing = if (granted) {
            {
                Icon(
                    painter = painterResource(id = R.drawable.circle_check),
                    contentDescription = "Granted",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(Dimens.IconMedium)
                )
            }
        } else {
            null
        }
    )
}