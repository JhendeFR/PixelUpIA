package com.jhendefr.pixelupia.ui.editor

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BlurCircular
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.CropLandscape
import androidx.compose.material.icons.rounded.CropPortrait
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Details
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Exposure
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SaveAs
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tonality
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jhendefr.pixelupia.domain.model.AdjustmentParam
import com.jhendefr.pixelupia.domain.model.AspectOrientation
import com.jhendefr.pixelupia.domain.model.AspectRatioPreset
import com.jhendefr.pixelupia.domain.model.EditorSaveMode
import com.jhendefr.pixelupia.domain.model.Photo
import com.jhendefr.pixelupia.domain.model.SuperResolutionOutput
import com.jhendefr.pixelupia.domain.model.TextOverlayItem
import com.jhendefr.pixelupia.ui.common.AnimatedSuperResolutionIcon
import com.jhendefr.pixelupia.ui.common.SuperResolutionCompareDialog
import com.jhendefr.pixelupia.ui.common.SuperResolutionOptionsSheet
import com.jhendefr.pixelupia.ui.common.SuperResolutionProgressDialog
import com.jhendefr.pixelupia.ui.theme.PixelUpIAMotion
import kotlin.math.abs
import kotlin.math.roundToInt

private val EDITOR_SWATCHES = listOf(
    0xFFFFFFFF.toInt(),
    0xFF000000.toInt(),
    0xFFFF5252.toInt(),
    0xFFFFAB40.toInt(),
    0xFFFFD740.toInt(),
    0xFF69F0AE.toInt(),
    0xFF40C4FF.toInt(),
    0xFF7C4DFF.toInt(),
    0xFFFF4081.toInt()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoEditorScreen(
    photo: Photo,
    viewModel: PhotoEditorViewModel,
    initialTool: EditorTool = EditorTool.ADJUSTMENTS,
    initialEnhancedOutput: SuperResolutionOutput? = null,
    onClose: () -> Unit,
    onSaved: (message: String, overwrittenOriginal: Boolean) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(photo.id, initialTool, initialEnhancedOutput) {
        viewModel.loadPhoto(photo, initialTool, initialEnhancedOutput)
    }

    val writePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.onWritePermissionGranted()
        } else {
            viewModel.onWritePermissionDenied()
        }
    }

    LaunchedEffect(uiState.pendingWriteIntentSender) {
        uiState.pendingWriteIntentSender?.let { sender ->
            writePermissionLauncher.launch(IntentSenderRequest.Builder(sender).build())
        }
    }

    LaunchedEffect(uiState.saveCompletedMessage) {
        val msg = uiState.saveCompletedMessage ?: return@LaunchedEffect
        onSaved(msg, uiState.overwrittenOriginal)
    }

    LaunchedEffect(uiState.userMessage) {
        uiState.userMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearUserMessage()
        }
    }

    val handleRequestClose = {
        if (uiState.hasUnsavedChanges) {
            viewModel.toggleDiscardDialog(true)
        } else {
            onClose()
        }
    }

    BackHandler(enabled = true) {
        handleRequestClose()
    }

    if (uiState.showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.toggleDiscardDialog(false) },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = "¿Descartar cambios?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(
                    text = "Tienes ediciones sin guardar en esta fotografía. Si sales ahora se perderán.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.toggleDiscardDialog(false)
                        onClose()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Descartar")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.toggleDiscardDialog(false) }) {
                    Text("Seguir editando")
                }
            }
        )
    }

    if (uiState.showSaveSheet) {
        SaveOptionsBottomSheet(
            onSaveCopy = { viewModel.save(EditorSaveMode.SAVE_AS_COPY) },
            onOverwriteOriginal = { viewModel.save(EditorSaveMode.OVERWRITE_ORIGINAL) },
            onDismiss = { viewModel.toggleSaveSheet(false) }
        )
    }

    // Hoja contextual de Super-Resolucion (Estandar vs Maxima calidad)
    val activeSrPlan = uiState.srPlan
    if (uiState.showSrOptionsSheet && activeSrPlan != null) {
        SuperResolutionOptionsSheet(
            plan = activeSrPlan,
            isFromCrop = !uiState.liveState.geometry.cropRect.isFull,
            onRunModel = { model, strategy -> viewModel.runSuperResolution(model, strategy) },
            onCropDetailInEditor = null,
            onDismiss = { viewModel.dismissSuperResolutionOptions() }
        )
    }

    // Dialogo de progreso determinista mientras se ejecuta Real-ESRGAN
    if (uiState.isRunningSuperResolution) {
        SuperResolutionProgressDialog(
            model = uiState.activeSrModel,
            progress = uiState.srProgress,
            onCancel = { viewModel.cancelSuperResolution() }
        )
    }

    // Comparador rapido Antes / Despues tras inferencia de Super-Resolucion
    val compareOutput = uiState.pendingSrCompareOutput
    if (compareOutput != null) {
        SuperResolutionCompareDialog(
            output = compareOutput,
            primaryActionLabel = "Aplicar al editor",
            onPrimaryAction = { viewModel.applyPendingSuperResolution() },
            onDismiss = { viewModel.dismissPendingSuperResolution() }
        )
    }

    val textDraft = uiState.editingTextDraft
    if (uiState.showTextDialog && textDraft != null) {
        TextOverlayEditorDialog(
            initialDraft = textDraft,
            onSave = { viewModel.saveTextOverlay(it) },
            onDismiss = { viewModel.dismissTextDialog() }
        )
    }

    Scaffold(
        containerColor = Color(0xFF0E0E12),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = handleRequestClose,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cerrar editor"
                        )
                    }

                    // Acceso discreto a Super-Resolucion fuera de Geometria (sin tapar la foto ni las herramientas)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = uiState.shouldShowCropSrBanner && uiState.activeTool != EditorTool.GEOMETRY,
                        enter = fadeIn(PixelUpIAMotion.effectsFloatSpring),
                        exit = fadeOut(PixelUpIAMotion.effectsFloatSpring)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier
                                .padding(start = 2.dp)
                                .clip(CircleShape)
                                .semantics {
                                    contentDescription = "Mejorar detalles con IA"
                                }
                                .clickable(role = Role.Button) {
                                    viewModel.openSuperResolutionOptions()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AnimatedSuperResolutionIcon(sizeDp = 16)
                                Text(
                                    text = "IA",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    IconButton(
                        onClick = { viewModel.undo() },
                        enabled = uiState.canUndo && !uiState.isSaving,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = "Deshacer"
                        )
                    }

                    IconButton(
                        onClick = { viewModel.redo() },
                        enabled = uiState.canRedo && !uiState.isSaving,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Redo,
                            contentDescription = "Rehacer"
                        )
                    }

                    // Boton "Mantener presionado para ver original"
                    Surface(
                        shape = CircleShape,
                        color = if (uiState.isComparingOriginal) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            Color.Transparent
                        },
                        contentColor = if (uiState.isComparingOriginal) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else if (uiState.hasUnsavedChanges) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .semantics {
                                contentDescription = "Mantén presionado para comparar con la foto original"
                            }
                            .pointerInput(uiState.hasUnsavedChanges) {
                                if (!uiState.hasUnsavedChanges) return@pointerInput
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.setComparingOriginal(true)
                                    waitForUpOrCancellation()
                                    viewModel.setComparingOriginal(false)
                                }
                            }
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Compare,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    Button(
                        onClick = { viewModel.toggleSaveSheet(true) },
                        enabled = uiState.hasUnsavedChanges && !uiState.isSaving,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Text(
                            text = "Guardar",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Area principal de lienzo
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val bmp = if (uiState.isComparingOriginal) {
                    uiState.originalPreviewBitmap ?: uiState.previewBitmap
                } else {
                    uiState.previewBitmap
                }
                if (uiState.isLoadingImage || bmp == null) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                } else {
                    EditorPreviewCanvas(
                        bitmap = bmp,
                        editState = uiState.displayedState,
                        activeTool = uiState.activeTool,
                        isComparingOriginal = uiState.isComparingOriginal,
                        brushColorArgb = uiState.brushColorArgb,
                        brushWidthFraction = uiState.brushWidthFraction,
                        selectedTextId = uiState.selectedTextId,
                        onCropChangeLive = viewModel::updateCropLive,
                        onCropCommit = viewModel::commitLiveState,
                        onStrokeFinished = viewModel::addStroke,
                        onSelectText = viewModel::selectTextOverlay,
                        onEditTextDoubleTap = viewModel::openEditTextDialog,
                        onTransformTextLive = viewModel::transformTextLive,
                        onTransformTextCommit = viewModel::commitLiveState
                    )
                }

                // Disparador contextual compacto en Geometria al recortar (<= 1080 px), sin emojis
                androidx.compose.animation.AnimatedVisibility(
                    visible = uiState.shouldShowCropSrBanner && uiState.activeTool == EditorTool.GEOMETRY,
                    enter = fadeIn(PixelUpIAMotion.effectsFloatSpring) +
                        slideInVertically(PixelUpIAMotion.spatialIntOffsetSpring) { it / 2 },
                    exit = fadeOut(PixelUpIAMotion.effectsFloatSpring) +
                        slideOutVertically(PixelUpIAMotion.spatialIntOffsetSpring) { it / 2 },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp, start = 16.dp, end = 16.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(role = Role.Button) {
                                viewModel.openSuperResolutionOptions()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AnimatedSuperResolutionIcon(sizeDp = 18)
                            Text(
                                text = "Mejorar detalles con IA",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (uiState.isSaving) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.95f),
                        shadowElevation = 8.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                            Text(
                                text = "Guardando edición...",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Panel inferior Material 3 de controles de herramienta + navegacion de herramientas
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                tonalElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    AnimatedContent(
                        targetState = uiState.activeTool,
                        transitionSpec = {
                            fadeIn(PixelUpIAMotion.effectsFloatSpring) togetherWith
                                fadeOut(PixelUpIAMotion.effectsFloatSpring)
                        },
                        label = "EditorToolPanel"
                    ) { tool ->
                        when (tool) {
                            EditorTool.GEOMETRY -> GeometryControlPanel(
                                uiState = uiState,
                                onSelectAspect = viewModel::setAspectRatioPreset,
                                onStraightenLive = viewModel::updateStraightenLive,
                                onCommit = viewModel::commitLiveState,
                                onRotate90 = viewModel::rotate90Right,
                                onFlipH = viewModel::toggleFlipHorizontal,
                                onFlipV = viewModel::toggleFlipVertical,
                                onPerspectiveLive = viewModel::updatePerspectiveLive,
                                onResetGeometry = viewModel::resetGeometry
                            )

                            EditorTool.ADJUSTMENTS -> AdjustmentsControlPanel(
                                uiState = uiState,
                                onSelectParam = viewModel::selectAdjustment,
                                onValueLive = viewModel::updateAdjustmentLive,
                                onCommit = viewModel::commitLiveState,
                                onResetParam = viewModel::resetCurrentAdjustment
                            )

                            EditorTool.DRAW -> DrawingControlPanel(
                                uiState = uiState,
                                onColorSelected = viewModel::setBrushColor,
                                onWidthChanged = viewModel::setBrushWidth,
                                onClearStrokes = viewModel::clearAllStrokes
                            )

                            EditorTool.TEXT -> TextControlPanel(
                                uiState = uiState,
                                onAddNewText = viewModel::openNewTextDialog,
                                onEditSelectedText = {
                                    val selected = uiState.liveState.texts.firstOrNull { it.id == uiState.selectedTextId }
                                    if (selected != null) viewModel.openEditTextDialog(selected)
                                },
                                onDeleteSelectedText = {
                                    uiState.selectedTextId?.let { viewModel.deleteTextOverlay(it) }
                                },
                                onUpdateStyle = viewModel::updateSelectedTextStyle,
                                onUpdateScaleRotationLive = viewModel::updateSelectedTextScaleRotationLive,
                                onCommit = viewModel::commitLiveState
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    // Selector de categorias de herramientas (M3 Navigation Bar compacto)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EditorToolTab(
                            icon = Icons.Rounded.Crop,
                            label = EditorTool.GEOMETRY.label,
                            isSelected = uiState.activeTool == EditorTool.GEOMETRY,
                            onClick = { viewModel.selectTool(EditorTool.GEOMETRY) }
                        )
                        EditorToolTab(
                            icon = Icons.Rounded.Tune,
                            label = EditorTool.ADJUSTMENTS.label,
                            isSelected = uiState.activeTool == EditorTool.ADJUSTMENTS,
                            onClick = { viewModel.selectTool(EditorTool.ADJUSTMENTS) }
                        )
                        EditorToolTab(
                            icon = Icons.Rounded.Brush,
                            label = EditorTool.DRAW.label,
                            isSelected = uiState.activeTool == EditorTool.DRAW,
                            onClick = { viewModel.selectTool(EditorTool.DRAW) }
                        )
                        EditorToolTab(
                            icon = Icons.Rounded.TextFields,
                            label = EditorTool.TEXT.label,
                            isSelected = uiState.activeTool == EditorTool.TEXT,
                            onClick = { viewModel.selectTool(EditorTool.TEXT) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GeometryControlPanel(
    uiState: PhotoEditorUiState,
    onSelectAspect: (AspectRatioPreset) -> Unit,
    onStraightenLive: (Float) -> Unit,
    onCommit: () -> Unit,
    onRotate90: () -> Unit,
    onFlipH: () -> Unit,
    onFlipV: () -> Unit,
    onPerspectiveLive: (Float?, Float?) -> Unit,
    onResetGeometry: () -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) } // 0: Recorte y rotacion, 1: Perspectiva
    val geom = uiState.liveState.geometry

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = subTab == 0,
                    onClick = { subTab = 0 },
                    label = { Text("Recorte", maxLines = 1, softWrap = false) }
                )
                FilterChip(
                    selected = subTab == 1,
                    onClick = { subTab = 1 },
                    label = { Text("Perspectiva", maxLines = 1, softWrap = false) }
                )
            }
            if (!geom.isIdentity) {
                TextButton(
                    onClick = onResetGeometry,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "Reiniciar",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        if (subTab == 0) {
            // Regla angular fluida para enderezar (-45 deg .. +45 deg)
            StraightenAngularRuler(
                degrees = geom.straightenDegrees,
                onDegreesChange = onStraightenLive,
                onCommit = onCommit
            )

            // Fila 1: Acciones rapidas de rotacion 90 deg y espejos
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onRotate90,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Rotar 90°", maxLines = 1, softWrap = false)
                }
                FilterChip(
                    selected = geom.flipHorizontal,
                    onClick = onFlipH,
                    leadingIcon = { Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text("Espejo H", maxLines = 1, softWrap = false) }
                )
                FilterChip(
                    selected = geom.flipVertical,
                    onClick = onFlipV,
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Flip,
                            contentDescription = null,
                            modifier = Modifier
                                .size(18.dp)
                                .rotate(90f)
                        )
                    },
                    label = { Text("Espejo V", maxLines = 1, softWrap = false) }
                )
            }

            // Fila 2: Relaciones de aspecto predefinidas (Libre, Original, 1:1, Verticales y Horizontales)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(AspectRatioPreset.entries, key = { it.name }) { preset ->
                    val presetIcon = when {
                        preset == AspectRatioPreset.FREE -> Icons.Rounded.CropFree
                        preset == AspectRatioPreset.SQUARE -> Icons.Rounded.CropSquare
                        preset.orientation == AspectOrientation.PORTRAIT -> Icons.Rounded.CropPortrait
                        preset.orientation == AspectOrientation.LANDSCAPE -> Icons.Rounded.CropLandscape
                        else -> Icons.Rounded.Crop
                    }
                    FilterChip(
                        selected = geom.aspectPreset == preset,
                        onClick = { onSelectAspect(preset) },
                        leadingIcon = {
                            Icon(
                                imageVector = presetIcon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = preset.label,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    )
                }
            }
        } else {
            // Correccion de perspectiva vertical y horizontal
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Perspectiva vertical",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${(geom.perspectiveVertical * 100).roundToInt()}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = geom.perspectiveVertical,
                    onValueChange = { onPerspectiveLive(it, null) },
                    onValueChangeFinished = onCommit,
                    valueRange = -1f..1f
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Perspectiva horizontal",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${(geom.perspectiveHorizontal * 100).roundToInt()}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = geom.perspectiveHorizontal,
                    onValueChange = { onPerspectiveLive(null, it) },
                    onValueChangeFinished = onCommit,
                    valueRange = -1f..1f
                )
            }
        }
    }
}

