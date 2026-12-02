package com.openappslabs.coffee.ui.screens.settingsscreen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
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
import com.openappslabs.coffee.ui.screens.settingsscreen.components.SettingsGroup
import com.openappslabs.coffee.ui.screens.settingsscreen.components.SettingsItemArrow
import com.openappslabs.coffee.ui.screens.settingsscreen.components.SettingsItemSwitch
import com.openappslabs.coffee.utils.rememberWriteSettingsPermission

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    onAboutClick: () -> Unit,
    viewModel: SettingsScreenViewModel = hiltViewModel()
) {
    val coffeeState by viewModel.coffeeState.collectAsStateWithLifecycle()
    val writeSettingsPermission = rememberWriteSettingsPermission()

    LaunchedEffect(writeSettingsPermission.isGranted) {
        if (!writeSettingsPermission.isGranted && coffeeState.isAlternateMode) {
            viewModel.setAlternateMode(false)
        }
    }

    val onAlternateModeChange = remember(viewModel, writeSettingsPermission) {
        { enabled: Boolean ->
            if (enabled) {
                if (writeSettingsPermission.isGranted) {
                    viewModel.setAlternateMode(true)
                } else {
                    writeSettingsPermission.requestPermission()
                }
            } else {
                viewModel.setAlternateMode(false)
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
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
                SettingsGroup {
                    SettingsItemSwitch(
                        icon = painterResource(id = R.drawable.sliders_horizontal),
                        title = "Alternate Mode",
                        subtitle = "Turn this on if coffee doesn't work for you",
                        checked = coffeeState.isAlternateMode,
                        enabled = !coffeeState.isActive,
                        onCheckedChange = onAlternateModeChange
                    )
                }
            }

            item {
                SettingsGroup {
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
