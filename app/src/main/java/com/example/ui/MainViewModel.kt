package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.AppPreferences
import com.example.data.AspectPreset
import com.example.data.EditRecipe
import com.example.data.FilmCatalog
import com.example.data.GridStyle
import com.example.data.ImageEngine
import com.example.data.NormalizedRect
import com.example.data.PhotoRecord
import com.example.data.PhotoRepository
import com.example.data.PhotoSource
import com.example.data.PreferencesRepository
import com.example.data.SampleScene
import com.example.data.SceneAnalysis
import com.example.data.SceneAnalysisService
import com.example.data.SubscriptionTier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

sealed interface ScanUiState {
    data object Idle : ScanUiState
    data object Scanning : ScanUiState
    data class Success(val analysis: SceneAnalysis) : ScanUiState
    data class Error(val message: String) : ScanUiState
}

sealed interface AppScreen {
    data object Main : AppScreen
    data class Editor(val photoId: String) : AppScreen
    data class Paywall(val triggerLabel: String = "Viewfinder Pro") : AppScreen
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val context = application.applicationContext
    private val db = AppDatabase.getInstance(context)
    private val photoRepository = PhotoRepository(db.photoDao())
    private val prefsRepository = PreferencesRepository(context)
    private val sceneAnalysisService = SceneAnalysisService()

