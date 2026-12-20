package com.openappslabs.coffee.widgets

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.createBitmap
import androidx.graphics.shapes.toPath
import com.openappslabs.coffee.ui.theme.WidgetShapeLibrary

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
object WidgetShapeRenderer {
    fun createShapeBitmap(
        shapeName: String,
        color: Color,
        widthPx: Int,
        heightPx: Int,
        rotationDegrees: Int = 0,
        isFlipped: Boolean = false
    ): Bitmap {
        val w = widthPx.coerceAtLeast(1)
        val h = heightPx.coerceAtLeast(1)
        val bitmap = createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.FILL
        }
        paint.color = color.toArgb()

        if (shapeName == "Square") {
            val radius = minOf(w, h) * 0.2f
            canvas.drawRoundRect(0f, 0f, w.toFloat(), h.toFloat(), radius, radius, paint)
        } else {
            val polygons = WidgetShapeLibrary.getRawPolygons()
            val polygon = polygons[shapeName] ?: MaterialShapes.Circle
            val path = polygon.toPath()
            val normalizedRotation = ((rotationDegrees % 360) + 360) % 360
            val matrix = Matrix().apply {
                postScale(w.toFloat(), h.toFloat())
                if (normalizedRotation != 0) {
                    postRotate(normalizedRotation.toFloat(), w / 2f, h / 2f)
                }
                if (isFlipped) {
                    postScale(-1f, 1f, w / 2f, h / 2f)
                }
            }
            path.transform(matrix)
            canvas.drawPath(path, paint)
        }
        return bitmap
    }
}