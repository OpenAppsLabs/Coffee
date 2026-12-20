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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.platform.LocalContext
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
import com.openappslabs.coffee.ui.theme.WidgetContentGray
import com.openappslabs.coffee.ui.theme.WidgetDarkGray
import com.openappslabs.coffee.ui.theme.WidgetShapeLibrary
import com.openappslabs.coffee.utils.findActivity
import com.openappslabs.coffee.widgets.WidgetVariant
import kotlinx.coroutines.launch

private val ButtonLargeShape = RoundedCornerShape(Dimens.CornerLarge)
private val ColorAnimationSpec = tween<Color>(durationMillis = Dimens.AnimDurationStandard)
private val MorphAnimationSpec = tween<Float>(durationMillis = Dimens.AnimDurationStandard)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WidgetScreen(
    onNavigateBack: () -> Unit = {},
    viewModel: WidgetScreenViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isEditing = viewModel.isEditing

    val rawPolygons = remember { WidgetShapeLibrary.getRawPolygons() }
    val fallbackPolygon = remember(rawPolygons) { rawPolygons.values.first() }
    var morph by remember {
        val initialPolygon = rawPolygons[uiState.selectedShapeName] ?: fallbackPolygon
        mutableStateOf(Morph(start = initialPolygon, end = initialPolygon))
    }
    val morphProgress = remember { Animatable(1f) }
    val transformAnimationSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    var targetRotation by remember { mutableFloatStateOf(uiState.rotation.toFloat()) }
    val rotationAnimatable = remember { Animatable(uiState.rotation.toFloat()) }
    val flipScaleAnimatable = remember { Animatable(if (uiState.isFlipped) -1f else 1f) }

    LaunchedEffect(uiState.isLoaded) {
        if (uiState.isLoaded) {
            val loadedPolygon = rawPolygons[uiState.selectedShapeName] ?: fallbackPolygon
            morph = Morph(loadedPolygon, loadedPolygon)
            morphProgress.snapTo(1f)
            targetRotation = uiState.rotation.toFloat()
            rotationAnimatable.snapTo(targetRotation)
            flipScaleAnimatable.snapTo(if (uiState.isFlipped) -1f else 1f)
        }
    }

    val animatedShape = remember(morph) {
        MorphShape(morph = morph, progressProvider = { morphProgress.value })
    }
    var isPreviewActive by remember { mutableStateOf(true) }

    LaunchedEffect(uiState.selectedVariant) {
        isPreviewActive = true
    }

    val animatedColor by animateColorAsState(
        targetValue = when {
            !isPreviewActive -> WidgetDarkGray
            uiState.selectedVariant == WidgetVariant.MATERIAL.key -> MaterialTheme.colorScheme.primary
            else -> Color.Black
        },
        label = "ColorAnimation",
        animationSpec = ColorAnimationSpec
    )

    val animatedIconColor by animateColorAsState(
        targetValue = when {
            !isPreviewActive -> WidgetContentGray
            uiState.selectedVariant == WidgetVariant.MATERIAL.key -> MaterialTheme.colorScheme.onPrimary
            else -> Color.White
        },
        label = "IconColorAnimation",
        animationSpec = ColorAnimationSpec
    )

    val animatedBorderColor by animateColorAsState(
        targetValue = if (isPreviewActive) {
            Color.Transparent
        } else {
            WidgetContentGray.copy(alpha = 0.35f)
        },
        label = "BorderColorAnimation",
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
        topBar = {
            Header(
                title = if (isEditing) "Edit Widget" else "Add Widget",
                actionIcon = painterResource(id = if (isEditing) R.drawable.close else R.drawable.chevron_left),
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
                        viewModel.saveOrPinWidget(activity) {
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
                        .weight(if (isEditing) 1f else 2f)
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
                .padding(start = 16.dp, end = 16.dp, top = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(Dimens.PaddingMedium),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WidgetPreview(
                    shape = animatedShape,
                    backgroundColor = animatedColor,
                    iconColor = animatedIconColor,
                    borderColor = animatedBorderColor,
                    rotationProvider = { rotationAnimatable.value },
                    scaleXProvider = { flipScaleAnimatable.value },
                    onClick = { isPreviewActive = !isPreviewActive },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )

                WidgetTransform(
                    rotationDegrees = uiState.rotation,
                    isFlipped = uiState.isFlipped,
                    onRotateClick = {
                        viewModel.rotateShape()
                        targetRotation += 90f
                        val nextTarget = targetRotation
                        scope.launch {
                            rotationAnimatable.animateTo(
                                targetValue = nextTarget,
                                animationSpec = transformAnimationSpec
                            )
                        }
                    },
                    onFlipClick = {
                        val nextFlipped = !uiState.isFlipped
                        viewModel.toggleFlip()
                        scope.launch {
                            flipScaleAnimatable.animateTo(
                                targetValue = if (nextFlipped) -1f else 1f,
                                animationSpec = transformAnimationSpec
                            )
                        }
                    },
                    modifier = Modifier.fillMaxHeight()
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    WidgetTheme(
                        selectedVariant = uiState.selectedVariant,
                        onVariantSelected = viewModel::selectVariant,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }

            WidgetShapes(
                selectedShapeName = uiState.selectedShapeName,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                onShapeSelected = { newShape ->
                    if (newShape != uiState.selectedShapeName) {
                        val currentPolygon = rawPolygons[uiState.selectedShapeName]
                        val newPolygon = rawPolygons[newShape]
                        if (currentPolygon != null && newPolygon != null) {
                            morph = Morph(currentPolygon, newPolygon)
                            scope.launch {
                                morphProgress.snapTo(0f)
                                morphProgress.animateTo(1f, animationSpec = MorphAnimationSpec)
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
        return Outline.Generic(androidPath.asComposePath())
    }
}
