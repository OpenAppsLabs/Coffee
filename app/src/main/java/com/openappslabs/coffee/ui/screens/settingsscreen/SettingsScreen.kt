package com.openappslabs.coffee.ui.screens.settingsscreen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.openappslabs.coffee.R
import com.openappslabs.coffee.ui.components.Header
import com.openappslabs.coffee.ui.components.SectionCard
import com.openappslabs.coffee.ui.components.SectionDivider
import com.openappslabs.coffee.ui.screens.settingsscreen.components.SettingsItemArrow
import com.openappslabs.coffee.ui.screens.settingsscreen.components.SettingsItemSwitch
import com.openappslabs.coffee.utils.rememberPermissionHandler

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    onAboutClick: () -> Unit,
    viewModel: SettingsScreenViewModel = hiltViewModel()
) {
    val coffeeState by viewModel.coffeeState.collectAsStateWithLifecycle()
    val permissionHandler = rememberPermissionHandler()

    LaunchedEffect(permissionHandler.isWriteSettingsGranted) {
        if (!permissionHandler.isWriteSettingsGranted && coffeeState.isAlternateMode) {
            viewModel.setAlternateMode(false)
        }
    }

    val onAlternateModeChange = remember(viewModel, permissionHandler) {
        { enabled: Boolean ->
            if (enabled) {
                if (permissionHandler.isWriteSettingsGranted) {
                    viewModel.setAlternateMode(true)
                } else {
                    permissionHandler.requestWriteSettingsPermission()
                }
            } else {
                viewModel.setAlternateMode(false)
            }
        }
    }

    val onBatteryOptimizationClick = remember(permissionHandler) {
        {
            if (permissionHandler.isBatteryOptimizationIgnored) {
                permissionHandler.openSettings()
            } else {
                permissionHandler.requestBatteryExemption()
            }
        }
    }

    Scaffold(
        topBar = {
            Header(
                title = "Settings",
                actionIcon = painterResource(id = R.drawable.chevron_left),
                onActionClick = onBackClick,
                actionContentDescription = "Back"
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                SectionCard {
                    SettingsItemSwitch(
                        icon = painterResource(id = R.drawable.sliders_horizontal),
                        title = "Alternate Mode",
                        subtitle = "Turn this on if coffee doesn't work for you",
                        checked = coffeeState.isAlternateMode,
                        enabled = !coffeeState.isActive,
                        onCheckedChange = onAlternateModeChange
                    )

                    SectionDivider()

                    SettingsItemArrow(
                        icon = painterResource(id = R.drawable.battery_warning),
                        title = "Battery optimization",
                        subtitle = if (permissionHandler.isBatteryOptimizationIgnored) {
                            "Unrestricted • Manage in system settings"
                        } else {
                            "Tap to allow unrestricted background access"
                        },
                        onClick = onBatteryOptimizationClick
                    )
                }
            }

            item {
                SectionCard {
                    SettingsItemSwitch(
                        icon = painterResource(id = R.drawable.sun_dim),
                        title = "Allow screen dimming",
                        subtitle = if (coffeeState.isAlternateMode) {
                            "Unavailable while Alternate Mode is on"
                        } else {
                            "Dim display based on system screen timeout"
                        },
                        checked = coffeeState.allowDimming,
                        enabled = !coffeeState.isAlternateMode,
                        onCheckedChange = viewModel::setAllowDimming
                    )

                    SectionDivider()

                    SettingsItemSwitch(
                        icon = painterResource(id = R.drawable.infinity),
                        title = "Unlimited option",
                        subtitle = "Swap 120 minutes for ∞ in the duration picker",
                        checked = coffeeState.unlimitedOption,
                        enabled = !coffeeState.isActive,
                        onCheckedChange = viewModel::setUnlimitedOption
                    )

                    SectionDivider()

                    SettingsItemSwitch(
                        icon = painterResource(id = R.drawable.type),
                        title = "Hide widget text",
                        subtitle = "Hide the Coffee label on 2x2 and larger widgets",
                        checked = coffeeState.hideWidgetText,
                        onCheckedChange = viewModel::setHideWidgetText
                    )
                }
            }

            item {
                SectionCard {
                    SettingsItemArrow(
                        icon = painterResource(id = R.drawable.info),
                        title = "About",
                        subtitle = "Info & support",
                        onClick = onAboutClick
                    )
                }
            }
        }
    }
}
