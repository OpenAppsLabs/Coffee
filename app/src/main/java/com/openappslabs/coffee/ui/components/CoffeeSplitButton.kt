package com.openappslabs.coffee.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.openappslabs.coffee.R
import com.openappslabs.coffee.data.CoffeeState
import com.openappslabs.coffee.ui.theme.Dimens
import com.openappslabs.coffee.utils.Constants

private val ArrowAnimationSpec = tween<Float>(
    durationMillis = Dimens.AnimDurationStandard,
    easing = FastOutSlowInEasing
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CoffeeSplitButton(
    coffeeState: CoffeeState,
    onToggle: (Boolean, Int) -> Unit,
    onDurationSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPopup by remember { mutableStateOf(false) }

    val toggleInteractionSource = remember { MutableInteractionSource() }
    val durationInteractionSource = remember { MutableInteractionSource() }

    val buttonColors = ToggleButtonDefaults.colors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        checkedContainerColor = MaterialTheme.colorScheme.primary,
        checkedContentColor = MaterialTheme.colorScheme.onPrimary
    )

    val arrowRotation by animateFloatAsState(
        targetValue = if (showPopup) 180f else 0f,
        animationSpec = ArrowAnimationSpec,
        label = "ArrowRotation"
    )

    ButtonGroup(
        overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState) },
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(Dimens.ButtonHeightStandard)
    ) {
        customItem(
            buttonGroupContent = {
                ToggleButton(
                    checked = coffeeState.isActive,
                    onCheckedChange = { onToggle(!coffeeState.isActive, coffeeState.duration) },
                    shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                    colors = buttonColors,
                    interactionSource = toggleInteractionSource,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .animateWidth(toggleInteractionSource)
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
            },
            menuContent = { menuState ->
                DropdownMenuItem(
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.app_icon),
                            contentDescription = null,
                            modifier = Modifier.size(Dimens.IconSmall)
                        )
                    },
                    text = { Text(if (coffeeState.isActive) "Turn off Coffee" else "Turn on Coffee") },
                    onClick = {
                        onToggle(!coffeeState.isActive, coffeeState.duration)
                        menuState.dismiss()
                    }
                )
            }
        )

        customItem(
            buttonGroupContent = {
                ToggleButton(
                    checked = coffeeState.isActive || showPopup,
                    onCheckedChange = { showPopup = true },
                    shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                    colors = buttonColors,
                    interactionSource = durationInteractionSource,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .animateWidth(durationInteractionSource)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = Constants.Timer.durationLabel(coffeeState.duration),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            painter = painterResource(id = R.drawable.chevron_down),
                            contentDescription = null,
                            modifier = Modifier
                                .size(Dimens.IconSmall)
                                .graphicsLayer { rotationZ = arrowRotation }
                        )
                    }
                }
            },
            menuContent = { menuState ->
                DropdownMenuItem(
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.chevron_down),
                            contentDescription = null,
                            modifier = Modifier.size(Dimens.IconSmall)
                        )
                    },
                    text = { Text("Duration (${Constants.Timer.durationLabel(coffeeState.duration)})") },
                    onClick = {
                        showPopup = true
                        menuState.dismiss()
                    }
                )
            }
        )
    }

    if (showPopup) {
        TimeSelectionDialog(
            currentMinutes = coffeeState.duration,
            options = Constants.Timer.timeOptions(coffeeState.unlimitedOption),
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
