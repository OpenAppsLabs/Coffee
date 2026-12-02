package com.openappslabs.coffee.ui.theme

import android.graphics.Matrix
import android.graphics.Path as AndroidPath
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.rectangle
import androidx.graphics.shapes.toPath

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
object WidgetShapeLibrary {

    private val rawPolygonsCache by lazy {
        mapOf(
            "Circle" to MaterialShapes.Circle,
            "Square" to RoundedPolygon.rectangle(
                width = 1f,
                height = 1f,
                centerX = 0.5f,
                centerY = 0.5f,
                rounding = CornerRounding(radius = 0.2f, smoothing = 0f)
            ),
            "Slanted" to MaterialShapes.Slanted,
            "Arch" to MaterialShapes.Arch,
            "Arrow" to MaterialShapes.Arrow,
            "Boom" to MaterialShapes.Boom,
            "Burst" to MaterialShapes.Burst,
            "Clam Shell" to MaterialShapes.ClamShell,
            "Diamond" to MaterialShapes.Diamond,
            "Gem" to MaterialShapes.Gem,
            "Heart" to MaterialShapes.Heart,
            "Pentagon" to MaterialShapes.Pentagon,
            "Semi Circle" to MaterialShapes.SemiCircle,
            "Triangle" to MaterialShapes.Triangle,
            "Oval" to MaterialShapes.Oval,
            "Pill" to MaterialShapes.Pill,
            "Fan" to MaterialShapes.Fan,
            "Sunny" to MaterialShapes.Sunny,
            "Very Sunny" to MaterialShapes.VerySunny,
            "Cookie 4" to MaterialShapes.Cookie4Sided,
            "Cookie 6" to MaterialShapes.Cookie6Sided,
            "Cookie 7" to MaterialShapes.Cookie7Sided,
            "Cookie 9" to MaterialShapes.Cookie9Sided,
            "Cookie 12" to MaterialShapes.Cookie12Sided,
            "Clover 4" to MaterialShapes.Clover4Leaf,
            "Clover 8" to MaterialShapes.Clover8Leaf,
            "Soft Burst" to MaterialShapes.SoftBurst,
            "Soft Boom" to MaterialShapes.SoftBoom,
            "Flower" to MaterialShapes.Flower,
            "Puffy" to MaterialShapes.Puffy,
            "Puffy Diamond" to MaterialShapes.PuffyDiamond,
            "Ghost" to MaterialShapes.Ghostish,
            "Pixel Circle" to MaterialShapes.PixelCircle,
            "Pixel Triangle" to MaterialShapes.PixelTriangle,
            "Bun" to MaterialShapes.Bun,
        )
    }

    private val shapesCache by lazy {
        rawPolygonsCache.mapValues { (_, polygon) -> PolygonShape(polygon) }
    }

    private val shapeEntriesCache by lazy {
        shapesCache.toList()
    }

    fun getShapes(): Map<String, Shape> = shapesCache

    fun getShapeEntries(): List<Pair<String, Shape>> = shapeEntriesCache

    fun getRawPolygons(): Map<String, RoundedPolygon> = rawPolygonsCache

    fun warmUp() {
        shapeEntriesCache.forEach { (_, shape) ->
            (shape as? PolygonShape)?.warmUpPath()
        }
    }
}

private class PolygonShape(private val polygon: RoundedPolygon) : Shape {
    private val basePath: AndroidPath by lazy { polygon.toPath() }
    private val matrix = Matrix()
    private var lastSize = Size.Unspecified
    private var lastOutline: Outline.Generic? = null

    fun warmUpPath() {
        basePath
    }

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val cached = lastOutline
        if (cached != null && lastSize == size) {
            return cached
        }
        matrix.reset()
        matrix.setScale(size.width, size.height)
        val scaledPath = AndroidPath()
        basePath.transform(matrix, scaledPath)
        val outline = Outline.Generic(scaledPath.asComposePath())
        lastSize = size
        lastOutline = outline
        return outline
    }
}
