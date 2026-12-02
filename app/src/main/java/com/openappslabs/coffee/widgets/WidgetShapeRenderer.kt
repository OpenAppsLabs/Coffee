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
    private const val MAX_MASK_SIZE_PX = 256

    fun createShapeBitmap(
        shapeName: String,
        color: Color,
        widthPx: Int,
        heightPx: Int,
        rotationDegrees: Int = 0,
        isFlipped: Boolean = false
    ): Bitmap {
        val rawW = widthPx.coerceAtLeast(1)
        val rawH = heightPx.coerceAtLeast(1)
        val maxDim = maxOf(rawW, rawH)
        val scale = if (maxDim > MAX_MASK_SIZE_PX) MAX_MASK_SIZE_PX.toFloat() / maxDim else 1f
        val w = (rawW * scale).toInt().coerceAtLeast(1)
        val h = (rawH * scale).toInt().coerceAtLeast(1)

        val bitmap = createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            this.color = color.toArgb()
        }

        if (shapeName == "Square") {
            val radius = minOf(w, h) * 0.2f
            canvas.drawRoundRect(0f, 0f, w.toFloat(), h.toFloat(), radius, radius, paint)
        } else {
            val polygons = WidgetShapeLibrary.getRawPolygons()
            val polygon = polygons[shapeName] ?: MaterialShapes.Circle
            val path = polygon.toPath()
            val normalizedRotation = ((rotationDegrees % 360) + 360) % 360
            val matrix = Matrix().apply {
                if (isFlipped) postScale(-1f, 1f, 0.5f, 0.5f)
                if (normalizedRotation != 0) postRotate(normalizedRotation.toFloat(), 0.5f, 0.5f)
                postScale(w.toFloat(), h.toFloat())
            }
            path.transform(matrix)
            canvas.drawPath(path, paint)
        }
        return bitmap
    }
}
