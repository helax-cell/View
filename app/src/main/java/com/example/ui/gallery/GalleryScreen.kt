package com.example.ui.gallery

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.FilmCatalog
import com.example.data.ImageEngine
import com.example.data.PhotoRecord
import com.example.data.PhotoSource
import com.example.ui.theme.AlabasterCanvas
import com.example.ui.theme.CharcoalText
import com.example.ui.theme.EditorialSerif
import com.example.ui.theme.HairlineLight
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianInk
import com.example.ui.theme.OpticalVermilion
import com.example.ui.theme.PurePaper
import com.example.ui.theme.SoftLinen
import com.example.ui.theme.ViewfinderTheme
import com.example.ui.theme.WarmStone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ArchiveFilter(val label: String) {
    ALL("All"),
    CAPTURED("Captured"),
    EDITED("Edited"),
    FAVORITES("Favorites")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(
    photos: List<PhotoRecord>,
    isPro: Boolean,
    onBackToViewfinder: () -> Unit,
    onEditPhoto: (String) -> Unit,
    onToggleFavorite: (PhotoRecord) -> Unit,
    onDeletePhoto: (PhotoRecord) -> Unit,
    onOpenPaywall: (String) -> Unit,
    onOpenSettings: () -> Unit
) {
    BackHandler(onBack = onBackToViewfinder)

    var selectedFilter by remember { mutableStateOf(ArchiveFilter.ALL) }
    var inspectedPhoto by remember { mutableStateOf<PhotoRecord?>(null) }

    val filteredPhotos = remember(photos, selectedFilter) {
        when (selectedFilter) {
            ArchiveFilter.ALL -> photos
            ArchiveFilter.CAPTURED -> photos.filter { it.source != PhotoSource.SAMPLE || it.filePath != null }
            ArchiveFilter.EDITED -> photos.filter { it.isEdited }
            ArchiveFilter.FAVORITES -> photos.filter { it.isFavorite }
        }
    }

    ViewfinderTheme(darkTheme = false) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AlabasterCanvas)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // ── Editorial Gallery Header ────────────────────────────────────
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "ISSUE 01 · ${photos.size} FRAMES",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSlate
                        )
                        Text(
                            text = "Archive",
                            fontFamily = EditorialSerif,
                            fontSize = 38.sp,
                            lineHeight = 40.sp,
                            fontWeight = FontWeight.Medium,
                            color = ObsidianInk
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            onClick = { onOpenPaywall("Viewfinder Pro") },
                            color = if (isPro) ObsidianInk else WarmStone,
                            shape = RoundedCornerShape(3.dp),
                            border = BorderStroke(1.dp, if (isPro) ObsidianInk else HairlineLight),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("gallery_pro_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (!isPro) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .background(OpticalVermilion, CircleShape)
                                    )
                                }
                                Text(
                                    text = if (isPro) "PRO" else "UPGRADE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isPro) PurePaper else ObsidianInk
                                )
                            }
                        }

                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("gallery_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "Settings",
                                tint = ObsidianInk,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // ── Filter Chips Row ────────────────────────────────────────────
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ArchiveFilter.entries.forEach { filter ->
                        val active = filter == selectedFilter
                        Surface(
                            onClick = { selectedFilter = filter },
                            color = if (active) ObsidianInk else PurePaper,
                            shape = RoundedCornerShape(3.dp),
                            border = BorderStroke(1.dp, if (active) ObsidianInk else HairlineLight),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("filter_${filter.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = filter.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) PurePaper else CharcoalText
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = HairlineLight, thickness = 1.dp)

                // ── Contact Sheet Editorial Grid ────────────────────────────────
                if (filteredPhotos.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoLibrary,
                            contentDescription = null,
                            tint = MutedSlate,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "No frames here yet",
                            style = MaterialTheme.typography.headlineMedium,
                            color = ObsidianInk
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Open Viewfinder to compose and capture a new shot into your archive.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                        Spacer(Modifier.height(18.dp))
                        Button(
                            onClick = onBackToViewfinder,
                            colors = ButtonDefaults.buttonColors(containerColor = ObsidianInk, contentColor = PurePaper),
                            shape = RoundedCornerShape(3.dp)
                        ) {
                            Text("Open Viewfinder", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(
                            items = filteredPhotos,
                            key = { it.id },
                            contentType = { "archive_card" }
                        ) { item ->
                            EditorialArchiveCard(
                                record = item,
                                onClick = { inspectedPhoto = item },
                                onToggleFavorite = { onToggleFavorite(item) }
                            )
                        }
                    }
                }
            }

            // ── Floating Camera Return Pill ─────────────────────────────────────
            Surface(
                onClick = onBackToViewfinder,
                color = ObsidianInk,
                shape = RoundedCornerShape(28.dp),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp)
                    .testTag("gallery_return_camera_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(OpticalVermilion, CircleShape)
                    )
                    Icon(
                        imageVector = Icons.Outlined.CameraAlt,
                        contentDescription = null,
                        tint = PurePaper,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "VIEWFINDER",
                        style = MaterialTheme.typography.labelLarge,
                        color = PurePaper
                    )
                }
            }

            // ── Editorial Detail Modal Sheet ────────────────────────────────────
            val activeDetail = inspectedPhoto?.let { cur ->
                photos.firstOrNull { it.id == cur.id } ?: cur
            }
            if (activeDetail != null) {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = { inspectedPhoto = null },
                    sheetState = sheetState,
                    containerColor = AlabasterCanvas,
                    dragHandle = null
                ) {
                    PhotoDetailContent(
                        record = activeDetail,
                        onClose = { inspectedPhoto = null },
                        onEdit = {
                            inspectedPhoto = null
                            onEditPhoto(activeDetail.id)
                        },
                        onToggleFavorite = { onToggleFavorite(activeDetail) },
                        onDelete = {
                            inspectedPhoto = null
                            onDeletePhoto(activeDetail)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorialArchiveCard(
    record: PhotoRecord,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val film = FilmCatalog.filmById(record.recipe.filmId)
    val model: Any? = record.editedFilePath?.let { File(it) }
        ?: record.filePath?.let { File(it) }
        ?: FilmCatalog.sampleDrawableRes(record.drawableKey)
    val shouldLiveFilter = record.editedFilePath == null && record.recipe.isModified()
    val liveFilter = remember(record.recipe, shouldLiveFilter) {
        if (shouldLiveFilter) ColorFilter.colorMatrix(ImageEngine.buildComposeColorMatrix(record.recipe))
        else null
    }
    val previewPainter = if (LocalInspectionMode.current) {
        FilmCatalog.sampleDrawableRes(record.drawableKey)?.let { painterResource(it) }
    } else null

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("archive_card_${record.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(PurePaper, RoundedCornerShape(2.dp))
                .border(1.dp, HairlineLight, RoundedCornerShape(2.dp))
                .padding(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f)
                    .clip(RoundedCornerShape(1.dp))
                    .background(SoftLinen)
            ) {
                if (model != null) {
                    AsyncImage(
                        model = model,
                        contentDescription = record.title,
                        placeholder = previewPainter,
                        error = previewPainter,
                        colorFilter = liveFilter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Minimalist composition score badge
                record.analysis?.let { a ->
                    Text(
                        text = "${a.compositionScore}",
                        style = MaterialTheme.typography.labelSmall,
                        color = PurePaper,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .background(ObsidianInk.copy(alpha = 0.72f), RoundedCornerShape(2.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Icon(
                        imageVector = if (record.isFavorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (record.isFavorite) "Remove from favorites" else "Add to favorites",
                        tint = if (record.isFavorite) OpticalVermilion else PurePaper,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(7.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = record.title,
                fontFamily = EditorialSerif,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = ObsidianInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = film.code,
                style = MaterialTheme.typography.labelSmall,
                color = MutedSlate
            )
        }
    }
}

@Composable
private fun PhotoDetailContent(
    record: PhotoRecord,
    onClose: () -> Unit,
    onEdit: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val film = FilmCatalog.filmById(record.recipe.filmId)
    val frame = FilmCatalog.frameById(record.recipe.frameId)
    val dateStr = remember(record.capturedAt) {
        SimpleDateFormat("MMM dd, yyyy · HH:mm", Locale.getDefault()).format(Date(record.capturedAt))
    }

    val model: Any? = record.editedFilePath?.let { File(it) }
        ?: record.filePath?.let { File(it) }
        ?: FilmCatalog.sampleDrawableRes(record.drawableKey)
    val shouldLiveFilter = record.editedFilePath == null && record.recipe.isModified()
    val liveFilter = remember(record.recipe, shouldLiveFilter) {
        if (shouldLiveFilter) ColorFilter.colorMatrix(ImageEngine.buildComposeColorMatrix(record.recipe))
        else null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = dateStr.uppercase(), style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                Text(
                    text = record.title,
                    fontFamily = EditorialSerif,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Medium,
                    color = ObsidianInk
                )
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Outlined.Close, contentDescription = "Close detail", tint = ObsidianInk)
            }
        }

        // Gallery matted preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(PurePaper, RoundedCornerShape(2.dp))
                .border(1.dp, HairlineLight, RoundedCornerShape(2.dp))
                .padding(12.dp)
        ) {
            if (model != null) {
                AsyncImage(
                    model = model,
                    contentDescription = record.title,
                    colorFilter = liveFilter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 5f)
                        .clip(RoundedCornerShape(1.dp))
                )
            }
        }

        // Scan / Recipe Metadata
        record.analysis?.let { a ->
            Surface(
                color = WarmStone,
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, HairlineLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("COMPOSITION NOTE", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                        Text(
                            "SCORE ${a.compositionScore}",
                            style = MaterialTheme.typography.labelSmall,
                            color = OpticalVermilion
                        )
                    }
                    Text(
                        text = "${a.lightQuality} · ${a.lightDirection}",
                        style = MaterialTheme.typography.titleSmall,
                        color = ObsidianInk
                    )
                    if (a.critique.isNotBlank()) {
                        Text(text = a.critique, style = MaterialTheme.typography.bodySmall, color = CharcoalText)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MetaCell("FILM", film.name)
            MetaCell("FRAME", frame.name)
            MetaCell("RATIO", record.aspectLabel)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onEdit,
                colors = ButtonDefaults.buttonColors(containerColor = ObsidianInk, contentColor = PurePaper),
                shape = RoundedCornerShape(3.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("detail_edit_button")
            ) {
                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("EDIT IN DARKROOM", style = MaterialTheme.typography.labelMedium)
            }

            OutlinedButton(
                onClick = {
                    scope.launch {
                        val intent = withContext(Dispatchers.IO) {
                            val bmp = ImageEngine.loadBitmap(context, record, maxDim = 1400) ?: return@withContext null
                            val rendered = ImageEngine.renderEditedBitmap(context, bmp, record.recipe, record.capturedAt)
                            ImageEngine.createShareIntent(context, rendered, record.title).also {
                                rendered.recycle()
                                bmp.recycle()
                            }
                        }
                        if (intent != null) {
                            context.startActivity(Intent.createChooser(intent, "Share Photo"))
                        }
                    }
                },
                border = BorderStroke(1.dp, HairlineLight),
                shape = RoundedCornerShape(3.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Outlined.Share, contentDescription = "Share photo", tint = ObsidianInk, modifier = Modifier.size(18.dp))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(
                onClick = onToggleFavorite,
                border = BorderStroke(1.dp, HairlineLight),
                shape = RoundedCornerShape(3.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(
                    imageVector = if (record.isFavorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = null,
                    tint = if (record.isFavorite) OpticalVermilion else ObsidianInk,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    if (record.isFavorite) "FAVORITED" else "FAVORITE",
                    style = MaterialTheme.typography.labelSmall,
                    color = ObsidianInk
                )
            }

            OutlinedButton(
                onClick = onDelete,
                border = BorderStroke(1.dp, HairlineLight),
                shape = RoundedCornerShape(3.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Outlined.Delete, contentDescription = null, tint = MutedSlate, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("DELETE", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun MetaCell(label: String, value: String) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
        Text(text = value, style = MaterialTheme.typography.titleSmall, color = ObsidianInk)
    }
}
