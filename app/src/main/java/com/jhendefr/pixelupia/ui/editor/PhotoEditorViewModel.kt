package com.jhendefr.pixelupia.ui.editor

import android.content.Context
import android.content.IntentSender
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.ExifInterface
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jhendefr.pixelupia.data.ml.ImageUtils
import com.jhendefr.pixelupia.domain.model.AdjustmentParam
import com.jhendefr.pixelupia.domain.model.AspectRatioPreset
import com.jhendefr.pixelupia.domain.model.CropRectNormalized
import com.jhendefr.pixelupia.domain.model.DrawingStroke
import com.jhendefr.pixelupia.domain.model.EditHistoryStack
import com.jhendefr.pixelupia.domain.model.EditState
import com.jhendefr.pixelupia.domain.model.EditorSaveMode
import com.jhendefr.pixelupia.domain.model.EditorSaveResult
import com.jhendefr.pixelupia.domain.model.GeometryEdit
import com.jhendefr.pixelupia.domain.model.Photo
import com.jhendefr.pixelupia.domain.model.SuperResolutionModel
import com.jhendefr.pixelupia.domain.model.SuperResolutionOutput
import com.jhendefr.pixelupia.domain.model.SuperResolutionPlan
import com.jhendefr.pixelupia.domain.model.SuperResolutionProgress
import com.jhendefr.pixelupia.domain.model.SuperResolutionStrategy
import com.jhendefr.pixelupia.domain.model.TextOverlayItem
import com.jhendefr.pixelupia.domain.usecase.RunSuperResolutionUseCase
import com.jhendefr.pixelupia.domain.usecase.SaveEditedPhotoUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

enum class EditorTool(val label: String) {
    GEOMETRY("Geometría"),
    ADJUSTMENTS("Ajustes"),
    DRAW("Dibujar"),
    TEXT("Texto")
}

data class PhotoEditorUiState(
    val sourcePhoto: Photo? = null,
    val originalPreviewBitmap: Bitmap? = null,
    val previewBitmap: Bitmap? = null,
    val originalWidthPx: Int = 0,
    val originalHeightPx: Int = 0,
    val isLoadingImage: Boolean = true,
    val history: EditHistoryStack = EditHistoryStack(),
    val liveState: EditState = EditState(),
    val isComparingOriginal: Boolean = false,
    val activeTool: EditorTool = EditorTool.ADJUSTMENTS,
    val selectedAdjustment: AdjustmentParam = AdjustmentParam.BRIGHTNESS,
    val brushColorArgb: Int = 0xFFFF5252.toInt(),
    val brushWidthFraction: Float = 0.012f,
    val selectedTextId: Long? = null,
    val showTextDialog: Boolean = false,
    val editingTextDraft: TextOverlayItem? = null,
    val showSaveSheet: Boolean = false,
    val showDiscardDialog: Boolean = false,
    val isSaving: Boolean = false,
    val pendingWriteIntentSender: IntentSender? = null,
    val pendingSaveMode: EditorSaveMode = EditorSaveMode.SAVE_AS_COPY,
    // Super-Resolucion contextual en el editor
    val showSrOptionsSheet: Boolean = false,
    val srPlan: SuperResolutionPlan? = null,
    val isRunningSuperResolution: Boolean = false,
    val activeSrModel: SuperResolutionModel = SuperResolutionModel.GENERAL_X4V3,
    val srProgress: SuperResolutionProgress = SuperResolutionProgress(0, 1, ""),
    val pendingSrCompareOutput: SuperResolutionOutput? = null,
    val userMessage: String? = null,
    val saveCompletedMessage: String? = null,
    val overwrittenOriginal: Boolean = false
) {
    val displayedState: EditState
        get() = if (isComparingOriginal) EditState() else liveState

    val activeBaseWidthPx: Int
        get() = if (liveState.hasEnhancedBase && liveState.enhancedBaseWidth > 0) {
            liveState.enhancedBaseWidth
        } else {
            originalWidthPx.takeIf { it > 0 } ?: (previewBitmap?.width ?: 0)
        }

    val activeBaseHeightPx: Int
        get() = if (liveState.hasEnhancedBase && liveState.enhancedBaseHeight > 0) {
            liveState.enhancedBaseHeight
        } else {
            originalHeightPx.takeIf { it > 0 } ?: (previewBitmap?.height ?: 0)
        }

    /** Dimensiones reales estimadas del recorte actual en pixeles de la imagen base. */
    val croppedDimensionsPx: Pair<Int, Int>
        get() {
            val rotatedOdd = liveState.geometry.rotation90Steps % 2 != 0
            val baseW = if (rotatedOdd) activeBaseHeightPx else activeBaseWidthPx
            val baseH = if (rotatedOdd) activeBaseWidthPx else activeBaseHeightPx
            val crop = liveState.geometry.cropRect.clamped()
            val cw = (baseW * crop.width).roundToInt().coerceAtLeast(1)
            val ch = (baseH * crop.height).roundToInt().coerceAtLeast(1)
            return cw to ch
        }

    /**
     * Disparador contextual al recortar: aparece cuando existe un recorte activo cuyo lado mayor
     * queda por debajo de 1080 px (o al confirmar un recorte de baja resolucion).
     */
    val shouldShowCropSrBanner: Boolean
        get() {
            if (isComparingOriginal || isLoadingImage || isRunningSuperResolution) return false
            val crop = liveState.geometry.cropRect.clamped()
            if (crop.isFull) return false
            val (cw, ch) = croppedDimensionsPx
            return max(cw, ch) <= SuperResolutionPlan.CROP_TRIGGER_LONG_EDGE_PX
        }

    val canUndo: Boolean get() = history.canUndo
    val canRedo: Boolean get() = history.canRedo
    val hasUnsavedChanges: Boolean get() = liveState.hasChanges
}