@Composable
private fun StraightenAngularRuler(
    degrees: Float,
    onDegreesChange: (Float) -> Unit,
    onCommit: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val tickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    val majorTickColor = MaterialTheme.colorScheme.onSurface
    val haptic = LocalHapticFeedback.current

    val latestDegrees by rememberUpdatedState(degrees)
    val latestOnChange by rememberUpdatedState(onDegreesChange)
    val latestOnCommit by rememberUpdatedState(onCommit)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = String.format(java.util.Locale.US, "%+.1f°", degrees),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (abs(degrees) > 0.1f) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (abs(degrees) > 0.1f) {
                Text(
                    text = "· Tocar para 0°",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            onDegreesChange(0f)
                            onCommit()
                        }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .pointerInput(Unit) {
                    var dragDegrees = 0f
                    var lastHapticStep = 0
                    detectHorizontalDragGestures(
                        onDragStart = {
                            dragDegrees = latestDegrees
                            lastHapticStep = (dragDegrees / 5f).roundToInt()
                        },
                        onDragEnd = { latestOnCommit() },
                        onDragCancel = { latestOnCommit() },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val degreesPerPx = 44f / size.width.coerceAtLeast(1)
                            dragDegrees = (dragDegrees - dragAmount * degreesPerPx).coerceIn(-45f, 45f)
                            val snapped = if (abs(dragDegrees) < 0.35f) 0f else dragDegrees
                            val step = (snapped / 5f).roundToInt()
                            if (step != lastHapticStep) {
                                lastHapticStep = step
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            latestOnChange(snapped)
                        }
                    )
                }
        ) {
            val centerX = size.width / 2f
            val pxPerDegree = size.width / 44f
            for (deg in -45..45) {
                val x = centerX + (deg - degrees) * pxPerDegree
                if (x < 8f || x > size.width - 8f) continue
                val isMajor = deg % 15 == 0
                val isMid = deg % 5 == 0
                val h = when {
                    isMajor -> size.height * 0.58f
                    isMid -> size.height * 0.40f
                    else -> size.height * 0.24f
                }
                val top = (size.height - h) / 2f
                drawLine(
                    color = if (isMajor) majorTickColor else tickColor,
                    start = Offset(x, top),
                    end = Offset(x, top + h),
                    strokeWidth = if (isMajor) 2.2.dp.toPx() else 1.2.dp.toPx()
                )
            }
            // Aguja central fija
            drawLine(
                color = primaryColor,
                start = Offset(centerX, 3.dp.toPx()),
                end = Offset(centerX, size.height - 3.dp.toPx()),
                strokeWidth = 3.dp.toPx()
            )
        }
    }
}

