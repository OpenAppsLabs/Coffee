package com.openappslabs.coffee.ui.screens.homescreen

import android.app.StatusBarManager
import android.content.ComponentName
import android.graphics.drawable.Icon
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.openappslabs.coffee.R
import com.openappslabs.coffee.services.CoffeeTileService
import com.openappslabs.coffee.ui.components.CoffeeSplitButton
import com.openappslabs.coffee.ui.components.Header
import com.openappslabs.coffee.ui.components.HomeActionButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onSettingsClick: () -> Unit = {},
    onAddWidgetClick: () -> Unit = {},
    viewModel: HomeScreenViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val coffeeState by viewModel.coffeeState.collectAsStateWithLifecycle()

    val onToggle = remember(viewModel) { viewModel::toggleCoffee }
    val onDurationSelected = remember(viewModel) { viewModel::setSelectedDuration }
    val onAddTileClick = remember(context) {
        {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val statusBarManager = context.getSystemService(StatusBarManager::class.java)
                statusBarManager?.requestAddTileService(
                    ComponentName(context, CoffeeTileService::class.java),
                    "Coffee",
                    Icon.createWithResource(context, R.drawable.app_icon),
                    { it.run() },
                    {}
                )
            } else {
                Toast.makeText(context, "Add tile manually via status bar", Toast.LENGTH_SHORT).show()
            }
            Unit
        }
    }

    Scaffold(
        topBar = {
            Header(
                title = "Coffee",
                actionIcon = painterResource(id = R.drawable.settings),
                onActionClick = onSettingsClick,
                actionContentDescription = "Settings"
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp, top = 8.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CoffeeSplitButton(
                coffeeState = coffeeState,
                onToggle = onToggle,
                onDurationSelected = onDurationSelected
            )

            HomeActionButton(
                text = "Add Quick Settings Tile",
                onClick = onAddTileClick
            )

            HomeActionButton(
                text = "Add Widget to Home",
                onClick = onAddWidgetClick
            )
        }
    }
}