class PhotoEditorViewModel(
    private val context: Context,
    private val saveEditedPhotoUseCase: SaveEditedPhotoUseCase,
    private val runSuperResolutionUseCase: RunSuperResolutionUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(PhotoEditorUiState())
    val uiState: StateFlow<PhotoEditorUiState> = _uiState.asStateFlow()

    private var nextElementId = 1L
    private var srJob: Job? = null
    private val previewCacheByPath = HashMap<String, Bitmap>()

    fun loadPhoto(
        photo: Photo,
        initialTool: EditorTool = EditorTool.ADJUSTMENTS,
        initialEnhancedOutput: SuperResolutionOutput? = null
    ) {
        val currentLoadedId = _uiState.value.sourcePhoto?.id
        if (currentLoadedId == photo.id && _uiState.value.previewBitmap != null && initialEnhancedOutput == null) {
            return
        }

        clearPreviewCache()
        _uiState.value = PhotoEditorUiState(
            sourcePhoto = photo,
            activeTool = initialTool,
            isLoadingImage = true
        )

        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                val (trueW, trueH) = readTrueImageDimensions(photo)
                val origPreview = ImageUtils.loadCorrectlyOrientedBitmap(context, photo.uri, maxDimension = 1600)
                val enhancedPreview = initialEnhancedOutput?.let {
                    decodePreviewFromPath(it.enhancedCachePath, maxDimension = 1600)
                }
                Triple(Pair(trueW, trueH), origPreview, enhancedPreview)
            }

            val (dims, origPreview, enhancedPreview) = loaded
            if (initialEnhancedOutput != null && enhancedPreview != null) {
                previewCacheByPath[initialEnhancedOutput.enhancedCachePath] = enhancedPreview
                val enhancedState = EditState(
                    enhancedBasePath = initialEnhancedOutput.enhancedCachePath,
                    enhancedBaseWidth = initialEnhancedOutput.outputWidth,
                    enhancedBaseHeight = initialEnhancedOutput.outputHeight
                )
                val history = EditHistoryStack().push(enhancedState)
                _uiState.update {
                    it.copy(
                        originalPreviewBitmap = origPreview,
                        previewBitmap = enhancedPreview,
                        originalWidthPx = dims.first,
                        originalHeightPx = dims.second,
                        history = history,
                        liveState = enhancedState,
                        isLoadingImage = false
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        originalPreviewBitmap = origPreview,
                        previewBitmap = origPreview,
                        originalWidthPx = dims.first,
                        originalHeightPx = dims.second,
                        isLoadingImage = false,
                        userMessage = if (origPreview == null) "No se pudo cargar la foto para editar" else null
                    )
                }
            }
        }
    }

    fun selectTool(tool: EditorTool) {
        _uiState.update { it.copy(activeTool = tool) }
    }

    fun selectAdjustment(param: AdjustmentParam) {
        _uiState.update { it.copy(selectedAdjustment = param) }
    }

    fun setComparingOriginal(comparing: Boolean) {
        _uiState.update { it.copy(isComparingOriginal = comparing) }
    }

    fun undo() {
        val currentState = _uiState.value
        val updated = currentState.history.undo()
        val nextLive = updated.current
        _uiState.update { state ->
            state.copy(
                history = updated,
                liveState = nextLive,
                selectedTextId = state.selectedTextId?.takeIf { id ->
                    nextLive.texts.any { it.id == id }
                }
            )
        }
        syncPreviewBitmapForBase(nextLive.enhancedBasePath)
    }

    fun redo() {
        val currentState = _uiState.value
        val updated = currentState.history.redo()
        val nextLive = updated.current
        _uiState.update { state ->
            state.copy(
                history = updated,
                liveState = nextLive
            )
        }
        syncPreviewBitmapForBase(nextLive.enhancedBasePath)
    }

    private fun syncPreviewBitmapForBase(enhancedPath: String?) {
        if (enhancedPath.isNullOrBlank()) {
            _uiState.update { it.copy(previewBitmap = it.originalPreviewBitmap) }
            return
        }
        val cached = previewCacheByPath[enhancedPath]
        if (cached != null && !cached.isRecycled) {
            _uiState.update { it.copy(previewBitmap = cached) }
            return
        }
        viewModelScope.launch {
            val decoded = withContext(Dispatchers.IO) {
                decodePreviewFromPath(enhancedPath, maxDimension = 1600)
            }
            if (decoded != null) {
                previewCacheByPath[enhancedPath] = decoded
                _uiState.update { state ->
                    if (state.liveState.enhancedBasePath == enhancedPath) {
                        state.copy(previewBitmap = decoded)
                    } else state
                }
            }
        }
    }

    // --- Super-Resolucion contextual en el editor ---
    fun openSuperResolutionOptions() {
        val (cw, ch) = _uiState.value.croppedDimensionsPx
        val plan = SuperResolutionPlan.create(cw, ch)
        _uiState.update {
            it.copy(
                showSrOptionsSheet = true,
                srPlan = plan
            )
        }
    }

    fun dismissSuperResolutionOptions() {
        _uiState.update { it.copy(showSrOptionsSheet = false) }
    }

    fun runSuperResolution(model: SuperResolutionModel, strategy: SuperResolutionStrategy) {
        val state = _uiState.value
        val photo = state.sourcePhoto ?: return
        srJob?.cancel()
        _uiState.update {
            it.copy(
                showSrOptionsSheet = false,
                isRunningSuperResolution = true,
                activeSrModel = model,
                srProgress = SuperResolutionProgress(0, 1, "Iniciando ${model.shortLabel}...")
            )
        }

        srJob = viewModelScope.launch {
            try {
                val result = runSuperResolutionUseCase(
                    sourceUri = photo.uri,
                    existingBasePath = state.liveState.enhancedBasePath,
                    geometry = state.liveState.geometry,
                    model = model,
                    strategy = strategy,
                    onProgress = { progress ->
                        _uiState.update { it.copy(srProgress = progress) }
                    }
                )
                result.onSuccess { output ->
                    _uiState.update {
                        it.copy(
                            isRunningSuperResolution = false,
                            pendingSrCompareOutput = output
                        )
                    }
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isRunningSuperResolution = false,
                            userMessage = err.message ?: "Error al ejecutar Super-Resolución"
                        )
                    }
                }
            } catch (_: CancellationException) {
                _uiState.update {
                    it.copy(
                        isRunningSuperResolution = false,
                        userMessage = "Super-Resolución cancelada"
                    )
                }
            }
        }
    }

    fun cancelSuperResolution() {
        srJob?.cancel()
        srJob = null
        _uiState.update { it.copy(isRunningSuperResolution = false) }
    }

    fun applyPendingSuperResolution() {
        val output = _uiState.value.pendingSrCompareOutput ?: return
        viewModelScope.launch {
            val enhancedPreview = withContext(Dispatchers.IO) {
                decodePreviewFromPath(output.enhancedCachePath, maxDimension = 1600)
            }
            if (enhancedPreview != null) {
                previewCacheByPath[output.enhancedCachePath] = enhancedPreview
            }
            // Primero asegurar que el recorte actual este guardado en el historial para poder Deshacer
            commitLiveState()
            val current = _uiState.value.liveState
            val nextState = current.copy(
                geometry = GeometryEdit(),
                enhancedBasePath = output.enhancedCachePath,
                enhancedBaseWidth = output.outputWidth,
                enhancedBaseHeight = output.outputHeight
            )
            _uiState.update { state ->
                state.copy(
                    history = state.history.push(nextState),
                    liveState = nextState,
                    previewBitmap = enhancedPreview ?: state.previewBitmap,
                    pendingSrCompareOutput = null,
                    activeTool = EditorTool.ADJUSTMENTS,
                    userMessage = "Detalles mejorados con IA · Puedes deshacer en cualquier momento"
                )
            }
        }
    }

    fun dismissPendingSuperResolution() {
        _uiState.update { it.copy(pendingSrCompareOutput = null) }
    }

    // --- Geometria ---
    fun setAspectRatioPreset(preset: AspectRatioPreset) {
        val current = _uiState.value.liveState
        val bitmap = _uiState.value.previewBitmap
        val rotated90 = current.geometry.rotation90Steps % 2 != 0
        val imgAspect = if (bitmap != null && bitmap.width > 0 && bitmap.height > 0) {
            if (rotated90) bitmap.height.toFloat() / bitmap.width.toFloat()
            else bitmap.width.toFloat() / bitmap.height.toFloat()
        } else {
            1f
        }

        val targetRatio = when (preset) {
            AspectRatioPreset.FREE -> null
            AspectRatioPreset.ORIGINAL -> imgAspect
            else -> preset.ratio
        }

        val newCrop = if (targetRatio == null) {
            current.geometry.cropRect
        } else {
            fitCenteredCropRect(imgAspect, targetRatio)
        }

        commitNewState(
            current.copy(
                geometry = current.geometry.copy(
                    aspectPreset = preset,
                    cropRect = newCrop
                )
            )
        )
    }

    fun updateCropLive(cropRect: CropRectNormalized) {
        _uiState.update { state ->
            state.copy(
                liveState = state.liveState.copy(
                    geometry = state.liveState.geometry.copy(cropRect = cropRect.clamped())
                )
            )
        }
    }

    fun rotate90Right() {
        val current = _uiState.value.liveState
        val nextSteps = (current.geometry.rotation90Steps + 1) % 4
        commitNewState(
            current.copy(
                geometry = current.geometry.copy(rotation90Steps = nextSteps)
            )
        )
    }

    fun updateStraightenLive(degrees: Float) {
        _uiState.update { state ->
            state.copy(
                liveState = state.liveState.copy(
                    geometry = state.liveState.geometry.copy(
                        straightenDegrees = degrees.coerceIn(-45f, 45f)
                    )
                )
            )
        }
    }

    fun toggleFlipHorizontal() {
        val current = _uiState.value.liveState
        commitNewState(
            current.copy(
                geometry = current.geometry.copy(flipHorizontal = !current.geometry.flipHorizontal)
            )
        )
    }

    fun toggleFlipVertical() {
        val current = _uiState.value.liveState
        commitNewState(
            current.copy(
                geometry = current.geometry.copy(flipVertical = !current.geometry.flipVertical)
            )
        )
    }

    fun updatePerspectiveLive(vertical: Float? = null, horizontal: Float? = null) {
        _uiState.update { state ->
            val g = state.liveState.geometry
            state.copy(
                liveState = state.liveState.copy(
                    geometry = g.copy(
                        perspectiveVertical = (vertical ?: g.perspectiveVertical).coerceIn(-1f, 1f),
                        perspectiveHorizontal = (horizontal ?: g.perspectiveHorizontal).coerceIn(-1f, 1f)
                    )
                )
            )
        }
    }

    fun resetGeometry() {
        val current = _uiState.value.liveState
        commitNewState(current.copy(geometry = GeometryEdit()))
    }

    // --- Ajustes en tiempo real ---
    fun updateAdjustmentLive(param: AdjustmentParam, value: Float) {
        _uiState.update { state ->
            state.copy(
                liveState = state.liveState.copy(
                    adjustments = state.liveState.adjustments.withValue(param, value)
                )
            )
        }
    }

    fun resetCurrentAdjustment() {
        val param = _uiState.value.selectedAdjustment
        val current = _uiState.value.liveState
        commitNewState(
            current.copy(adjustments = current.adjustments.withValue(param, 0f))
        )
    }

    fun commitLiveState() {
        val state = _uiState.value
        if (state.liveState != state.history.current) {
            _uiState.update {
                it.copy(history = it.history.push(it.liveState))
            }
        }
    }

    // --- Dibujo a mano alzada ---
    fun setBrushColor(colorArgb: Int) {
        _uiState.update { it.copy(brushColorArgb = colorArgb) }
    }

    fun setBrushWidth(widthFraction: Float) {
        _uiState.update { it.copy(brushWidthFraction = widthFraction.coerceIn(0.004f, 0.036f)) }
    }

    fun addStroke(stroke: DrawingStroke) {
        if (stroke.points.isEmpty()) return
        val current = _uiState.value.liveState
        val withId = stroke.copy(id = nextElementId++)
        commitNewState(current.copy(strokes = current.strokes + withId))
    }

    fun clearAllStrokes() {
        val current = _uiState.value.liveState
        if (current.strokes.isNotEmpty()) {
            commitNewState(current.copy(strokes = emptyList()))
        }
    }

    // --- Texto movible, escalable y rotable ---
    fun openNewTextDialog() {
        _uiState.update {
            it.copy(
                showTextDialog = true,
                editingTextDraft = TextOverlayItem(
                    id = 0L,
                    text = "",
                    xFraction = 0.5f,
                    yFraction = 0.5f,
                    scale = 1f,
                    rotationDegrees = 0f,
                    textColorArgb = 0xFFFFFFFF.toInt(),
                    strokeColorArgb = 0xFF000000.toInt(),
                    backgroundColorArgb = null
                )
            )
        }
    }

    fun openEditTextDialog(item: TextOverlayItem) {
        _uiState.update {
            it.copy(
                showTextDialog = true,
                editingTextDraft = item,
                selectedTextId = item.id
            )
        }
    }

    fun dismissTextDialog() {
        _uiState.update { it.copy(showTextDialog = false, editingTextDraft = null) }
    }

    fun saveTextOverlay(draft: TextOverlayItem) {
        val cleanText = draft.text.trim()
        if (cleanText.isEmpty()) {
            dismissTextDialog()
            return
        }
        val current = _uiState.value.liveState
        val updatedTexts = if (draft.id == 0L) {
            val newItem = draft.copy(id = nextElementId++, text = cleanText)
            _uiState.update { it.copy(selectedTextId = newItem.id, showTextDialog = false, editingTextDraft = null) }
            current.texts + newItem
        } else {
            _uiState.update { it.copy(selectedTextId = draft.id, showTextDialog = false, editingTextDraft = null) }
            current.texts.map { if (it.id == draft.id) draft.copy(text = cleanText) else it }
        }
        commitNewState(current.copy(texts = updatedTexts))
    }

    fun selectTextOverlay(id: Long?) {
        _uiState.update { it.copy(selectedTextId = id) }
    }

    fun transformTextLive(id: Long, deltaXFraction: Float, deltaYFraction: Float, scaleFactor: Float) {
        _uiState.update { state ->
            val updated = state.liveState.texts.map { item ->
                if (item.id == id) {
                    item.copy(
                        xFraction = (item.xFraction + deltaXFraction).coerceIn(0.06f, 0.94f),
                        yFraction = (item.yFraction + deltaYFraction).coerceIn(0.06f, 0.94f),
                        scale = (item.scale * scaleFactor).coerceIn(0.45f, 3.5f)
                    )
                } else {
                    item
                }
            }
            state.copy(liveState = state.liveState.copy(texts = updated))
        }
    }

    fun updateSelectedTextScaleRotationLive(scale: Float? = null, rotationDegrees: Float? = null) {
        val id = _uiState.value.selectedTextId ?: return
        _uiState.update { state ->
            val updated = state.liveState.texts.map { item ->
                if (item.id == id) {
                    item.copy(
                        scale = (scale ?: item.scale).coerceIn(0.45f, 3.0f),
                        rotationDegrees = (rotationDegrees ?: item.rotationDegrees).coerceIn(-180f, 180f)
                    )
                } else item
            }
            state.copy(liveState = state.liveState.copy(texts = updated))
        }
    }

    fun updateSelectedTextStyle(
        textColorArgb: Int? = null,
        strokeColorArgb: Int? = null,
        clearStroke: Boolean = false,
        backgroundColorArgb: Int? = null,
        clearBackground: Boolean = false
    ) {
        val id = _uiState.value.selectedTextId ?: return
        val current = _uiState.value.liveState
        val updated = current.texts.map { item ->
            if (item.id == id) {
                item.copy(
                    textColorArgb = textColorArgb ?: item.textColorArgb,
                    strokeColorArgb = if (clearStroke) null else (strokeColorArgb ?: item.strokeColorArgb),
                    backgroundColorArgb = if (clearBackground) null else (backgroundColorArgb ?: item.backgroundColorArgb)
                )
            } else {
                item
            }
        }
        commitNewState(current.copy(texts = updated))
    }

    fun deleteTextOverlay(id: Long) {
        val current = _uiState.value.liveState
        _uiState.update { it.copy(selectedTextId = if (it.selectedTextId == id) null else it.selectedTextId) }
        commitNewState(current.copy(texts = current.texts.filterNot { it.id == id }))
    }

    // --- Guardado y Descarte ---
    fun toggleSaveSheet(show: Boolean) {
        _uiState.update { it.copy(showSaveSheet = show) }
    }

    fun toggleDiscardDialog(show: Boolean) {
        _uiState.update { it.copy(showDiscardDialog = show) }
    }

    fun save(mode: EditorSaveMode, writePermissionGranted: Boolean = false) {
        val photo = _uiState.value.sourcePhoto ?: return
        val editState = _uiState.value.liveState
        _uiState.update {
            it.copy(
                showSaveSheet = false,
                isSaving = true,
                pendingSaveMode = mode,
                pendingWriteIntentSender = null
            )
        }
        viewModelScope.launch {
            when (val result = saveEditedPhotoUseCase(photo, editState, mode, writePermissionGranted)) {
                is EditorSaveResult.Saved -> {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            saveCompletedMessage = result.message,
                            overwrittenOriginal = result.overwrittenOriginal
                        )
                    }
                }
                is EditorSaveResult.RequiresWritePermission -> {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            pendingWriteIntentSender = result.intentSender
                        )
                    }
                }
                is EditorSaveResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            userMessage = result.message
                        )
                    }
                }
            }
        }
    }

    fun onWritePermissionGranted() {
        save(_uiState.value.pendingSaveMode, writePermissionGranted = true)
    }

    fun onWritePermissionDenied() {
        _uiState.update {
            it.copy(
                pendingWriteIntentSender = null,
                userMessage = "Permiso de escritura cancelado"
            )
        }
    }

    fun clearUserMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }

    private fun commitNewState(nextState: EditState) {
        _uiState.update { state ->
            state.copy(
                history = state.history.push(nextState),
                liveState = nextState
            )
        }
    }

    private fun fitCenteredCropRect(imageAspect: Float, targetAspect: Float): CropRectNormalized {
        val safeImageAspect = imageAspect.coerceAtLeast(0.1f)
        val safeTarget = targetAspect.coerceAtLeast(0.1f)
        return if (safeTarget >= safeImageAspect) {
            val normHeight = (safeImageAspect / safeTarget).coerceIn(0.15f, 1f)
            val margin = (1f - normHeight) * 0.5f
            CropRectNormalized(left = 0f, top = margin, right = 1f, bottom = 1f - margin)
        } else {
            val normWidth = (safeTarget / safeImageAspect).coerceIn(0.15f, 1f)
            val margin = (1f - normWidth) * 0.5f
            CropRectNormalized(left = margin, top = 0f, right = 1f - margin, bottom = 1f)
        }
    }

    private fun readTrueImageDimensions(photo: Photo): Pair<Int, Int> {
        var w = 0
        var h = 0
        runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(photo.uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
            w = opts.outWidth.coerceAtLeast(0)
            h = opts.outHeight.coerceAtLeast(0)
            context.contentResolver.openInputStream(photo.uri)?.use { stream ->
                val orientation = ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
                if (orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
                    orientation == ExifInterface.ORIENTATION_ROTATE_270 ||
                    orientation == ExifInterface.ORIENTATION_TRANSPOSE ||
                    orientation == ExifInterface.ORIENTATION_TRANSVERSE
                ) {
                    val tmp = w; w = h; h = tmp
                }
            }
        }
        return w to h
    }

    private fun decodePreviewFromPath(path: String, maxDimension: Int): Bitmap? {
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, opts)
            val maxSide = max(opts.outWidth, opts.outHeight).coerceAtLeast(1)
            var sample = 1
            while (maxSide / sample > maxDimension) sample *= 2
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(path, decodeOpts)
        }.getOrNull()
    }

    private fun clearPreviewCache() {
        _uiState.value.originalPreviewBitmap?.let { if (!it.isRecycled) it.recycle() }
        previewCacheByPath.values.forEach { if (!it.isRecycled) it.recycle() }
        previewCacheByPath.clear()
    }

    override fun onCleared() {
        srJob?.cancel()
        clearPreviewCache()
        super.onCleared()
    }
}
