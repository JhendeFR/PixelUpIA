package com.jhendefr.pixelupia.ui.albums

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.jhendefr.pixelupia.domain.model.AlbumViewMode
import com.jhendefr.pixelupia.ui.theme.PixelUpIAMotion

/**
 * Boton unico Material 3 (solo icono representativo, sin texto) para ciclar entre los 5 modos:
 * 2 columnas (2x2) -> 3 columnas (3x3) -> 4 columnas (4x4) -> Lista vertical -> Carpetas estilo Windows.
 */
@Composable
fun AlbumViewModeCycleButton(
    viewMode: AlbumViewMode,
    onCycle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val tint = MaterialTheme.colorScheme.onSurface

    IconButton(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onCycle()
        },
        modifier = modifier
            .minimumInteractiveComponentSize()
            .semantics {
                contentDescription = "Cambiar vista de álbumes, modo actual: ${viewMode.shortLabel}"
            }
    ) {
        AnimatedContent(
            targetState = viewMode,
            transitionSpec = {
                (fadeIn(PixelUpIAMotion.effectsFloatSpring) + scaleIn(initialScale = 0.8f))
                    .togetherWith(fadeOut(PixelUpIAMotion.effectsFloatSpring) + scaleOut(targetScale = 0.8f))
            },
            label = "AlbumViewModeIconOnly"
        ) { mode ->
            when (mode) {
                AlbumViewMode.GRID_2 -> Icon(
                    imageVector = Icons.Rounded.GridView,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
                AlbumViewMode.GRID_3 -> Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
                AlbumViewMode.GRID_4 -> FourColumnsGridIcon(
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
                AlbumViewMode.LIST_VERTICAL -> Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ViewList,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
                AlbumViewMode.LIST_HORIZONTAL -> Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/**
 * Icono nitido de cuadricula 4x4 para representar la vista de 4 columnas.
 */
@Composable
private fun FourColumnsGridIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cols = 4
        val gap = size.width * 0.1f
        val cell = (size.width - gap * (cols - 1)) / cols
        val radius = CornerRadius(cell * 0.28f, cell * 0.28f)
        for (r in 0 until cols) {
            for (c in 0 until cols) {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(c * (cell + gap), r * (cell + gap)),
                    size = Size(cell, cell),
                    cornerRadius = radius
                )
            }
        }
    }
}
