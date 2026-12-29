package com.masar.app.ui.podcast

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Forward30
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.masar.app.domain.model.Country
import com.masar.app.domain.model.PodcastEpisode
import com.masar.app.domain.model.PodcastShow
import com.masar.app.player.AudioPlaybackState
import com.masar.app.ui.components.CountrySelectorBar
import com.masar.app.ui.components.MediaLogoImage
import com.masar.app.ui.components.ShimmerBox
import com.masar.app.ui.components.SoundwaveVisualizer
import com.masar.app.ui.components.pressScaleClickable
import com.masar.app.ui.theme.MasarColors
import com.masar.app.ui.tv.formatClock

@Composable
fun PodcastScreen(
    uiState: PodcastUiState,
    downloadProgress: Map<String, Float>,
    onCountrySelected: (Country) -> Unit,
    onFilterSelected: (PodcastTabFilter) -> Unit,
    onShowClicked: (PodcastShow) -> Unit,
    onCloseShow: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onExecuteSearch: () -> Unit,
    onSubscribeAndOpen: (PodcastShow) -> Unit,
    onEpisodePlay: (PodcastEpisode) -> Unit,
    onEpisodeDownloadToggle: (PodcastEpisode) -> Unit,
    onOpenAddFeedDialog: () -> Unit,
    onDismissAddFeedDialog: () -> Unit,
    onSubmitCustomFeed: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(MasarColors.EmeraldDeep, Color(0xFF0A3F2B), MasarColors.EmeraldDeep)
                    )
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (uiState.selectedShow != null) {
                    IconButton(onClick = onCloseShow, modifier = Modifier.size(34.dp)) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "العودة",
                            tint = Color.White
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                } else {
                    Icon(
                        Icons.Rounded.VideoLibrary,
                        contentDescription = "بودكاست",
                        tint = MasarColors.BeigeLight,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    text = uiState.selectedShow?.title ?: "بودكاست مسار",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (uiState.selectedShow == null) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MasarColors.BeigeWarm)
                        .pressScaleClickable(onClick = onOpenAddFeedDialog)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Color(0xFF1A160E), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "إضافة رابط",
                        color = Color(0xFF1A160E),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Country selector with all 11 custom vector flags (same as Home & Radio)
        CountrySelectorBar(
            selectedCountryCode = uiState.selectedCountry.code,
            onCountrySelected = onCountrySelected
        )

        AnimatedContent(
            targetState = Pair(uiState.selectedCountry.code, uiState.selectedShow),
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "podcast_content_switch",
            modifier = Modifier.weight(1f)
        ) { (_, activeShow) ->
            if (activeShow != null) {
                ShowEpisodesView(
                    show = activeShow,
                    episodes = uiState.episodes,
                    isLoading = uiState.isLoadingEpisodes,
                    errorArabic = uiState.errorArabic,
                    downloadProgress = downloadProgress,
                    onEpisodePlay = onEpisodePlay,
                    onEpisodeDownloadToggle = onEpisodeDownloadToggle
                )
            } else {
                PodcastCatalogView(
                    uiState = uiState,
                    downloadProgress = downloadProgress,
                    onFilterSelected = onFilterSelected,
                    onSearchQueryChanged = onSearchQueryChanged,
                    onExecuteSearch = onExecuteSearch,
                    onShowClicked = onShowClicked,
                    onSubscribeAndOpen = onSubscribeAndOpen,
                    onEpisodePlay = onEpisodePlay,
                    onEpisodeDownloadToggle = onEpisodeDownloadToggle
                )
            }
        }
    }

    if (uiState.showAddRssDialog) {
        AddCustomFeedDialog(
            statusMessage = uiState.rssMessageArabic,
            onDismiss = onDismissAddFeedDialog,
            onSubmit = onSubmitCustomFeed
        )
    }
}