@Composable
private fun AdjustmentsControlPanel(
    uiState: PhotoEditorUiState,
    onSelectParam: (AdjustmentParam) -> Unit,
    onValueLive: (AdjustmentParam, Float) -> Unit,
    onCommit: () -> Unit,
    onResetParam: () -> Unit
) {
    val activeParam = uiState.selectedAdjustment
    val activeValue = uiState.liveState.adjustments.valueOf(activeParam)
    val displayInt = (activeValue * 100f).roundToInt()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = activeParam.label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (displayInt != 0) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerHighest
                ) {
                    Text(
                        text = if (displayInt > 0) "+$displayInt" else "$displayInt",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (displayInt != 0) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
                if (displayInt != 0) {
                    Text(
                        text = "Reiniciar",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onResetParam)
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
        }

        Slider(
            value = activeValue,
            onValueChange = { onValueLive(activeParam, it) },
            onValueChangeFinished = onCommit,
            valueRange = activeParam.min..activeParam.max,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(AdjustmentParam.entries, key = { it.name }) { param ->
                val isSelected = param == activeParam
                val paramVal = uiState.liveState.adjustments.valueOf(param)
                val isModified = abs(paramVal) >= 0.01f

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.surfaceContainer,
                    border = if (isSelected) {
                        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                    } else null,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectParam(param) }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box {
                            Icon(
                                imageVector = adjustmentIconFor(param),
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            if (isModified) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                        }
                        Text(
                            text = param.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawingControlPanel(
    uiState: PhotoEditorUiState,
    onColorSelected: (Int) -> Unit,
    onWidthChanged: (Float) -> Unit,
    onClearStrokes: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Grosor",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = uiState.brushWidthFraction,
                    onValueChange = onWidthChanged,
                    valueRange = 0.004f..0.036f,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size((10f + uiState.brushWidthFraction * 520f).dp)
                        .clip(CircleShape)
                        .background(Color(uiState.brushColorArgb))
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                )
            }
            if (uiState.liveState.strokes.isNotEmpty()) {
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(onClick = onClearStrokes) {
                    Text("Limpiar")
                }
            }
        }

        ColorSwatchRow(
            selectedColorArgb = uiState.brushColorArgb,
            includeNoneOption = false,
            onColorSelected = { color -> color?.let(onColorSelected) }
        )
    }
}

@Composable
private fun TextControlPanel(
    uiState: PhotoEditorUiState,
    onAddNewText: () -> Unit,
    onEditSelectedText: () -> Unit,
    onDeleteSelectedText: () -> Unit,
    onUpdateStyle: (
        textColorArgb: Int?,
        strokeColorArgb: Int?,
        clearStroke: Boolean,
        backgroundColorArgb: Int?,
        clearBackground: Boolean
    ) -> Unit,
    onUpdateScaleRotationLive: (scale: Float?, rotationDegrees: Float?) -> Unit,
    onCommit: () -> Unit
) {
    val selectedText = uiState.liveState.texts.firstOrNull { it.id == uiState.selectedTextId }
    var styleTarget by remember { mutableIntStateOf(0) } // 0: Color, 1: Borde, 2: Fondo, 3: Escala y rotacion

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = onAddNewText,
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Añadir texto", maxLines = 1, softWrap = false)
            }

            if (selectedText != null) {
                OutlinedButton(
                    onClick = onEditSelectedText,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Editar", maxLines = 1, softWrap = false)
                }
                IconButton(onClick = onDeleteSelectedText) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Eliminar texto",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            } else {
                Text(
                    text = "Toca o arrastra el texto sobre la foto",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (selectedText != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = styleTarget == 0,
                    onClick = { styleTarget = 0 },
                    label = { Text("Color", maxLines = 1, softWrap = false) }
                )
                FilterChip(
                    selected = styleTarget == 1,
                    onClick = { styleTarget = 1 },
                    label = { Text("Borde", maxLines = 1, softWrap = false) }
                )
                FilterChip(
                    selected = styleTarget == 2,
                    onClick = { styleTarget = 2 },
                    label = { Text("Fondo", maxLines = 1, softWrap = false) }
                )
                FilterChip(
                    selected = styleTarget == 3,
                    onClick = { styleTarget = 3 },
                    label = { Text("Escala y rotación", maxLines = 1, softWrap = false) }
                )
            }

            if (styleTarget == 3) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Escala",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${(selectedText.scale * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = selectedText.scale,
                        onValueChange = { onUpdateScaleRotationLive(it, null) },
                        onValueChangeFinished = onCommit,
                        valueRange = 0.45f..3.0f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Rotación",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${selectedText.rotationDegrees.roundToInt()}°",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (abs(selectedText.rotationDegrees) > 0.5f) {
                                Text(
                                    text = "0°",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            onUpdateScaleRotationLive(null, 0f)
                                            onCommit()
                                        }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Slider(
                        value = selectedText.rotationDegrees,
                        onValueChange = { deg ->
                            val snapped = if (abs(deg) < 2.5f) 0f else deg
                            onUpdateScaleRotationLive(null, snapped)
                        },
                        onValueChangeFinished = onCommit,
                        valueRange = -180f..180f
                    )
                }
            } else {
                val activeSwatch = when (styleTarget) {
                    0 -> selectedText.textColorArgb
                    1 -> selectedText.strokeColorArgb
                    else -> selectedText.backgroundColorArgb
                }

                ColorSwatchRow(
                    selectedColorArgb = activeSwatch,
                    includeNoneOption = styleTarget != 0,
                    onColorSelected = { chosen ->
                        when (styleTarget) {
                            0 -> onUpdateStyle(chosen, null, false, null, false)
                            1 -> onUpdateStyle(null, chosen, chosen == null, null, false)
                            else -> onUpdateStyle(null, null, false, chosen, chosen == null)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun ColorSwatchRow(
    selectedColorArgb: Int?,
    includeNoneOption: Boolean,
    onColorSelected: (Int?) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (includeNoneOption) {
            item(key = "none") {
                val isSelected = selectedColorArgb == null
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = CircleShape
                        )
                        .clickable { onColorSelected(null) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Sin color",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        items(EDITOR_SWATCHES, key = { it }) { colorArgb ->
            val isSelected = selectedColorArgb == colorArgb
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(colorArgb))
                    .border(
                        width = if (isSelected) 3.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape
                    )
                    .clickable { onColorSelected(colorArgb) },
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    val checkTint = if (colorArgb == 0xFFFFFFFF.toInt() || colorArgb == 0xFFFFD740.toInt() || colorArgb == 0xFF69F0AE.toInt()) {
                        Color.Black
                    } else {
                        Color.White
                    }
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Seleccionado",
                        tint = checkTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorToolTab(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
        contentColor = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Tab, onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun TextOverlayEditorDialog(
    initialDraft: TextOverlayItem,
    onSave: (TextOverlayItem) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember(initialDraft) { mutableStateOf(initialDraft.text) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = if (initialDraft.id == 0L) "Insertar texto" else "Editar texto",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Texto") },
                placeholder = { Text("Escribe aquí...") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(initialDraft.copy(text = text)) },
                enabled = text.isNotBlank()
            ) {
                Text("Aceptar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SaveOptionsBottomSheet(
    onSaveCopy: () -> Unit,
    onOverwriteOriginal: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 20.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                Text(
                    text = "Guardar edición",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Elige cómo quieres guardar los cambios en tu galería",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            ListItem(
                headlineContent = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Guardar como copia", fontWeight = FontWeight.SemiBold)
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ) {
                            Text(
                                text = "Por defecto",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                },
                supportingContent = {
                    Text("Crea una nueva foto conservando la original y los metadatos EXIF básicos.")
                },
                leadingContent = {
                    Icon(
                        imageVector = Icons.Rounded.SaveAs,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.clickable(onClick = onSaveCopy)
            )

            ListItem(
                headlineContent = {
                    Text("Sobrescribir original", fontWeight = FontWeight.Medium)
                },
                supportingContent = {
                    Text("Reemplaza el archivo original en el dispositivo (solicitará permiso del sistema).")
                },
                leadingContent = {
                    Icon(
                        imageVector = Icons.Rounded.Save,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.clickable(onClick = onOverwriteOriginal)
            )
        }
    }
}

private fun adjustmentIconFor(param: AdjustmentParam): ImageVector = when (param) {
    AdjustmentParam.BRIGHTNESS -> Icons.Rounded.Brightness6
    AdjustmentParam.CONTRAST -> Icons.Rounded.Contrast
    AdjustmentParam.WHITE_POINT -> Icons.Rounded.WbSunny
    AdjustmentParam.HIGHLIGHTS -> Icons.Rounded.Exposure
    AdjustmentParam.SHADOWS -> Icons.Rounded.Tonality
    AdjustmentParam.BLACK_POINT -> Icons.Rounded.Gradient
    AdjustmentParam.HUE -> Icons.Rounded.ColorLens
    AdjustmentParam.SATURATION -> Icons.Rounded.Palette
    AdjustmentParam.WARMTH -> Icons.Rounded.WbTwilight
    AdjustmentParam.VIGNETTE -> Icons.Rounded.BlurCircular
    AdjustmentParam.SHARPEN -> Icons.Rounded.Details
}
