package com.jhendefr.pixelupia.ui.gallery.components

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
 * 3. Orden de las imagenes (Fecha, Nombre, Tamano) ascendente/descendente.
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
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.widthIn(min = 272.dp, max = 310.dp)
    ) {
        if (showLayoutOptions) {
            Text(
                text = "Diseño de vista",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )

            // Switch inmediato para habilitar/deshabilitar la division por fechas y mosaico dinamico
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

            // Selector accesible de columnas (3, 4, 5) sincronizado con pinch-to-zoom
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

        OptionsSortItem(
            label = "Fecha",
            subtitle = when (currentOrder) {
                SortOrder.DATE_DESC -> "Más recientes primero"
                SortOrder.DATE_ASC -> "Más antiguas primero"
                else -> null
            },
            categoryIcon = Icons.Default.DateRange,
            isSelected = currentOrder == SortOrder.DATE_DESC || currentOrder == SortOrder.DATE_ASC,
            isDesc = currentOrder == SortOrder.DATE_DESC,
            onClick = {
                val next = if (currentOrder == SortOrder.DATE_DESC) SortOrder.DATE_ASC else SortOrder.DATE_DESC
                onSortChange(next)
                onDismiss()
            }
        )

        OptionsSortItem(
            label = "Nombre",
            subtitle = when (currentOrder) {
                SortOrder.NAME_ASC -> "A → Z"
                SortOrder.NAME_DESC -> "Z → A"
                else -> null
            },
            categoryIcon = Icons.Default.SortByAlpha,
            isSelected = currentOrder == SortOrder.NAME_ASC || currentOrder == SortOrder.NAME_DESC,
            isDesc = currentOrder == SortOrder.NAME_DESC,
            onClick = {
                val next = if (currentOrder == SortOrder.NAME_ASC) SortOrder.NAME_DESC else SortOrder.NAME_ASC
                onSortChange(next)
                onDismiss()
            }
        )

        OptionsSortItem(
            label = "Tamaño",
            subtitle = when (currentOrder) {
                SortOrder.SIZE_DESC -> "Mayor a menor"
                SortOrder.SIZE_ASC -> "Menor a mayor"
                else -> null
            },
            categoryIcon = Icons.Default.Storage,
            isSelected = currentOrder == SortOrder.SIZE_DESC || currentOrder == SortOrder.SIZE_ASC,
            isDesc = currentOrder == SortOrder.SIZE_DESC,
            onClick = {
                val next = if (currentOrder == SortOrder.SIZE_DESC) SortOrder.SIZE_ASC else SortOrder.SIZE_DESC
                onSortChange(next)
                onDismiss()
            }
        )

        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun OptionsSortItem(
    label: String,
    subtitle: String?,
    categoryIcon: ImageVector,
    isSelected: Boolean,
    isDesc: Boolean,
    onClick: () -> Unit
) {
    val contentColor = if (isSelected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
    } else {
        Color.Transparent
    }

    DropdownMenuItem(
        modifier = Modifier
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .minimumInteractiveComponentSize(),
        text = {
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = contentColor
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        },
        leadingIcon = {
            Icon(
                imageVector = categoryIcon,
                contentDescription = null,
                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        trailingIcon = {
            if (isSelected) {
                val rotation by animateFloatAsState(
                    targetValue = if (isDesc) 0f else 180f,
                    animationSpec = PixelUpIAMotion.spatialFloatSpring,
                    label = "sortDirectionRotation"
                )
                Icon(
                    imageVector = Icons.Default.ArrowDownward,
                    contentDescription = if (isDesc) "Descendente" else "Ascendente",
                    modifier = Modifier.rotate(rotation),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        },
        onClick = onClick
    )
}
