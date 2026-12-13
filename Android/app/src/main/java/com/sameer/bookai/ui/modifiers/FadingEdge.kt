package com.sameer.bookai.ui.modifiers

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

fun Modifier.verticalFadingEdge(
    fadeTop: Boolean,
    fadeBottom: Boolean
): Modifier = this
    .graphicsLayer(
        compositingStrategy = CompositingStrategy.Offscreen
    )
    .drawWithContent {
        val fadeHeight = 32.dp.toPx()
        val fadeFraction = fadeHeight / size.height

        drawContent()

        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0f to if (fadeTop) Color.Transparent else Color.Black,
                    fadeFraction to Color.Black,
                    (1f - fadeFraction) to Color.Black,
                    1f to if (fadeBottom) Color.Transparent else Color.Black
                )
            ),
            blendMode = BlendMode.DstIn
        )
    }