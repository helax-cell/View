package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppTab
import com.example.data.PhotoRecord
import com.example.ui.AppScreen
import com.example.ui.MainViewModel
import com.example.ui.editor.DarkroomEditorScreen
import com.example.ui.gallery.GalleryScreen
import com.example.ui.paywall.PaywallScreen
import com.example.ui.settings.SettingsSheetContent
import com.example.ui.theme.ChalkText
import com.example.ui.theme.ElevatedGraphite
import com.example.ui.theme.MatteCarbon
import com.example.ui.theme.ViewfinderTheme
import com.example.ui.viewfinder.ViewfinderScreen

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Initialize Firebase App Check with launch intent BEFORE UI/ViewModels
        configureAppCheck(this, intent)

        // STEP 2: Request highest supported refresh rate (up to 120 Hz) for fluid rendering
        enableHighRefreshRate()

        // STEP 3: Enable edge-to-edge display
        enableEdgeToEdge()

        setContent {
            ViewfinderTheme(darkTheme = true) {
                ViewfinderApp(viewModel = viewModel)
            }
        }
    }

    private fun enableHighRefreshRate() {
        runCatching {
            val currentDisplay = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            } ?: return

            val currentMode = currentDisplay.mode
            val bestMode = currentDisplay.supportedModes
                .filter { it.physicalWidth == currentMode.physicalWidth && it.physicalHeight == currentMode.physicalHeight }
                .maxByOrNull { it.refreshRate }
                ?: return

            val params = window.attributes
            if (params.preferredDisplayModeId != bestMode.modeId) {
                params.preferredDisplayModeId = bestMode.modeId
                window.attributes = params
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ViewfinderApp(viewModel: MainViewModel) {
    val photos by viewModel.photos.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()
    val activeSceneIndex by viewModel.activeSceneIndex.collectAsStateWithLifecycle()
    val customFrame by viewModel.customFrame.collectAsStateWithLifecycle()
    val useLiveCamera by viewModel.useLiveCamera.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppTab.VIEWFINDER) }
    var activeScreen by remember { mutableStateOf<AppScreen>(AppScreen.Main) }
    var previousScreen by remember { mutableStateOf<AppScreen>(AppScreen.Main) }
    var editorPhoto by remember { mutableStateOf<PhotoRecord?>(null) }
    var showSettingsSheet by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Load photo record when navigating into Editor
    LaunchedEffect(activeScreen, photos) {
        val screen = activeScreen
        if (screen is AppScreen.Editor) {
            editorPhoto = photos.firstOrNull { it.id == screen.photoId }
                ?: viewModel.loadPhotoById(screen.photoId)
        }
    }

    fun openEditor(photoId: String) {
        previousScreen = activeScreen
        activeScreen = AppScreen.Editor(photoId)
    }

    fun openPaywall(label: String) {
        previousScreen = activeScreen
        activeScreen = AppScreen.Paywall(label)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = activeScreen,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "app_screen"
        ) { screen ->
            when (screen) {
                AppScreen.Main -> {
                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "main_tab"
                    ) { tab ->
                        when (tab) {
                            AppTab.VIEWFINDER -> ViewfinderScreen(
                                preferences = preferences,
                                scanState = scanState,
                                activeSceneIndex = activeSceneIndex,
                                customFrame = customFrame,
                                useLiveCamera = useLiveCamera,
                                latestPhoto = photos.firstOrNull(),
                                isSaving = isSaving,
                                onToggleLiveCamera = viewModel::setUseLiveCamera,
                                onSelectScene = viewModel::selectSampleScene,
                                onCustomFrameChanged = viewModel::setCustomFrame,
                                onClearGuidance = viewModel::clearGuidance,
                                onScanSampleAi = viewModel::scanSampleSceneWithAi,
                                onApplySamplePreset = viewModel::applySamplePresetAnalysis,
                                onScanLiveBitmap = viewModel::scanLiveBitmapWithAi,
                                onCaptureSample = { aspect, zoom, rect, exp, con, warm, sat, grain ->
                                    viewModel.captureSamplePhoto(aspect, zoom, rect, exp, con, warm, sat, grain) { id ->
                                        openEditor(id)
                                    }
                                },
                                onCaptureLiveBitmap = { bmp, aspect, rect, exp, con, warm, sat, grain ->
                                    viewModel.captureLiveBitmap(bmp, aspect, rect, exp, con, warm, sat, grain) { id ->
                                        openEditor(id)
                                    }
                                },
                                onImportUri = { uri ->
                                    viewModel.importPhotoFromUri(uri) { id ->
                                        openEditor(id)
                                    }
                                },
                                onOpenGallery = { currentTab = AppTab.GALLERY },
                                onOpenSettings = { showSettingsSheet = true }
                            )

                            AppTab.GALLERY -> GalleryScreen(
                                photos = photos,
                                isPro = preferences.isPro,
                                onBackToViewfinder = { currentTab = AppTab.VIEWFINDER },
                                onEditPhoto = ::openEditor,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onDeletePhoto = viewModel::deletePhoto,
                                onOpenPaywall = ::openPaywall,
                                onOpenSettings = { showSettingsSheet = true }
                            )
                        }
                    }
                }

                is AppScreen.Editor -> {
                    val photo = editorPhoto ?: photos.firstOrNull { it.id == screen.photoId }
                    if (photo != null) {
                        DarkroomEditorScreen(
                            photo = photo,
                            isPro = preferences.isPro,
                            isSaving = isSaving,
                            onBack = { activeScreen = AppScreen.Main },
                            onSave = { recipe ->
                                viewModel.saveEditedPhoto(photo, recipe)
                            },
                            onOpenPaywall = ::openPaywall
                        )
                    }
                }

                is AppScreen.Paywall -> {
                    PaywallScreen(
                        currentTier = preferences.subscriptionTier,
                        triggerLabel = screen.triggerLabel,
                        promoFailedAttempts = preferences.promoFailedAttempts,
                        promoCooldownUntilMs = preferences.promoCooldownUntilMs,
                        onDismiss = {
                            activeScreen = if (previousScreen is AppScreen.Paywall) AppScreen.Main
                            else previousScreen
                        },
                        onSelectPlan = viewModel::activatePro,
                        onRedeemCode = { code, onUnlocked ->
                            viewModel.redeemUnlockCode(code, onUnlocked)
                        },
                        onCooldownExpired = viewModel::clearExpiredPromoCooldown,
                        onRestore = viewModel::restorePurchases
                    )
                }
            }
        }

        if (showSettingsSheet) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showSettingsSheet = false },
                sheetState = sheetState,
                containerColor = MatteCarbon,
                dragHandle = null
            ) {
                SettingsSheetContent(
                    preferences = preferences,
                    onClose = { showSettingsSheet = false },
                    onOpenPaywall = ::openPaywall,
                    onUpdateAspect = viewModel::updateDefaultAspect,
                    onUpdateGrid = viewModel::updateDefaultGrid,
                    onUpdateHaptics = viewModel::updateHaptics,
                    onUpdateSaveOriginal = viewModel::updateSaveOriginal,
                    onResetSamples = viewModel::resetSampleGallery
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 92.dp, start = 16.dp, end = 16.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = ElevatedGraphite,
                contentColor = ChalkText
            )
        }
    }
}
