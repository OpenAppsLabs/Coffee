package com.openappslabs.coffee.ui.screens.widgetscreen

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Matrix
import android.graphics.Path as AndroidPath
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.toPath
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.openappslabs.coffee.R
import com.openappslabs.coffee.ui.components.Header
import com.openappslabs.coffee.ui.components.WidgetPreview
import com.openappslabs.coffee.ui.components.WidgetShapes
import com.openappslabs.coffee.ui.components.WidgetTheme
import com.openappslabs.coffee.ui.components.WidgetTransform
import com.openappslabs.coffee.ui.theme.Dimens
import com.openappslabs.coffee.ui.theme.WidgetShapeLibrary
import com.openappslabs.coffee.utils.findActivity
import com.openappslabs.coffee.widgets.WidgetVariant
import kotlinx.coroutines.launch

private val ButtonLargeShape = RoundedCornerShape(Dimens.CornerLarge)
private val ColorAnimationSpec = tween<Color>(durationMillis = Dimens.AnimDurationStandard)
private val TransformAnimationSpec = tween<Float>(durationMillis = Dimens.AnimDurationStandard)
private val RotateFlipAnimationSpec = tween<Float>(durationMillis = Dimens.AnimDurationFast)

@Composable
fun WidgetScreen(
    onNavigateBack: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: WidgetScreenViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isEditing = viewModel.isEditing

    val rawPolygons = remember { WidgetShapeLibrary.getRawPolygons() }
    val shapes = remember { WidgetShapeLibrary.getShapes() }
    val fallbackShape = remember(shapes) { shapes.values.first() }
    var morph by remember { mutableStateOf<Morph?>(null) }
    val morphProgress = remember { Animatable(1f) }
    val config = uiState.config
    val previewRotation = remember { Animatable(config.rotationDegrees.toFloat()) }
    val previewFlipScale = remember { Animatable(if (config.isFlipped) -1f else 1f) }

    LaunchedEffect(uiState.isLoaded) {
        if (uiState.isLoaded) {
            morph = null
            morphProgress.snapTo(1f)
            previewRotation.snapTo(config.rotationDegrees.toFloat())
            previewFlipScale.snapTo(if (config.isFlipped) -1f else 1f)
        }
    }

    val staticShape = remember(config.shape, shapes) {
        shapes[config.shape] ?: fallbackShape
    }
    val previewShape = remember(morph, staticShape) {
        morph?.let { MorphShape(morph = it, progressProvider = { morphProgress.value }) } ?: staticShape
    }

    val animatedColorState = animateColorAsState(
        targetValue = if (config.variant == WidgetVariant.MATERIAL.key) {
            MaterialTheme.colorScheme.primary
        } else {
            Color.Black
        },
        label = "ColorAnimation",
        animationSpec = ColorAnimationSpec
    )

    val animatedIconColorState = animateColorAsState(
        targetValue = if (config.variant == WidgetVariant.MATERIAL.key) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            Color.White
        },
        label = "IconColorAnimation",
        animationSpec = ColorAnimationSpec
    )

    val onCancel = remember(isEditing, activity, onNavigateBack) {
        {
            if (isEditing) {
                activity?.setResult(Activity.RESULT_CANCELED)
                activity?.finish()
            } else {
                onNavigateBack()
            }
            Unit
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            Header(
                title = if (isEditing) "Edit Widget" else "Add Widget",
                actionIcon = painterResource(id = R.drawable.chevron_left),
                onActionClick = onCancel,
                actionContentDescription = if (isEditing) "Cancel" else "Back"
            )
        },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isEditing) {
                    FilledTonalButton(
                        onClick = onCancel,
                        enabled = !uiState.isSaving,
                        modifier = Modifier
                            .weight(1f)
                            .height(Dimens.ButtonHeightStandard),
                        shape = ButtonLargeShape
                    ) {
                        Text(
                            text = "Cancel",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
                Button(
                    onClick = {
                        viewModel.saveWidget {
                            if (isEditing) {
                                val resultValue = Intent().putExtra(
                                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                                    viewModel.appWidgetId
                                )
                                activity?.setResult(Activity.RESULT_OK, resultValue)
                                activity?.finish()
                            } else {
                                onNavigateBack()
                            }
                        }
                    },
                    enabled = !uiState.isSaving,
                    modifier = Modifier
                        .weight(1f)
                        .height(Dimens.ButtonHeightStandard),
                    shape = ButtonLargeShape
                ) {
                    Text(
                        text = if (isEditing) "Save Changes" else "Add to Homescreen",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WidgetPreview(
                    shape = previewShape,
                    backgroundColorProvider = { animatedColorState.value },
                    iconColorProvider = { animatedIconColorState.value },
                    rotationProvider = { previewRotation.value },
                    flipScaleProvider = { previewFlipScale.value },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )

                WidgetTransform(
                    isRotated = config.rotationDegrees != 0,
                    isFlipped = config.isFlipped,
                    onRotateClick = {
                        if (!previewRotation.isRunning) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.rotateShape()
                            scope.launch {
                                previewRotation.animateTo(
                                    targetValue = previewRotation.targetValue + 90f,
                                    animationSpec = RotateFlipAnimationSpec
                                )
                            }
                        }
                    },
                    onFlipClick = {
                        if (!previewFlipScale.isRunning) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            val nextFlipped = !config.isFlipped
                            viewModel.toggleFlip()
                            scope.launch {
                                previewFlipScale.animateTo(
                                    targetValue = if (nextFlipped) -1f else 1f,
                                    animationSpec = RotateFlipAnimationSpec
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxHeight()
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    WidgetTheme(
                        selectedVariant = config.variant,
                        onVariantSelected = viewModel::selectVariant,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }

            WidgetShapes(
                selectedShapeName = config.shape,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                onShapeSelected = { newShape ->
                    if (newShape != config.shape) {
                        val currentPolygon = rawPolygons[config.shape]
                        val newPolygon = rawPolygons[newShape]
                        if (currentPolygon != null && newPolygon != null) {
                            val nextMorph = Morph(currentPolygon, newPolygon)
                            morph = nextMorph
                            scope.launch {
                                try {
                                    morphProgress.snapTo(0f)
                                    morphProgress.animateTo(1f, animationSpec = TransformAnimationSpec)
                                } finally {
                                    if (morph === nextMorph) {
                                        morph = null
                                    }
                                }
                            }
                        }
                        viewModel.selectShape(newShape)
                    }
                }
            )
        }
    }
}

private class MorphShape(
    private val morph: Morph,
    private val progressProvider: () -> Float
) : Shape {
    private val matrix = Matrix()
    private val androidPath = AndroidPath()
    private val composePath = androidPath.asComposePath()

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        matrix.reset()
        matrix.setScale(size.width, size.height)
        androidPath.rewind()
        morph.toPath(progress = progressProvider(), path = androidPath)
        androidPath.transform(matrix)
        return Outline.Generic(composePath)
    }
}
