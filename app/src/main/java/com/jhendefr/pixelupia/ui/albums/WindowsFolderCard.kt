package com.jhendefr.pixelupia.ui.albums

import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.jhendefr.pixelupia.ui.theme.PixelUpIAMotion

/**
 * Tarjeta de album / grupo / sub-album estilo carpeta de Windows 11:
 * - Parte trasera de la carpeta con pestana superior izquierda.
 * - Imagen de portada (o collage) asomando desde el interior de la carpeta.
 * - Solapa frontal con el escalon curvo caracteristico de Windows 11.
 * - Si esta fijado, muestra un contorno limpio rodeando la silueta de la carpeta (sin iconos encima de la foto).
 * - Titulo centrado debajo (hasta 2 lineas) + contador discreto.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WindowsFolderCard(
    title: String,
    subtitle: String,
    coverUris: List<Uri>,
    isGroup: Boolean,
    groupAlbumCount: Int = 0,
    isPinned: Boolean,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 0.93f else 1f,
        animationSpec = PixelUpIAMotion.spatialFloatSpring,
        label = "windowsFolderScale"
    )

    val cs = MaterialTheme.colorScheme
    val folderBackColor = cs.primary.copy(alpha = 0.42f)
    val folderBackBase = cs.surfaceContainerHighest
    val folderFrontTop = cs.secondaryContainer
    val folderFrontBottom = cs.primaryContainer
    val folderFrontHighlight = cs.onPrimaryContainer.copy(alpha = 0.16f)
    val folderSubtleBorder = cs.outlineVariant.copy(alpha = 0.45f)
    val pinOutlineColor = cs.primary
    val selectedOutlineColor = cs.primary

    Column(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                else Color.Transparent
            )
            .semantics { selected = isSelected }
            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.16f)
        ) {
            // Capa 1: Fondo trasero de la carpeta con pestana superior izquierda
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val r = w * 0.075f
                val tabW = w * 0.42f
                val tabH = h * 0.14f
                val slopeW = w * 0.08f

                val backPath = Path().apply {
                    moveTo(r, 0f)
                    lineTo(tabW - r, 0f)
                    quadraticTo(tabW, 0f, tabW + slopeW * 0.45f, tabH * 0.5f)
                    quadraticTo(tabW + slopeW * 0.8f, tabH, tabW + slopeW + r * 0.5f, tabH)
                    lineTo(w - r, tabH)
                    quadraticTo(w, tabH, w, tabH + r)
                    lineTo(w, h - r)
                    quadraticTo(w, h, w - r, h)
                    lineTo(r, h)
                    quadraticTo(0f, h, 0f, h - r)
                    lineTo(0f, r)
                    quadraticTo(0f, 0f, r, 0f)
                    close()
                }
                drawPath(path = backPath, color = folderBackBase)
                drawPath(path = backPath, color = folderBackColor)

                // Contorno limpio de fijado o seleccion rodeando la silueta de la carpeta
                if (isPinned || isSelected) {
                    drawPath(
                        path = backPath,
                        color = if (isSelected) selectedOutlineColor else pinOutlineColor,
                        style = Stroke(
                            width = if (isSelected) 3.dp.toPx() else 2.2.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                } else {
                    drawPath(
                        path = backPath,
                        color = folderSubtleBorder,
                        style = Stroke(
                            width = 1.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }

            // Capa 2: Portada del album (o collage) asomando desde dentro de la carpeta
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.90f)
                    .fillMaxHeight(0.68f)
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                if (isGroup && coverUris.size >= 2) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        AsyncImage(
                            model = coverUris[0],
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                        )
                        AsyncImage(
                            model = coverUris[1],
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                        )
                    }
                } else {
                    AsyncImage(
                        model = coverUris.firstOrNull(),
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Capa 3: Solapa frontal de la carpeta estilo Windows 11
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val r = w * 0.075f
                val frontLeftY = h * 0.54f
                val frontRightY = h * 0.45f
                val stepStartX = w * 0.36f
                val stepEndX = w * 0.50f

                val frontPath = Path().apply {
                    moveTo(0f, frontLeftY + r)
                    quadraticTo(0f, frontLeftY, r, frontLeftY)
                    lineTo(stepStartX, frontLeftY)
                    cubicTo(
                        stepStartX + (stepEndX - stepStartX) * 0.45f, frontLeftY,
                        stepStartX + (stepEndX - stepStartX) * 0.55f, frontRightY,
                        stepEndX, frontRightY
                    )
                    lineTo(w - r, frontRightY)
                    quadraticTo(w, frontRightY, w, frontRightY + r)
                    lineTo(w, h - r)
                    quadraticTo(w, h, w - r, h)
                    lineTo(r, h)
                    quadraticTo(0f, h, 0f, h - r)
                    close()
                }
                drawPath(
                    path = frontPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(folderFrontTop, folderFrontBottom),
                        startY = frontRightY,
                        endY = h
                    )
                )
                // Borde superior luminoso sutil acorde al tema M3
                drawLine(
                    color = folderFrontHighlight,
                    start = Offset(stepEndX, frontRightY + 1f),
                    end = Offset(w - r, frontRightY + 1f),
                    strokeWidth = 1.2.dp.toPx()
                )
            }

            // Insignia discreta de grupo en esquina inferior derecha de la solapa frontal
            if (isGroup && groupAlbumCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.55f),
                    contentColor = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(Icons.Rounded.FolderCopy, contentDescription = null, modifier = Modifier.size(10.dp))
                        Text(
                            text = "$groupAlbumCount",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Indicador de seleccion en modo seleccion
            if (isSelectionMode) {
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .border(1.5.dp, MaterialTheme.colorScheme.surfaceContainerLowest, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = "Seleccionado",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.32f))
                            .border(1.5.dp, Color.White.copy(alpha = 0.9f), CircleShape)
                    )
                }
            }
        }

        // Titulo centrado debajo de la carpeta (hasta 2 lineas, estilo Windows)
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (isPinned) FontWeight.Bold else FontWeight.Medium,
            color = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, start = 2.dp, end = 2.dp)
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
