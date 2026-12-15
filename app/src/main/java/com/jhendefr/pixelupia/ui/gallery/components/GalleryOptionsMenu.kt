package com.jhendefr.pixelupia.ui.gallery.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jhendefr.pixelupia.domain.model.SortOrder
import com.jhendefr.pixelupia.ui.theme.PixelUpIAMotion

/**
 * Menu de 3 puntos (Material 3) para configurar:
 * 1. Division dinamica por fechas y tamano de mosaico (habilitar/deshabilitar con Switch inmediato).
 * 2. Densidad de columnas (3, 4 o 5) como alternativa accesible al gesto pinch-to-zoom.
 * 3. Orden de las imagenes (Fecha, Nombre, Tamano) con iconos M3 redondeados y flecha giratoria fluida.
 */
@Composable
fun GalleryOptionsMenu(
    expanded: Boolean,
    showLayoutOptions: Boolean,
    isDynamicDateLayoutEnabled: Boolean,
    gridColumnCount: Int,
    currentOrder: SortOrder,
    onDismiss: () -> Unit,
    onToggleDynamicDateLayout: (Boolean) -> Unit,
    onChangeGridColumns: (Int) -> Unit,
    onSortChange: (SortOrder) -> Unit
) {
    val haptic = LocalHapticFeedback.current

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.widthIn(min = 280.dp, max = 316.dp)
    ) {
        if (showLayoutOptions) {
            Text(
                text = "Diseño de vista",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleDynamicDateLayout(!isDynamicDateLayoutEnabled) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Dashboard,
                    contentDescription = null,
                    tint = if (isDynamicDateLayoutEnabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Fechas y mosaico",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isDynamicDateLayoutEnabled) {
                            "Agrupado por fecha y tamaño dinámico"
                        } else {
                            "Cuadrícula uniforme"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = isDynamicDateLayoutEnabled,
                    onCheckedChange = onToggleDynamicDateLayout
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Columnas",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        listOf(3, 4, 5).forEach { col ->
                            val isSelected = gridColumnCount == col
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.secondaryContainer
                                        else Color.Transparent
                                    )
                                    .semantics { selected = isSelected }
                                    .clickable(role = Role.RadioButton) { onChangeGridColumns(col) }
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$col",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 6.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            )
        }

        Text(
            text = "Ordenar por",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        )

        OptionsSortRow(
            label = "Fecha",
            subtitle = when (currentOrder) {
                SortOrder.DATE_DESC -> "Más recientes primero"
                SortOrder.DATE_ASC -> "Más antiguas primero"
                else -> "Orden cronológico"
            },
            categoryIcon = Icons.Rounded.CalendarMonth,
            isSelected = currentOrder == SortOrder.DATE_DESC || currentOrder == SortOrder.DATE_ASC,
            isDesc = currentOrder == SortOrder.DATE_DESC,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val next = if (currentOrder == SortOrder.DATE_DESC) SortOrder.DATE_ASC else SortOrder.DATE_DESC
                onSortChange(next)
            }
        )

        OptionsSortRow(
            label = "Nombre",
            subtitle = when (currentOrder) {
                SortOrder.NAME_ASC -> "A → Z"
                SortOrder.NAME_DESC -> "Z → A"
                else -> "Orden alfabético"
            },
            categoryIcon = Icons.Rounded.SortByAlpha,
            isSelected = currentOrder == SortOrder.NAME_ASC || currentOrder == SortOrder.NAME_DESC,
            isDesc = currentOrder == SortOrder.NAME_DESC,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val next = if (currentOrder == SortOrder.NAME_ASC) SortOrder.NAME_DESC else SortOrder.NAME_ASC
                onSortChange(next)
            }
        )

        OptionsSortRow(
            label = "Tamaño",
            subtitle = when (currentOrder) {
                SortOrder.SIZE_DESC -> "Mayor a menor"
                SortOrder.SIZE_ASC -> "Menor a mayor"
                else -> "Peso del archivo"
            },
            categoryIcon = Icons.Rounded.DataUsage,
            isSelected = currentOrder == SortOrder.SIZE_DESC || currentOrder == SortOrder.SIZE_ASC,
            isDesc = currentOrder == SortOrder.SIZE_DESC,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val next = if (currentOrder == SortOrder.SIZE_DESC) SortOrder.SIZE_ASC else SortOrder.SIZE_DESC
                onSortChange(next)
            }
        )

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun OptionsSortRow(
    label: String,
    subtitle: String,
    categoryIcon: ImageVector,
    isSelected: Boolean,
    isDesc: Boolean,
    onClick: () -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f)
        } else {
            Color.Transparent
        },
        animationSpec = PixelUpIAMotion.effectsColorSpring,
        label = "sortRowContainer"
    )
    val iconContainerColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        animationSpec = PixelUpIAMotion.effectsColorSpring,
        label = "sortIconBadgeBg"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = PixelUpIAMotion.effectsColorSpring,
        label = "sortIconTint"
    )
    val arrowRotation by animateFloatAsState(
        targetValue = if (isDesc) 0f else 180f,
        animationSpec = PixelUpIAMotion.spatialFloatSpring,
        label = "sortDirectionArrowRotation"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .minimumInteractiveComponentSize()
            .semantics { selected = isSelected }
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = iconContainerColor,
            contentColor = iconTint,
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = categoryIcon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
            AnimatedContent(
                targetState = subtitle,
                transitionSpec = {
                    fadeIn(PixelUpIAMotion.effectsFloatSpring) togetherWith
                        fadeOut(PixelUpIAMotion.effectsFloatSpring)
                },
                label = "sortSubtitleTransition"
            ) { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.82f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = isSelected,
            enter = fadeIn(PixelUpIAMotion.effectsFloatSpring) + scaleIn(
                animationSpec = PixelUpIAMotion.spatialFloatSpring,
                initialScale = 0.7f
            ),
            exit = fadeOut(PixelUpIAMotion.effectsFloatSpring) + scaleOut(
                animationSpec = PixelUpIAMotion.effectsFloatSpring,
                targetScale = 0.7f
            )
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(30.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDownward,
                        contentDescription = if (isDesc) "Orden descendente" else "Orden ascendente",
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { rotationZ = arrowRotation }
                    )
                }
            }
        }
    }
}
