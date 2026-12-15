package com.jhendefr.pixelupia.ui.editor

import android.content.Context
import android.content.IntentSender
import android.graphics.Bitmap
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
import com.jhendefr.pixelupia.domain.model.Photo
import com.jhendefr.pixelupia.domain.model.TextOverlayItem
import com.jhendefr.pixelupia.domain.usecase.SaveEditedPhotoUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class EditorTool(val label: String) {
    GEOMETRY("Geometría"),
    ADJUSTMENTS("Ajustes"),
    DRAW("Dibujar"),
    TEXT("Texto")
}

data class PhotoEditorUiState(
    val sourcePhoto: Photo? = null,
    val previewBitmap: Bitmap? = null,
    val isLoadingImage: Boolean = true,
    val history: EditHistoryStack = EditHistoryStack(),
    /** Estado activo en tiempo real durante el arrastre de deslizadores o recorte. */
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
    val userMessage: String? = null,
    val saveCompletedMessage: String? = null,
    val overwrittenOriginal: Boolean = false
) {
    val displayedState: EditState
        get() = if (isComparingOriginal) EditState() else liveState

    val canUndo: Boolean get() = history.canUndo
    val canRedo: Boolean get() = history.canRedo
    val hasUnsavedChanges: Boolean get() = liveState.hasChanges
}

class PhotoEditorViewModel(
    private val context: Context,
    private val saveEditedPhotoUseCase: SaveEditedPhotoUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(PhotoEditorUiState())
    val uiState: StateFlow<PhotoEditorUiState> = _uiState.asStateFlow()

    private var nextElementId = 1L

    fun loadPhoto(photo: Photo) {
        val prevBitmap = _uiState.value.previewBitmap
        _uiState.value = PhotoEditorUiState(
            sourcePhoto = photo,
            isLoadingImage = true
        )
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                ImageUtils.loadCorrectlyOrientedBitmap(context, photo.uri, maxDimension = 1600)
            }
            if (prevBitmap != null && prevBitmap !== bitmap && !prevBitmap.isRecycled) {
                prevBitmap.recycle()
            }
            _uiState.update {
                it.copy(
                    previewBitmap = bitmap,
                    isLoadingImage = false,
                    userMessage = if (bitmap == null) "No se pudo cargar la foto para editar" else null
                )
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
        _uiState.update { state ->
            val updated = state.history.undo()
            state.copy(
                history = updated,
                liveState = updated.current,
                selectedTextId = state.selectedTextId?.takeIf { id ->
                    updated.current.texts.any { it.id == id }
                }
            )
        }
    }

    fun redo() {
        _uiState.update { state ->
            val updated = state.history.redo()
            state.copy(
                history = updated,
                liveState = updated.current
            )
        }
    }

    fun resetAllEdits() {
        commitNewState(EditState())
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
        commitNewState(current.copy(geometry = com.jhendefr.pixelupia.domain.model.GeometryEdit()))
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

    // --- Texto movible y escalable ---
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

    fun updateSelectedTextStyle(
        textColorArgb: Int? = null,
        strokeColorArgb: Int? = null,
        clearStroke: Boolean = false,
        backgroundColorArgb: Int? = null,
        clearBackground: Boolean = false,
        scale: Float? = null
    ) {
        val id = _uiState.value.selectedTextId ?: return
        val current = _uiState.value.liveState
        val updated = current.texts.map { item ->
            if (item.id == id) {
                item.copy(
                    textColorArgb = textColorArgb ?: item.textColorArgb,
                    strokeColorArgb = if (clearStroke) null else (strokeColorArgb ?: item.strokeColorArgb),
                    backgroundColorArgb = if (clearBackground) null else (backgroundColorArgb ?: item.backgroundColorArgb),
                    scale = (scale ?: item.scale).coerceIn(0.45f, 3.5f)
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

    override fun onCleared() {
        super.onCleared()
        _uiState.value.previewBitmap?.let { bmp ->
            if (!bmp.isRecycled) bmp.recycle()
        }
    }
}
