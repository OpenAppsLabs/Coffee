package com.openappslabs.coffee.widgets

import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.openappslabs.coffee.R
import com.openappslabs.coffee.data.CoffeeDataStore
import com.openappslabs.coffee.repository.CoffeeRepository
import com.openappslabs.coffee.repository.WidgetRepository
import com.openappslabs.coffee.ui.theme.WidgetContentGray
import com.openappslabs.coffee.ui.theme.WidgetDarkGray
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first

private val DarkGray = WidgetDarkGray
private val ContentGray = WidgetContentGray

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun dataStore(): CoffeeDataStore
    fun coffeeRepository(): CoffeeRepository
    fun widgetRepository(): WidgetRepository
}

abstract class BaseCoffeeWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val dataStore = EntryPointAccessors.fromApplication(
            context.applicationContext,
            WidgetEntryPoint::class.java
        ).dataStore()

        provideContent {
            val isActive by dataStore.observeIsActive().collectAsState(initial = false)
            val size = LocalSize.current
            val prefs = currentState<Preferences>()
            val shapeName = prefs[WidgetPrefKeys.SHAPE] ?: "Circle"
            val variant = prefs[WidgetPrefKeys.VARIANT] ?: WidgetVariant.DEFAULT.key
            val rotationDegrees = prefs[WidgetPrefKeys.ROTATION] ?: 0
            val isFlipped = prefs[WidgetPrefKeys.FLIP] ?: false

            val isDynamic = variant == WidgetVariant.MATERIAL.key && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

            val backgroundColor = if (isDynamic) {
                if (isActive) GlanceTheme.colors.primary else GlanceTheme.colors.surfaceVariant
            } else {
                ColorProvider(if (isActive) Color.Black else DarkGray)
            }

            val contentColor = if (isDynamic) {
                if (isActive) GlanceTheme.colors.onPrimary else GlanceTheme.colors.onSurfaceVariant
            } else {
                ColorProvider(if (isActive) Color.White else ContentGray)
            }

            GlanceTheme {
                CoffeeWidgetContent(
                    size = size,
                    shapeName = shapeName,
                    rotationDegrees = rotationDegrees,
                    isFlipped = isFlipped,
                    backgroundColor = backgroundColor,
                    contentColor = contentColor
                )
            }
        }
    }

    @Composable
    private fun CoffeeWidgetContent(
        size: DpSize,
        shapeName: String,
        rotationDegrees: Int,
        isFlipped: Boolean,
        backgroundColor: ColorProvider,
        contentColor: ColorProvider
    ) {
        val context = LocalContext.current

        val shapeBitmap = remember(size, shapeName, rotationDegrees, isFlipped) {
            val density = context.resources.displayMetrics.density

            val isSquareShape = shapeName == "Square"
            val isRectangular = kotlin.math.abs(size.width.value - size.height.value) > 25f
            val shouldForceSquare = !isSquareShape && isRectangular

            val targetWidth = if (shouldForceSquare) minOf(size.width, size.height) else size.width
            val targetHeight = if (shouldForceSquare) minOf(size.width, size.height) else size.height

            WidgetShapeRenderer.createShapeBitmap(
                shapeName = shapeName,
                color = Color.White,
                widthPx = (targetWidth.value * density).toInt(),
                heightPx = (targetHeight.value * density).toInt(),
                rotationDegrees = rotationDegrees,
                isFlipped = isFlipped
            ).apply {
                this.density = context.resources.displayMetrics.densityDpi
            }
        }

        Box(
            modifier = GlanceModifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val isRectangular = kotlin.math.abs(size.width.value - size.height.value) > 25f
            val isSquareShape = shapeName == "Square"

            Box(
                modifier = GlanceModifier
                    .then(
                        if (!isSquareShape && isRectangular) {
                            GlanceModifier.size(minOf(size.width, size.height))
                        } else {
                            GlanceModifier.fillMaxSize()
                        }
                    )
                    .clickable(actionRunCallback<ToggleCoffeeAction>()),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(shapeBitmap),
                    contentDescription = null,
                    modifier = GlanceModifier.fillMaxSize(),
                    colorFilter = ColorFilter.tint(backgroundColor)
                )
                WidgetLayoutBuilder(size, contentColor, shapeName)
            }
        }
    }

    @Composable
    private fun WidgetLayoutBuilder(
        size: DpSize,
        contentColor: ColorProvider,
        shapeName: String
    ) {
        val isTall = size.height >= 100.dp
        val isWide = size.width >= 100.dp
        val showText = (isTall && isWide) || (shapeName == "Square" && (isTall || isWide))
        val useHorizontal = isWide && !isTall

        if (useHorizontal) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CoffeeIcon(contentColor)
                if (showText) {
                    WidgetLabel("Coffee", contentColor)
                }
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CoffeeIcon(contentColor)
                if (showText) {
                    val label = if (shapeName == "Square" && isTall && !isWide) "CO\nFF\nEE" else "Coffee"
                    WidgetLabel(label, contentColor)
                }
            }
        }
    }

    @Composable
    private fun WidgetLabel(text: String, color: ColorProvider) {
        Text(
            text = text,
            style = TextStyle(
                color = color,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            ),
            modifier = GlanceModifier.padding(if (text.contains("\n")) 0.dp else 4.dp)
        )
    }

    @Composable
    private fun CoffeeIcon(tintColor: ColorProvider) {
        Image(
            provider = ImageProvider(R.drawable.app_icon),
            contentDescription = null,
            modifier = GlanceModifier.size(22.dp),
            colorFilter = ColorFilter.tint(tintColor)
        )
    }
}

class CoffeeWidget : BaseCoffeeWidget()

class CoffeeWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = CoffeeWidget()

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        EntryPointAccessors.fromApplication(
            context.applicationContext,
            WidgetEntryPoint::class.java
        ).widgetRepository().applyBroadcastConfig(intent)
    }
}

class ToggleCoffeeAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            WidgetEntryPoint::class.java
        )
        val coffeeState = entryPoint.dataStore().coffeeState.first()
        entryPoint.coffeeRepository().toggleCoffee(!coffeeState.isActive, coffeeState.duration)
    }
}

fun createApiPreview(context: Context, config: WidgetConfig): RemoteViews {
    val displayMetrics = context.resources.displayMetrics
    val density = displayMetrics.density
    val sizePx = (110 * density).toInt()

    val isDynamic = config.variant == WidgetVariant.MATERIAL.key && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val bgColor = if (isDynamic) {
        android.graphics.Color.DKGRAY
    } else {
        android.graphics.Color.BLACK
    }

    val bitmap = WidgetShapeRenderer.createShapeBitmap(
        shapeName = config.shape,
        color = Color(bgColor),
        widthPx = sizePx,
        heightPx = sizePx,
        rotationDegrees = config.rotationDegrees,
        isFlipped = config.isFlipped
    ).apply {
        this.density = displayMetrics.densityDpi
    }

    return RemoteViews(context.packageName, R.layout.widget_pin_preview).apply {
        setImageViewBitmap(R.id.preview_image, bitmap)
    }
}
