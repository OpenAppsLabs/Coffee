package com.openappslabs.coffee.ui.screens.homescreen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.openappslabs.coffee.ui.components.Header
import com.openappslabs.coffee.ui.components.HomeActionButton
import com.openappslabs.coffee.ui.components.TimeToggleButton
import com.openappslabs.coffee.ui.theme.WidgetShapeLibrary
import com.openappslabs.coffee.utils.requestAddCoffeeTile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onSettingsClick: () -> Unit = {},
    onAddWidgetClick: () -> Unit = {},
    viewModel: HomeScreenViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val coffeeState by viewModel.coffeeState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        withContext(Dispatchers.Default) {
            WidgetShapeLibrary.warmUp()
        }
    }

    val onToggle = remember(viewModel) { viewModel::toggleCoffee }
    val onDurationSelected = remember(viewModel) { viewModel::setSelectedDuration }
    val onAddTileClick = remember(context) { { context.requestAddCoffeeTile() } }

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
            TimeToggleButton(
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