@Composable
private fun PodcastCatalogView(
    uiState: PodcastUiState,
    downloadProgress: Map<String, Float>,
    onFilterSelected: (PodcastTabFilter) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onExecuteSearch: () -> Unit,
    onShowClicked: (PodcastShow) -> Unit,
    onSubscribeAndOpen: (PodcastShow) -> Unit,
    onEpisodePlay: (PodcastEpisode) -> Unit,
    onEpisodeDownloadToggle: (PodcastEpisode) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Filter pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PodcastTabFilter.entries.forEach { tab ->
                val active = uiState.filter == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(if (active) MasarColors.EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant)
                        .border(
                            1.dp,
                            if (active) MasarColors.BeigeWarm.copy(0.6f) else MaterialTheme.colorScheme.outline,
                            RoundedCornerShape(50)
                        )
                        .pressScaleClickable { onFilterSelected(tab) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.labelArabic,
                        color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

        if (uiState.filter == PodcastTabFilter.SHOWS) {
            // Arabic podcast search box
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchQueryChanged,
                placeholder = { Text("ابحث عن أي بودكاست عربي...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.searchQuery.isNotBlank()) {
                        IconButton(onClick = { onSearchQueryChanged("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "مسح")
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onExecuteSearch() }),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )

            if (uiState.isSearching) {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MasarColors.BeigeWarm)
                }
            } else {
                val listToShow = if (uiState.searchResults.isNotEmpty()) uiState.searchResults else uiState.shows
                val isSearchMode = uiState.searchResults.isNotEmpty()
                BoxWithConstraints(modifier = Modifier.weight(1f)) {
                    val columns = when {
                        maxWidth >= 900.dp -> 4
                        maxWidth >= 600.dp -> 3
                        else -> 2
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(listToShow, key = { it.feedUrl }) { show ->
                            PodcastShowCard(
                                show = show,
                                onClick = {
                                    if (isSearchMode) onSubscribeAndOpen(show) else onShowClicked(show)
                                }
                            )
                        }
                    }
                }
            }
        } else {
            if (uiState.downloadedEpisodes.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Rounded.Download,
                            contentDescription = null,
                            tint = MasarColors.BeigeWarm,
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "لا توجد حلقات محفوظة بدون إنترنت بعد",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "افتح أي برنامج واضغط على زر التنزيل لحفظ الحلقات والاستماع لها على الطريق",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(uiState.downloadedEpisodes, key = { it.id }) { ep ->
                        EpisodeCard(
                            episode = ep,
                            progress = downloadProgress[ep.id],
                            onPlay = { onEpisodePlay(ep) },
                            onDownloadToggle = { onEpisodeDownloadToggle(ep) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PodcastShowCard(
    show: PodcastShow,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(0.6f), RoundedCornerShape(18.dp))
            .pressScaleClickable(onClick = onClick)
            .padding(10.dp)
    ) {
        MediaLogoImage(
            url = show.artworkUrl,
            contentDescription = show.title,
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp),
            cornerRadius = 14.dp
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = show.title,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = show.author,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ShowEpisodesView(
    show: PodcastShow,
    episodes: List<PodcastEpisode>,
    isLoading: Boolean,
    errorArabic: String?,
    downloadProgress: Map<String, Float>,
    onEpisodePlay: (PodcastEpisode) -> Unit,
    onEpisodeDownloadToggle: (PodcastEpisode) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MediaLogoImage(
                    url = show.artworkUrl,
                    contentDescription = show.title,
                    modifier = Modifier.size(84.dp),
                    cornerRadius = 16.dp
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = show.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = show.author,
                        color = MasarColors.BeigeWarm,
                        style = MaterialTheme.typography.labelLarge
                    )
                    if (show.description.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = show.description,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (isLoading && episodes.isEmpty()) {
            items(4) {
                ShimmerBox(modifier = Modifier.fillMaxWidth().height(92.dp), cornerRadius = 18.dp)
            }
        } else if (errorArabic != null && episodes.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text(errorArabic, style = MaterialTheme.typography.titleMedium)
                }
            }
        } else {
            items(episodes, key = { it.id }) { episode ->
                EpisodeCard(
                    episode = episode,
                    progress = downloadProgress[episode.id],
                    onPlay = { onEpisodePlay(episode) },
                    onDownloadToggle = { onEpisodeDownloadToggle(episode) }
                )
            }
        }
    }
}

@Composable
private fun EpisodeCard(
    episode: PodcastEpisode,
    progress: Float?,
    onPlay: () -> Unit,
    onDownloadToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(0.6f), RoundedCornerShape(18.dp))
            .pressScaleClickable(onClick = onPlay)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MediaLogoImage(
            url = episode.artworkUrl,
            contentDescription = episode.title,
            modifier = Modifier.size(62.dp),
            cornerRadius = 12.dp
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = episode.title,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(5.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (episode.durationSeconds > 0L) {
                    Text(
                        text = formatClock(episode.durationSeconds * 1000L),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Text(
                    text = if (episode.isDownloaded) "محفوظ" else "تشغيل مباشر عبر الإنترنت",
                    color = if (episode.isDownloaded) MasarColors.BeigeLight else MasarColors.EmeraldBright,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (episode.isDownloaded) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        // Direct instant play over Wi-Fi (no download needed)
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MasarColors.EmeraldPrimary)
                .pressScaleClickable(onClick = onPlay),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.PlayArrow,
                contentDescription = "تشغيل مباشر",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.width(6.dp))
        // Optional download/delete control for offline road listening
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.background)
                .pressScaleClickable(onClick = onDownloadToggle),
            contentAlignment = Alignment.Center
        ) {
            when {
                progress != null -> {
                    CircularProgressIndicator(
                        progress = { progress },
                        color = MasarColors.BeigeWarm,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(28.dp)
                    )
                }
                episode.isDownloaded -> {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = "حذف النسخة المحفوظة",
                        tint = MasarColors.BeigeWarm,
                        modifier = Modifier.size(21.dp)
                    )
                }
                else -> {
                    Icon(
                        Icons.Rounded.Download,
                        contentDescription = "تنزيل للاستماع بدون إنترنت",
                        tint = MasarColors.EmeraldBright,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AddCustomFeedDialog(
    statusMessage: String?,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var url by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة بودكاست عبر رابط تغذية", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    placeholder = { Text("الصق رابط التغذية الصوتية هنا") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!statusMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MasarColors.BeigeWarm
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(url) },
                enabled = url.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = MasarColors.EmeraldPrimary)
            ) {
                Text("إضافة")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullAudioPlayerSheet(
    state: AudioPlaybackState,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipBy: (Long) -> Unit,
    onSpeedChanged: (Float) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val speeds = listOf(0.75f to "٠.٧٥×", 1.0f to "١×", 1.25f to "١.٢٥×", 1.5f to "١.٥×", 2.0f to "٢×")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0E1311)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MediaLogoImage(
                url = state.artworkUrl,
                contentDescription = state.title,
                modifier = Modifier.size(180.dp),
                cornerRadius = 26.dp
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = state.title,
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = state.subtitle,
                color = MasarColors.BeigeWarm,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(16.dp))
            SoundwaveVisualizer(
                isPlaying = state.isPlaying,
                barCount = 13,
                modifier = Modifier.width(160.dp).height(34.dp)
            )
            Spacer(Modifier.height(16.dp))

            if (!state.isLive) {
                val max = state.durationMs.coerceAtLeast(1L)
                val fraction = (state.positionMs.toFloat() / max.toFloat()).coerceIn(0f, 1f)
                Slider(
                    value = fraction,
                    onValueChange = { f -> onSeekTo((f * max).toLong()) },
                    colors = SliderDefaults.colors(
                        thumbColor = MasarColors.BeigeWarm,
                        activeTrackColor = MasarColors.EmeraldBright,
                        inactiveTrackColor = Color.White.copy(0.2f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(formatClock(state.positionMs), color = Color.White, style = MaterialTheme.typography.labelMedium)
                    Text(formatClock(state.durationMs), color = MasarColors.BeigeLight, style = MaterialTheme.typography.labelMedium)
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                if (!state.isLive) {
                    IconButton(onClick = { onSkipBy(-15_000L) }) {
                        Icon(Icons.Rounded.Replay10, contentDescription = "رجوع ١٥ ثانية", tint = Color.White, modifier = Modifier.size(34.dp))
                    }
                }
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(MasarColors.EmeraldPrimary)
                        .pressScaleClickable(onClick = onTogglePlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (state.isPlaying) "إيقاف" else "تشغيل",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }
                if (!state.isLive) {
                    IconButton(onClick = { onSkipBy(30_000L) }) {
                        Icon(Icons.Rounded.Forward30, contentDescription = "تقديم ٣٠ ثانية", tint = Color.White, modifier = Modifier.size(34.dp))
                    }
                }
            }

            if (!state.isLive) {
                Spacer(Modifier.height(18.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    speeds.forEach { (speedVal, label) ->
                        val active = kotlin.math.abs(state.playbackSpeed - speedVal) < 0.05f
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (active) MasarColors.BeigeWarm else Color(0xFF1E2421))
                                .pressScaleClickable { onSpeedChanged(speedVal) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color(0xFF1A160E) else Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
