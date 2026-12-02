package com.openappslabs.coffee.ui.components

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.openappslabs.coffee.R
import com.openappslabs.coffee.data.CoffeeState
import com.openappslabs.coffee.ui.theme.Dimens

private val ColorAnimationSpec = tween<Color>(durationMillis = 300, easing = FastOutSlowInEasing)
private val CornerAnimationSpec = tween<Dp>(durationMillis = Dimens.AnimDurationStandard, easing = FastOutSlowInEasing)
private val StandardAnimationSpec = tween<Float>(durationMillis = 400, easing = FastOutSlowInEasing)

private data class ToggleVisualState(
    val isActive: Boolean,
    val showPopup: Boolean
)

@Composable
fun TimeToggleButton(
    coffeeState: CoffeeState,
    onToggle: (Boolean, Int) -> Unit,
    onDurationSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPopup by remember { mutableStateOf(false) }

    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.surfaceContainerLow
    val onActiveColor = MaterialTheme.colorScheme.onPrimary
    val onInactiveColor = MaterialTheme.colorScheme.onSurface

    val transition = updateTransition(
        targetState = ToggleVisualState(coffeeState.isActive, showPopup),
        label = "TimeToggleTransition"
    )

    val containerColor by transition.animateColor(
        transitionSpec = { ColorAnimationSpec },
        label = "ContainerColor"
    ) { state -> if (state.isActive) activeColor else inactiveColor }

    val contentColor by transition.animateColor(
        transitionSpec = { ColorAnimationSpec },
        label = "ContentColor"
    ) { state -> if (state.isActive) onActiveColor else onInactiveColor }

    val rightButtonBg by transition.animateColor(
        transitionSpec = { ColorAnimationSpec },
        label = "RightButtonBg"
    ) { state -> if (state.isActive || state.showPopup) activeColor else inactiveColor }

    val rightButtonContent by transition.animateColor(
        transitionSpec = { ColorAnimationSpec },
        label = "RightButtonContent"
    ) { state -> if (state.isActive || state.showPopup) onActiveColor else onInactiveColor }

    val rightCornerRadiusState = transition.animateDp(
        transitionSpec = { CornerAnimationSpec },
        label = "CornerRadius"
    ) { state -> if (state.showPopup) Dimens.CornerExtraLarge else 0.dp }

    val arrowRotationState = transition.animateFloat(
        transitionSpec = { StandardAnimationSpec },
        label = "ArrowRotation"
    ) { state -> if (state.showPopup) 180f else 0f }

    val rightButtonShape = remember(rightCornerRadiusState) {
        val startCornerSize = object : CornerSize {
            override fun toPx(shapeSize: Size, density: Density): Float =
                with(density) { rightCornerRadiusState.value.toPx() }
        }
        val endCornerSize = CornerSize(Dimens.CornerExtraLarge)
        RoundedCornerShape(
            topStart = startCornerSize,
            topEnd = endCornerSize,
            bottomEnd = endCornerSize,
            bottomStart = startCornerSize
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(Dimens.ButtonHeightStandard),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Button(
            onClick = { onToggle(!coffeeState.isActive, coffeeState.duration) },
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(topStart = Dimens.CornerExtraLarge, bottomStart = Dimens.CornerExtraLarge, topEnd = 0.dp, bottomEnd = 0.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = containerColor,
                contentColor = contentColor
            )
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(id = R.drawable.app_icon),
                    contentDescription = null,
                    modifier = Modifier.size(Dimens.IconSmall)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Coffee",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Button(
            onClick = { showPopup = true },
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            shape = rightButtonShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = rightButtonBg,
                contentColor = rightButtonContent
            )
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${coffeeState.duration}m",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    painter = painterResource(id = R.drawable.chevron_down),
                    contentDescription = null,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer { rotationZ = arrowRotationState.value }
                )
            }
        }
    }

    if (showPopup) {
        TimeSelectionDialog(
            currentMinutes = coffeeState.duration,
            onTimeSelected = { newTime ->
                onDurationSelected(newTime)
                showPopup = false
                if (coffeeState.isActive) {
                    onToggle(true, newTime)
                }
            },
            onDismiss = { showPopup = false }
        )
    }
}