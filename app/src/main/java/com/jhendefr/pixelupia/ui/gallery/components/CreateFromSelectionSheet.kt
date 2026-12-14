package com.jhendefr.pixelupia.ui.gallery.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.FileCopy
import androidx.compose.material.icons.outlined.PhotoAlbum
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.jhendefr.pixelupia.data.local.room.MemoryStoryEntity
import com.jhendefr.pixelupia.domain.model.Photo

private enum class BatchCreateMode {
    MENU,
    NEW_MEMORY,
    PICK_EXISTING_MEMORY
}

/**
 * Hoja inferior Material 3 para crear un recuerdo manual, anadir a uno existente
 * o guardar/crear un album (carpeta) directamente desde las fotos seleccionadas.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateFromSelectionSheet(
    selectedPhotos: List<Photo>,
    existingStories: List<MemoryStoryEntity>,
    onCreateManualMemory: (title: String, photoIds: List<Long>) -> Unit,
    onAddToExistingMemory: (storyId: Long, photoIds: List<Long>) -> Unit,
    onMoveToAlbum: () -> Unit,
    onCopyToAlbum: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var mode by remember { mutableStateOf(BatchCreateMode.MENU) }
    var memoryTitle by remember { mutableStateOf("") }
    val selectedIds = remember(selectedPhotos) { selectedPhotos.map { it.id } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 20.dp)
        ) {
            // Encabezado con resumen y miniaturas de la seleccion
            Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                Text(
                    text = when (mode) {
                        BatchCreateMode.MENU -> "Crear o guardar selección"
                        BatchCreateMode.NEW_MEMORY -> "Nuevo recuerdo manual"
                        BatchCreateMode.PICK_EXISTING_MEMORY -> "Añadir a un recuerdo"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (selectedPhotos.size == 1) {
                        "1 foto seleccionada"
                    } else {
                        "${selectedPhotos.size} fotos seleccionadas"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (selectedPhotos.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(selectedPhotos.take(12), key = { it.id }) { photo ->
                        AsyncImage(
                            model = photo.uri,
                            contentDescription = photo.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            when (mode) {
                BatchCreateMode.MENU -> {
                    ListItem(
                        headlineContent = {
                            Text(
                                text = "Crear recuerdo manual",
                                fontWeight = FontWeight.Medium
                            )
                        },
                        supportingContent = {
                            Text("Agrupa estas fotos como una historia destacada en PixelUp IA")
                        },
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Outlined.AutoStories,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable { mode = BatchCreateMode.NEW_MEMORY }
                    )

                    if (existingStories.isNotEmpty()) {
                        ListItem(
                            headlineContent = {
                                Text(
                                    text = "Añadir a un recuerdo existente",
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            supportingContent = {
                                Text("Incluye la selección en uno de tus ${existingStories.size} recuerdos")
                            },
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Outlined.PhotoAlbum,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.clickable { mode = BatchCreateMode.PICK_EXISTING_MEMORY }
                        )
                    }

                    ListItem(
                        headlineContent = {
                            Text(
                                text = "Copiar a un álbum o crear carpeta",
                                fontWeight = FontWeight.Medium
                            )
                        },
                        supportingContent = {
                            Text("Mantiene los originales y crea una copia en la carpeta destino")
                        },
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Outlined.FileCopy,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable {
                            onDismiss()
                            onCopyToAlbum()
                        }
                    )

                    ListItem(
                        headlineContent = {
                            Text(
                                text = "Mover a un álbum o carpeta nueva",
                                fontWeight = FontWeight.Medium
                            )
                        },
                        supportingContent = {
                            Text("Traslada los archivos seleccionados a otra carpeta del dispositivo")
                        },
                        leadingContent = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.DriveFileMove,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable {
                            onDismiss()
                            onMoveToAlbum()
                        }
                    )
                }

                BatchCreateMode.NEW_MEMORY -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        OutlinedTextField(
                            value = memoryTitle,
                            onValueChange = { memoryTitle = it },
                            label = { Text("Título del recuerdo") },
                            placeholder = { Text("Ej. Viaje de verano, Cumpleaños...") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = { mode = BatchCreateMode.MENU },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Volver")
                            }
                            Button(
                                onClick = {
                                    if (memoryTitle.isNotBlank() && selectedIds.isNotEmpty()) {
                                        onCreateManualMemory(memoryTitle.trim(), selectedIds)
                                    }
                                },
                                enabled = memoryTitle.isNotBlank() && selectedIds.isNotEmpty(),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Crear recuerdo")
                            }
                        }
                    }
                }

                BatchCreateMode.PICK_EXISTING_MEMORY -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        existingStories.take(8).forEach { story ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        onAddToExistingMemory(story.storyId, selectedIds)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AsyncImage(
                                        model = story.coverUri,
                                        contentDescription = story.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = story.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = story.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Outlined.CreateNewFolder,
                                        contentDescription = "Añadir aquí",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = { mode = BatchCreateMode.MENU },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Volver")
                        }
                    }
                }
            }
        }
    }
}
