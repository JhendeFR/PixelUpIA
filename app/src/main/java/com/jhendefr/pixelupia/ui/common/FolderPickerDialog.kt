package com.jhendefr.pixelupia.ui.common

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jhendefr.pixelupia.ui.theme.PixelUpIAMotion

private val INVALID_FOLDER_CHARS = Regex("""[\\/:*?"<>|]""")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderPickerDialog(
    title: String,
    existingFolders: List<String>,
    onFolderSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val isCopyAction = remember(title) { title.contains("Copiar", ignoreCase = true) }
    var isCreatingNew by remember { mutableStateOf(existingFolders.isEmpty()) }
    var newFolderName by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFolder by remember(existingFolders) {
        mutableStateOf(existingFolders.firstOrNull().orEmpty())
    }

    val filteredFolders = remember(existingFolders, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) existingFolders
        else existingFolders.filter { it.contains(q, ignoreCase = true) }
    }

    val trimmedNewName = newFolderName.trim()
    val hasInvalidChars = INVALID_FOLDER_CHARS.containsMatchIn(trimmedNewName)
    val alreadyExists = trimmedNewName.isNotEmpty() &&
        existingFolders.any { it.equals(trimmedNewName, ignoreCase = true) }
    val canConfirm = if (isCreatingNew) {
        trimmedNewName.isNotEmpty() && !hasInvalidChars
    } else {
        selectedFolder.isNotBlank()
    }

    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                // Encabezado con insignia tonal Material 3
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isCopyAction) {
                                    Icons.Rounded.FileCopy
                                } else {
                                    Icons.AutoMirrored.Rounded.DriveFileMove
                                },
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isCreatingNew) {
                                "Crea una carpeta nueva en el dispositivo"
                            } else {
                                "Elige el álbum o carpeta de destino"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                AnimatedContent(
                    targetState = isCreatingNew,
                    transitionSpec = {
                        val direction = if (targetState) 1 else -1
                        (fadeIn(PixelUpIAMotion.effectsFloatSpring) +
                                slideInHorizontally(PixelUpIAMotion.spatialIntOffsetSpring) { direction * it / 4 })
                            .togetherWith(
                                fadeOut(PixelUpIAMotion.effectsFloatSpring) +
                                        slideOutHorizontally(PixelUpIAMotion.spatialIntOffsetSpring) { -direction * it / 4 }
                            )
                    },
                    label = "FolderPickerModeTransition"
                ) { creatingNew ->
                    if (!creatingNew) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (existingFolders.size > 5) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = { Text("Buscar carpeta") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = null
                                        )
                                    },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { searchQuery = "" }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Limpiar búsqueda"
                                                )
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (filteredFolders.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 24.dp, horizontal = 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "No se encontraron carpetas",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 240.dp)
                                            .padding(vertical = 6.dp, horizontal = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        items(filteredFolders, key = { it }) { folder ->
                                            val isSelected = folder == selectedFolder
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(
                                                        if (isSelected) {
                                                            MaterialTheme.colorScheme.secondaryContainer
                                                        } else {
                                                            Color.Transparent
                                                        }
                                                    )
                                                    .semantics { selected = isSelected }
                                                    .clickable(role = Role.RadioButton) {
                                                        selectedFolder = folder
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = if (isSelected) {
                                                        Icons.Rounded.Folder
                                                    } else {
                                                        Icons.Outlined.Folder
                                                    },
                                                    contentDescription = null,
                                                    tint = if (isSelected) {
                                                        MaterialTheme.colorScheme.onSecondaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Text(
                                                    text = folder,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = if (isSelected) {
                                                        MaterialTheme.colorScheme.onSecondaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    },
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                RadioButton(
                                                    selected = isSelected,
                                                    onClick = null
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            FilledTonalButton(
                                onClick = { isCreatingNew = true },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CreateNewFolder,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Crear carpeta nueva")
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newFolderName,
                                onValueChange = { newFolderName = it },
                                label = { Text("Nombre de la carpeta") },
                                placeholder = { Text("Ej. Viajes, Familia, Recibos") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.CreateNewFolder,
                                        contentDescription = null
                                    )
                                },
                                isError = hasInvalidChars,
                                supportingText = {
                                    when {
                                        hasInvalidChars -> Text("No uses caracteres especiales como / \\ : * ? \" < > |")
                                        alreadyExists -> Text("Esta carpeta ya existe; se usará la carpeta existente.")
                                        else -> Text("Se creará dentro de la galería del dispositivo.")
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(14.dp))

                // Botones de accion alineados segun jerarquia M3
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            if (isCreatingNew && existingFolders.isNotEmpty()) {
                                isCreatingNew = false
                            } else {
                                onDismiss()
                            }
                        },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(if (isCreatingNew && existingFolders.isNotEmpty()) "Volver" else "Cancelar")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val finalFolder = if (isCreatingNew) trimmedNewName else selectedFolder
                            if (finalFolder.isNotEmpty()) {
                                onFolderSelected(finalFolder)
                            }
                        },
                        enabled = canConfirm,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        val confirmLabel = when {
                            isCreatingNew && isCopyAction -> "Crear y copiar"
                            isCreatingNew -> "Crear y mover"
                            isCopyAction -> "Copiar aquí"
                            else -> "Mover aquí"
                        }
                        Text(confirmLabel)
                    }
                }
            }
        }
    }
}