    val photos: StateFlow<List<PhotoRecord>> = photoRepository.photos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val preferences: StateFlow<AppPreferences> = prefsRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences())

    private val _scanState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val scanState: StateFlow<ScanUiState> = _scanState.asStateFlow()

    private val _activeSceneIndex = MutableStateFlow(0)
    val activeSceneIndex: StateFlow<Int> = _activeSceneIndex.asStateFlow()

    private val _customFrame = MutableStateFlow<NormalizedRect?>(null)
    val customFrame: StateFlow<NormalizedRect?> = _customFrame.asStateFlow()

    private val _useLiveCamera = MutableStateFlow(true)
    val useLiveCamera: StateFlow<Boolean> = _useLiveCamera.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    private var scanJob: Job? = null

    init {
        viewModelScope.launch {
            photoRepository.ensureSeeded()
        }
    }

    val currentSampleScene: SampleScene
        get() = FilmCatalog.sampleScenes[_activeSceneIndex.value.coerceIn(0, FilmCatalog.sampleScenes.lastIndex)]

    fun setUseLiveCamera(useLive: Boolean) {
        if (_useLiveCamera.value != useLive) {
            scanJob?.cancel()
            _scanState.value = ScanUiState.Idle
        }
        _useLiveCamera.value = useLive
    }

    fun selectSampleScene(index: Int) {
        scanJob?.cancel()
        val safe = index.coerceIn(0, FilmCatalog.sampleScenes.lastIndex)
        _activeSceneIndex.value = safe
        _scanState.value = ScanUiState.Idle
        _customFrame.value = null
    }

    fun setCustomFrame(rect: NormalizedRect?) {
        _customFrame.value = rect?.clamped()
    }

    fun clearGuidance() {
        scanJob?.cancel()
        _scanState.value = ScanUiState.Idle
        _customFrame.value = null
    }

    fun applySamplePresetAnalysis() {
        scanJob?.cancel()
        val scene = currentSampleScene
        _customFrame.value = null
        _scanState.value = ScanUiState.Success(scene.presetAnalysis)
    }

    fun scanSampleSceneWithAi() {
        scanJob?.cancel()
        val scene = currentSampleScene
        scanJob = viewModelScope.launch {
            _scanState.value = ScanUiState.Scanning
            _customFrame.value = null
            val bitmap = withContext(Dispatchers.IO) {
                ImageEngine.decodeSampledResource(context, scene.drawableRes, maxDim = 512)
            }
            val result = sceneAnalysisService.analyzeScene(bitmap)
            result.fold(
                onSuccess = { analysis ->
                    _scanState.value = ScanUiState.Success(analysis)
                },
                onFailure = { error ->
                    _scanState.value = ScanUiState.Error(
                        error.localizedMessage ?: "AI scene scan unavailable."
                    )
                }
            )
        }
    }

    fun scanLiveBitmapWithAi(bitmap: Bitmap) {
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            _scanState.value = ScanUiState.Scanning
            _customFrame.value = null
            val result = sceneAnalysisService.analyzeScene(bitmap)
            result.fold(
                onSuccess = { analysis ->
                    _scanState.value = ScanUiState.Success(analysis)
                },
                onFailure = { error ->
                    _scanState.value = ScanUiState.Error(
                        error.localizedMessage ?: "AI scene scan unavailable."
                    )
                }
            )
        }
    }

    fun captureSamplePhoto(
        aspectLabel: String,
        zoom: Float,
        frameRect: NormalizedRect?,
        autoExposure: Float = 0f,
        autoContrast: Float = 0f,
        autoWarmth: Float = 0f,
        autoSaturation: Float = 0f,
        autoGrain: Float = 0f,
        onCaptured: (String) -> Unit
    ) {
        val scene = currentSampleScene
        viewModelScope.launch {
            _isSaving.value = true
            val photoId = "cap_${UUID.randomUUID()}"
            val autoRecipe = EditRecipe(
                filmId = "original",
                filmIntensity = 0.85f,
                exposure = autoExposure,
                contrast = autoContrast,
                warmth = autoWarmth,
                saturation = autoSaturation,
                grain = autoGrain
            )
            val (savedPath, galleryUri) = withContext(Dispatchers.IO) {
                val base = ImageEngine.decodeSampledResource(context, scene.drawableRes, maxDim = 1400)
                val finalBmp = if (frameRect != null || zoom > 1.04f) {
                    val crop = frameRect ?: NormalizedRect(0f, 0f, 1f, 1f)
                    ImageEngine.cropToNormalizedRect(base, crop, if (frameRect != null) 1f else zoom)
                } else {
                    base
                }
                val file = ImageEngine.saveBitmap(context, finalBmp, "$photoId.jpg")

                val exportBmp = if (autoRecipe.isModified()) {
                    ImageEngine.renderEditedBitmap(context, finalBmp, autoRecipe)
                } else {
                    finalBmp
                }
                val uri = ImageEngine.saveToDeviceGallery(context, exportBmp)

                if (exportBmp !== finalBmp) exportBmp.recycle()
                if (finalBmp !== base) base.recycle()
                file.absolutePath to uri
            }
            val analysis = (_scanState.value as? ScanUiState.Success)?.analysis ?: scene.presetAnalysis
            val record = PhotoRecord(
                id = photoId,
                title = scene.title,
                source = PhotoSource.SAMPLE,
                filePath = savedPath,
                editedFilePath = null,
                drawableKey = null,
                capturedAt = System.currentTimeMillis(),
                aspectLabel = aspectLabel,
                isFavorite = false,
                isEdited = autoRecipe.isModified(),
                recipe = autoRecipe,
                analysis = analysis
            )
            photoRepository.save(record)
            _isSaving.value = false
            _messages.tryEmit(
                if (galleryUri != null) "Saved to Phone Gallery" else "Captured to Archive"
            )
            onCaptured(photoId)
        }
    }

    fun captureLiveBitmap(
        bitmap: Bitmap,
        aspectLabel: String,
        frameRect: NormalizedRect?,
        autoExposure: Float = 0f,
        autoContrast: Float = 0f,
        autoWarmth: Float = 0f,
        autoSaturation: Float = 0f,
        autoGrain: Float = 0f,
        onCaptured: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val photoId = "cam_${UUID.randomUUID()}"
            val autoRecipe = EditRecipe(
                filmId = "original",
                filmIntensity = 0.85f,
                exposure = autoExposure,
                contrast = autoContrast,
                warmth = autoWarmth,
                saturation = autoSaturation,
                grain = autoGrain
            )
            val (savedPath, galleryUri) = withContext(Dispatchers.IO) {
                val finalBmp = if (frameRect != null) {
                    ImageEngine.cropToNormalizedRect(bitmap, frameRect, 1f)
                } else {
                    bitmap
                }
                val file = ImageEngine.saveBitmap(context, finalBmp, "$photoId.jpg")

                val exportBmp = if (autoRecipe.isModified()) {
                    ImageEngine.renderEditedBitmap(context, finalBmp, autoRecipe)
                } else {
                    finalBmp
                }
                val uri = ImageEngine.saveToDeviceGallery(context, exportBmp)

                if (exportBmp !== finalBmp) exportBmp.recycle()
                if (finalBmp !== bitmap) finalBmp.recycle()
                file.absolutePath to uri
            }
            val analysis = (_scanState.value as? ScanUiState.Success)?.analysis
            val record = PhotoRecord(
                id = photoId,
                title = analysis?.subject ?: "Studio Frame",
                source = PhotoSource.CAMERA,
                filePath = savedPath,
                editedFilePath = null,
                drawableKey = null,
                capturedAt = System.currentTimeMillis(),
                aspectLabel = aspectLabel,
                isFavorite = false,
                isEdited = autoRecipe.isModified(),
                recipe = autoRecipe,
                analysis = analysis
            )
            photoRepository.save(record)
            _isSaving.value = false
            _messages.tryEmit(
                if (galleryUri != null) "Saved to Phone Gallery" else "Captured to Archive"
            )
            onCaptured(photoId)
        }
    }

    fun importPhotoFromUri(uri: Uri, onImported: (String) -> Unit) {
        viewModelScope.launch {
            _isSaving.value = true
            val photoId = "imp_${UUID.randomUUID()}"
            val path = withContext(Dispatchers.IO) {
                ImageEngine.copyUriToInternalStorage(context, uri, "$photoId.jpg")
            }
            if (path == null) {
                _isSaving.value = false
                _messages.tryEmit("Unable to import selected photo")
                return@launch
            }
            val record = PhotoRecord(
                id = photoId,
                title = "Imported Frame",
                source = PhotoSource.IMPORTED,
                filePath = path,
                editedFilePath = null,
                drawableKey = null,
                capturedAt = System.currentTimeMillis(),
                aspectLabel = preferences.value.defaultAspect.label,
                isFavorite = false,
                isEdited = false,
                recipe = EditRecipe(),
                analysis = null
            )
            photoRepository.save(record)
            _isSaving.value = false
            _messages.tryEmit("Imported to Darkroom")
            onImported(photoId)
        }
    }

    suspend fun loadPhotoById(id: String): PhotoRecord? = photoRepository.getById(id)

    fun saveEditedPhoto(record: PhotoRecord, newRecipe: EditRecipe, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val (editedPath, galleryUri) = withContext(Dispatchers.IO) {
                val base = ImageEngine.loadBitmap(context, record, maxDim = 1400) ?: return@withContext (null to null)
                val rendered = ImageEngine.renderEditedBitmap(context, base, newRecipe, record.capturedAt)
                val file = ImageEngine.saveBitmap(context, rendered, "${record.id}_edit.jpg")
                val uri = ImageEngine.saveToDeviceGallery(context, rendered)
                rendered.recycle()
                base.recycle()
                file.absolutePath to uri
            }
            val updated = record.copy(
                editedFilePath = editedPath ?: record.editedFilePath,
                isEdited = newRecipe.isModified(),
                recipe = newRecipe
            )
            photoRepository.save(updated)
            _isSaving.value = false
            _messages.tryEmit(
                if (galleryUri != null) "Saved to Phone Gallery" else "Saved to Archive"
            )
            onSaved()
        }
    }

    fun toggleFavorite(record: PhotoRecord) {
        viewModelScope.launch {
            photoRepository.toggleFavorite(record.id, !record.isFavorite)
        }
    }

    fun deletePhoto(record: PhotoRecord) {
        viewModelScope.launch {
            photoRepository.delete(record.id)
            _messages.tryEmit("Removed from Archive")
        }
    }

    fun activatePro(tier: SubscriptionTier) {
        viewModelScope.launch {
            prefsRepository.activatePro(tier)
            _messages.tryEmit(
                if (tier == SubscriptionTier.NONE) "Reverted to Free plan"
                else "Viewfinder Pro unlocked (${tier.label})"
            )
        }
    }

    fun redeemUnlockCode(rawCode: String, onUnlocked: () -> Unit = {}) {
        val code = rawCode.trim()
        if (code.isEmpty()) {
            _messages.tryEmit("Enter a 6-digit unlock code")
            return
        }
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val prefs = preferences.value

            // Active 30s cooldown? Block submission and show remaining time.
            if (prefs.promoCooldownUntilMs > now) {
                val secs = ((prefs.promoCooldownUntilMs - now + 999L) / 1000L).coerceAtLeast(1L)
                _messages.tryEmit("Too many tries. Wait ${secs}s.")
                return@launch
            }

            // If a previous cooldown has expired, recycle attempts cleanly back to 0/5.
            val baseAttempts = if (prefs.promoCooldownUntilMs > 0L && now >= prefs.promoCooldownUntilMs) {
                0
            } else {
                prefs.promoFailedAttempts.coerceIn(0, MAX_UNLOCK_ATTEMPTS - 1)
            }

            if (code == PRO_UNLOCK_CODE) {
                prefsRepository.activatePro(SubscriptionTier.UNLOCKED)
                _messages.tryEmit("Viewfinder Pro unlocked!")
                onUnlocked()
            } else {
                val nextAttempts = baseAttempts + 1
                if (nextAttempts >= MAX_UNLOCK_ATTEMPTS) {
                    val cooldownUntil = now + UNLOCK_COOLDOWN_MS
                    // Reset failedAttempts to 0 so 5 fresh tries are ready once cooldown ends.
                    prefsRepository.recordPromoAttemptState(failedAttempts = 0, cooldownUntilMs = cooldownUntil)
                    _messages.tryEmit("5 failed tries. Locked for 30s.")
                } else {
                    val left = MAX_UNLOCK_ATTEMPTS - nextAttempts
                    prefsRepository.recordPromoAttemptState(failedAttempts = nextAttempts, cooldownUntilMs = 0L)
                    _messages.tryEmit("Wrong code · $left ${if (left == 1) "try" else "tries"} left")
                }
            }
        }
    }

    fun clearExpiredPromoCooldown() {
        val prefs = preferences.value
        val now = System.currentTimeMillis()
        if (prefs.promoCooldownUntilMs > 0L && now >= prefs.promoCooldownUntilMs) {
            viewModelScope.launch {
                prefsRepository.recordPromoAttemptState(failedAttempts = 0, cooldownUntilMs = 0L)
            }
        }
    }

    companion object {
        const val MAX_UNLOCK_ATTEMPTS = 5
        const val UNLOCK_COOLDOWN_MS = 30_000L
        private const val PRO_UNLOCK_CODE = "305356"
    }

    fun restorePurchases() {
        viewModelScope.launch {
            val current = preferences.value
            if (current.isPro) {
                _messages.tryEmit("Pro subscription is already active (${current.subscriptionTier.label})")
            } else {
                _messages.tryEmit("No prior purchase found in preview mode")
            }
        }
    }

    fun updateDefaultAspect(aspect: AspectPreset) {
        viewModelScope.launch { prefsRepository.updateDefaultAspect(aspect) }
    }

    fun updateDefaultGrid(grid: GridStyle) {
        viewModelScope.launch { prefsRepository.updateDefaultGrid(grid) }
    }

    fun updateHaptics(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.updateHaptics(enabled) }
    }

    fun updateSaveOriginal(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.updateSaveOriginal(enabled) }
    }

    fun resetSampleGallery() {
        viewModelScope.launch {
            photoRepository.resetToSamples()
            _messages.tryEmit("Archive reset to sample collection")
        }
    }

    fun showMessage(msg: String) {
        _messages.tryEmit(msg)
    }
}
