package com.openappslabs.coffee.widgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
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
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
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
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.openappslabs.coffee.R
import com.openappslabs.coffee.data.CoffeeDataStore
import com.openappslabs.coffee.services.CoffeeService
import com.openappslabs.coffee.services.CoffeeTileService
import com.openappslabs.coffee.ui.theme.WidgetContentGray
import com.openappslabs.coffee.ui.theme.WidgetDarkGray
import com.openappslabs.coffee.utils.Constants
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

val VARIANT_KEY = stringPreferencesKey(Constants.Widget.KEY_VARIANT)
val SHAPE_KEY = stringPreferencesKey(Constants.Widget.KEY_SHAPE)
val ROTATION_KEY = intPreferencesKey(Constants.Widget.KEY_ROTATION)
val FLIPPED_KEY = booleanPreferencesKey(Constants.Widget.KEY_FLIPPED)
private val DarkGray = WidgetDarkGray
private val ContentGray = WidgetContentGray

internal fun normalizeWidgetRotation(degrees: Int): Int = ((degrees % 360) + 360) % 360

abstract class BaseCoffeeWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val dataStore = CoffeeDataStore(context.applicationContext)

        provideContent {
            val coffeeState by dataStore.coffeeState.collectAsState(
                initial = com.openappslabs.coffee.data.CoffeeState()
            )
            val size = LocalSize.current
            val prefs = currentState<Preferences>()
            val shapeName = prefs[SHAPE_KEY] ?: "Circle"
            val variant = prefs[VARIANT_KEY] ?: "Default"
            val rotation = normalizeWidgetRotation(prefs[ROTATION_KEY] ?: 0)
            val isFlipped = prefs[FLIPPED_KEY] ?: false

            val isDynamic = variant == "Material" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

            val backgroundColor = when {
                !coffeeState.isActive -> ColorProvider(DarkGray)
                isDynamic -> GlanceTheme.colors.primary
                else -> ColorProvider(Color.Black)
            }

            val contentColor = when {
                !coffeeState.isActive -> ColorProvider(ContentGray)
                isDynamic -> GlanceTheme.colors.onPrimary
                else -> ColorProvider(Color.White)
            }

            GlanceTheme {
                CoffeeWidgetContent(
                    isActive = coffeeState.isActive,
                    size = size,
                    shapeName = shapeName,
                    rotation = rotation,
                    isFlipped = isFlipped,
                    hideWidgetText = coffeeState.hideWidgetText,
                    backgroundColor = backgroundColor,
                    contentColor = contentColor
                )
            }
        }
    }

    @Composable
    private fun CoffeeWidgetContent(
        isActive: Boolean,
        size: DpSize,
        shapeName: String,
        rotation: Int,
        isFlipped: Boolean,
        hideWidgetText: Boolean,
        backgroundColor: ColorProvider,
        contentColor: ColorProvider
    ) {
        val context = LocalContext.current

        val shapeBitmap = remember(size, shapeName, rotation, isFlipped) {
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
                rotationDegrees = rotation,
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
                WidgetLayoutBuilder(size, contentColor, shapeName, hideWidgetText)
            }
        }
    }

    @Composable
    private fun WidgetLayoutBuilder(
        size: DpSize,
        contentColor: ColorProvider,
        shapeName: String,
        hideWidgetText: Boolean
    ) {
        val isTall = size.height >= 100.dp
        val isWide = size.width >= 100.dp
        val showText = !hideWidgetText && ((isTall && isWide) || (shapeName == "Square" && (isTall || isWide)))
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

private fun handleWidgetSettings(context: Context, intent: Intent, widget: GlanceAppWidget) {
    val shapeName = intent.getStringExtra(Constants.Widget.KEY_SHAPE) ?: return
    val variantName = intent.getStringExtra(Constants.Widget.KEY_VARIANT) ?: return
    val rotation = normalizeWidgetRotation(intent.getIntExtra(Constants.Widget.KEY_ROTATION, 0))
    val isFlipped = intent.getBooleanExtra(Constants.Widget.KEY_FLIPPED, false)
    val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)

    if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        scope.launch {
            try {
                val glanceId = GlanceAppWidgetManager(context).getGlanceIdBy(appWidgetId)

                updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                    prefs.toMutablePreferences().apply {
                        this[SHAPE_KEY] = shapeName
                        this[VARIANT_KEY] = variantName
                        this[ROTATION_KEY] = rotation
                        this[FLIPPED_KEY] = isFlipped
                    }
                }
                widget.update(context, glanceId)
            } catch (_: Exception) {
                widget.updateAll(context)
            } finally {
                scope.cancel()
            }
        }
    }
}

class CoffeeWidget : BaseCoffeeWidget()

class CoffeeWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = CoffeeWidget()
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        handleWidgetSettings(context, intent, glanceAppWidget)
    }
}

class ToggleCoffeeAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val dataStore = CoffeeDataStore(context.applicationContext)
        val coffeeState = dataStore.coffeeState.first()
        val newState = !coffeeState.isActive

        dataStore.setCoffeeStatus(newState)

        val intent = Intent(context, CoffeeService::class.java).apply {
            if (newState) {
                putExtra(Constants.Service.EXTRA_DURATION_MINUTES, coffeeState.duration)
            } else {
                action = Constants.Service.ACTION_STOP
            }
        }

        ContextCompat.startForegroundService(context, intent)

        android.service.quicksettings.TileService.requestListeningState(
            context, ComponentName(context, CoffeeTileService::class.java)
        )
    }
}

fun createApiPreview(
    context: Context,
    shapeName: String,
    variant: String,
    rotation: Int = 0,
    isFlipped: Boolean = false
): RemoteViews {
    val displayMetrics = context.resources.displayMetrics
    val density = displayMetrics.density
    val sizePx = (110 * density).toInt()

    val isDynamic = variant == "Material" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val bgColor = if (isDynamic) {
        android.graphics.Color.DKGRAY
    } else {
        android.graphics.Color.BLACK
    }

    val bitmap = WidgetShapeRenderer.createShapeBitmap(
        shapeName = shapeName,
        color = Color(bgColor),
        widthPx = sizePx,
        heightPx = sizePx,
        rotationDegrees = rotation,
        isFlipped = isFlipped
    ).apply {
        this.density = displayMetrics.densityDpi
    }

    return RemoteViews(context.packageName, R.layout.widget_pin_preview).apply {
        setImageViewBitmap(R.id.preview_image, bitmap)
    }
}