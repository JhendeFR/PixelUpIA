package com.jhendefr.pixelupia.ui.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jhendefr.pixelupia.R

/**
 * Renderiza el logo vectorial de PixelUp IA de forma siempre reactiva al esquema de colores
 * activo de Material 3 / Material You (modo claro, modo oscuro y Dynamic Color).
 */
@Composable
fun PixelUpLogoIcon(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    shape: Shape = RoundedCornerShape(10.dp),
    contentDescription: String? = null
) {
    val backgroundBrush = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.secondaryContainer
        )
    )
    val foregroundTint = MaterialTheme.colorScheme.onPrimaryContainer

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(backgroundBrush)
    ) {
        Image(
            painter = painterResource(id = R.drawable.pixelupia_logo_monochrome),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            colorFilter = ColorFilter.tint(foregroundTint),
            modifier = Modifier
                .fillMaxSize()
                .scale(1.42f)
        )
    }
}
