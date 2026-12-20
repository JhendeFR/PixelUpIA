package com.jhendefr.pixelupia.ui.albums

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
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.FilterNone
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import com.jhendefr.pixelupia.domain.model.AlbumSortOrder
import com.jhendefr.pixelupia.ui.theme.PixelUpIAMotion

/**
 * Menu de 3 puntos de la barra superior en la pestana de Albumes:
 * - "+ Crear album"
 * - "Albumes ocultos" (con insignia de conteo si hay ocultos)
 * - Ordenamiento (Ultima foto, Nombre, Cantidad, Peso total) con flecha giratoria M3.
 */
@Composable
fun AlbumsTopOptionsMenu(
    expanded: Boolean,
    currentSortOrder: AlbumSortOrder,
    hiddenAlbumCount: Int,
    onDismiss: () -> Unit,
    onCreateAlbumClick: () -> Unit,
    onHiddenAlbumsClick: () -> Unit,
    onSortChange: (AlbumSortOrder) -> Unit
) {
    val haptic = LocalHapticFeedback.current

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.widthIn(min = 280.dp, max = 316.dp)
    ) {
        // Accion: + Crear album
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp)
                .clip(RoundedCornerShape(14.dp))
                .minimumInteractiveComponentSize()
                .clickable(role = Role.Button) {
                    onDismiss()
                    onCreateAlbumClick()
                }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.CreateNewFolder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "+ Crear álbum",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Elige nombre y selecciona fotos",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Accion: Albumes ocultos
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp)
                .clip(RoundedCornerShape(14.dp))
                .minimumInteractiveComponentSize()
                .clickable(role = Role.Button) {
                    onDismiss()
                    onHiddenAlbumsClick()
                }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.VisibilityOff,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Álbumes ocultos",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (hiddenAlbumCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ) {
                    Text(
                        text = "$hiddenAlbumCount",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 6.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        )

        Text(
            text = "Ordenar álbumes por",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        )

        AlbumSortRow(
            label = "Última foto",
            subtitle = when (currentSortOrder) {
                AlbumSortOrder.LAST_PHOTO_DESC -> "Más recientes primero"
                AlbumSortOrder.LAST_PHOTO_ASC -> "Más antiguos primero"
                else -> "Fecha de última imagen"
            },
            icon = Icons.Rounded.CalendarMonth,
            isSelected = currentSortOrder == AlbumSortOrder.LAST_PHOTO_DESC || currentSortOrder == AlbumSortOrder.LAST_PHOTO_ASC,
            isDesc = currentSortOrder == AlbumSortOrder.LAST_PHOTO_DESC,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val next = if (currentSortOrder == AlbumSortOrder.LAST_PHOTO_DESC) {
                    AlbumSortOrder.LAST_PHOTO_ASC
                } else {
                    AlbumSortOrder.LAST_PHOTO_DESC
                }
                onSortChange(next)
            }
        )

        AlbumSortRow(
            label = "Nombre",
            subtitle = when (currentSortOrder) {
                AlbumSortOrder.NAME_ASC -> "A → Z"
                AlbumSortOrder.NAME_DESC -> "Z → A"
                else -> "Orden alfabético"
            },
            icon = Icons.Rounded.SortByAlpha,
            isSelected = currentSortOrder == AlbumSortOrder.NAME_ASC || currentSortOrder == AlbumSortOrder.NAME_DESC,
            isDesc = currentSortOrder == AlbumSortOrder.NAME_DESC,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val next = if (currentSortOrder == AlbumSortOrder.NAME_ASC) {
                    AlbumSortOrder.NAME_DESC
                } else {
                    AlbumSortOrder.NAME_ASC
                }
                onSortChange(next)
            }
        )

        AlbumSortRow(
            label = "Cantidad",
            subtitle = when (currentSortOrder) {
                AlbumSortOrder.COUNT_DESC -> "Más elementos primero"
                AlbumSortOrder.COUNT_ASC -> "Menos elementos primero"
                else -> "Cantidad de fotos"
            },
            icon = Icons.Rounded.FilterNone,
            isSelected = currentSortOrder == AlbumSortOrder.COUNT_DESC || currentSortOrder == AlbumSortOrder.COUNT_ASC,
            isDesc = currentSortOrder == AlbumSortOrder.COUNT_DESC,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val next = if (currentSortOrder == AlbumSortOrder.COUNT_DESC) {
                    AlbumSortOrder.COUNT_ASC
                } else {
                    AlbumSortOrder.COUNT_DESC
                }
                onSortChange(next)
            }
        )

        AlbumSortRow(
            label = "Peso total",
            subtitle = when (currentSortOrder) {
                AlbumSortOrder.SIZE_DESC -> "Mayor a menor"
                AlbumSortOrder.SIZE_ASC -> "Menor a mayor"
                else -> "Espacio ocupado"
            },
            icon = Icons.Rounded.DataUsage,
            isSelected = currentSortOrder == AlbumSortOrder.SIZE_DESC || currentSortOrder == AlbumSortOrder.SIZE_ASC,
            isDesc = currentSortOrder == AlbumSortOrder.SIZE_DESC,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val next = if (currentSortOrder == AlbumSortOrder.SIZE_DESC) {
                    AlbumSortOrder.SIZE_ASC
                } else {
                    AlbumSortOrder.SIZE_DESC
                }
                onSortChange(next)
            }
        )

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun AlbumSortRow(
    label: String,
    subtitle: String,
    icon: ImageVector,
    isSelected: Boolean,
    isDesc: Boolean,
    onClick: () -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f) else Color.Transparent,
        animationSpec = PixelUpIAMotion.effectsColorSpring,
        label = "albumSortBg"
    )
    val iconBg by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
        animationSpec = PixelUpIAMotion.effectsColorSpring,
        label = "albumSortIconBg"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = PixelUpIAMotion.effectsColorSpring,
        label = "albumSortIconTint"
    )
    val arrowRotation by animateFloatAsState(
        targetValue = if (isDesc) 0f else 180f,
        animationSpec = PixelUpIAMotion.spatialFloatSpring,
        label = "albumSortArrow"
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
            color = iconBg,
            contentColor = iconTint,
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
            )
            AnimatedContent(
                targetState = subtitle,
                transitionSpec = {
                    fadeIn(PixelUpIAMotion.effectsFloatSpring) togetherWith fadeOut(PixelUpIAMotion.effectsFloatSpring)
                },
                label = "albumSortSub"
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
            enter = fadeIn() + scaleIn(initialScale = 0.7f),
            exit = fadeOut() + scaleOut(targetScale = 0.7f)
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
                        contentDescription = if (isDesc) "Descendente" else "Ascendente",
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { rotationZ = arrowRotation }
                    )
                }
            }
        }
    }
}
