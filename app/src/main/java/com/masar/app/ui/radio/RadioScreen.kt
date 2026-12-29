package com.masar.app.ui.radio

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masar.app.domain.model.Country
import com.masar.app.domain.model.FmPreset
import com.masar.app.domain.model.RadioStation
import com.masar.app.player.AudioPlaybackState
import com.masar.app.player.AudioSourceType
import com.masar.app.radio.FmHardwareTier
import com.masar.app.radio.FmRadioHardwareController
import com.masar.app.radio.FmTunerState
import com.masar.app.ui.components.CountrySelectorBar
import com.masar.app.ui.components.LiveBadge
import com.masar.app.ui.components.MediaLogoImage
import com.masar.app.ui.components.ShimmerBox
import com.masar.app.ui.components.SoundwaveVisualizer
import com.masar.app.ui.components.pressScaleClickable
import com.masar.app.ui.theme.MasarColors

@Composable
fun RadioScreen(
    uiState: RadioUiState,
    audioState: AudioPlaybackState,
    fmState: FmTunerState,
    onModeChanged: (RadioMode) -> Unit,
    onCountrySelected: (Country) -> Unit,
    onStationClicked: (RadioStation) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onRetryAudio: () -> Unit,
    onRetryList: () -> Unit,
    onFmTune: (Float) -> Unit,
    onFmStep: (Float) -> Unit,
    onFmSeek: (Boolean) -> Unit,
    onFmPresetClick: (FmPreset) -> Unit,
    onLaunchVendorFm: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        // Header + segmented switcher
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
                Icon(
                    imageVector = Icons.Rounded.Radio,
                    contentDescription = "الراديو المباشر",
                    tint = MasarColors.BeigeLight,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "راديو مسار",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.28f))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                RadioMode.entries.forEach { mode ->
                    val active = uiState.mode == mode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (active) MasarColors.BeigeWarm else Color.Transparent)
                            .pressScaleClickable { onModeChanged(mode) }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = mode.labelArabic,
                            color = if (active) Color(0xFF1A160E) else Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Country selector with custom vector flags
        CountrySelectorBar(
            selectedCountryCode = uiState.selectedCountry.code,
            onCountrySelected = onCountrySelected
        )

        AnimatedContent(
            targetState = uiState.mode,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "radio_mode_switch",
            modifier = Modifier.weight(1f)
        ) { mode ->
            when (mode) {
                RadioMode.INTERNET -> {
                    InternetRadioContent(
                        uiState = uiState,
                        audioState = audioState,
                        onStationClicked = onStationClicked,
                        onTogglePlayPause = onTogglePlayPause,
                        onNext = onNext,
                        onPrev = onPrev,
                        onRetryAudio = onRetryAudio,
                        onRetryList = onRetryList
                    )
                }
                RadioMode.FM_TUNER -> {
                    FmTunerContent(
                        fmState = fmState,
                        presets = uiState.fmPresets,
                        onFmTune = onFmTune,
                        onFmStep = onFmStep,
                        onFmSeek = onFmSeek,
                        onPresetClick = onFmPresetClick,
                        onLaunchVendorFm = onLaunchVendorFm
                    )
                }
            }
        }
    }
}

@Composable
private fun InternetRadioContent(
    uiState: RadioUiState,
    audioState: AudioPlaybackState,
    onStationClicked: (RadioStation) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onRetryAudio: () -> Unit,
    onRetryList: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Active radio hero banner with 60fps animated soundwave equalizer
        if (audioState.sourceType == AudioSourceType.RADIO) {
            RadioNowPlayingBanner(
                state = audioState,
                onTogglePlayPause = onTogglePlayPause,
                onNext = onNext,
                onPrev = onPrev,
                onRetry = onRetryAudio
            )
        }

        when {
            uiState.isLoading && uiState.stations.isEmpty() -> {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    repeat(6) {
                        ShimmerBox(modifier = Modifier.fillMaxWidth().height(84.dp), cornerRadius = 18.dp)
                    }
                }
            }
            uiState.errorArabic != null && uiState.stations.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(uiState.errorArabic, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = onRetryList,
                            colors = ButtonDefaults.buttonColors(containerColor = MasarColors.EmeraldPrimary),
                            shape = RoundedCornerShape(50)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("إعادة المحاولة")
                        }
                    }
                }
            }
            else -> {
                BoxWithConstraints(modifier = Modifier.weight(1f)) {
                    val columns = if (maxWidth >= 700.dp) 2 else 1
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(uiState.stations, key = { it.uuid }) { station ->
                            val isActive = audioState.sourceType == AudioSourceType.RADIO &&
                                audioState.itemId == station.uuid
                            RadioStationCard(
                                station = station,
                                isActive = isActive,
                                isPlaying = isActive && audioState.isPlaying,
                                onClick = { onStationClicked(station) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RadioNowPlayingBanner(
    state: AudioPlaybackState,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(listOf(MasarColors.EmeraldDeep, Color(0xFF101916)))
            )
            .border(1.dp, MasarColors.BeigeWarm.copy(0.45f), RoundedCornerShape(22.dp))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MediaLogoImage(
                url = state.artworkUrl,
                contentDescription = state.title,
                modifier = Modifier.size(66.dp),
                cornerRadius = 16.dp
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                LiveBadge(compact = true)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = state.title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = state.subtitle,
                    color = MasarColors.BeigeLight,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1
                )
            }
            SoundwaveVisualizer(
                isPlaying = state.isPlaying,
                barCount = 9,
                modifier = Modifier
                    .width(66.dp)
                    .height(38.dp)
            )
        }

        if (state.errorArabic != null) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = state.errorArabic,
                    color = Color(0xFFFFB4AB),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "إعادة المحاولة",
                    color = MasarColors.BeigeLight,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier
                        .pressScaleClickable(onClick = onRetry)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            IconButton(onClick = onPrev) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "السابقة", tint = Color.White, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.width(16.dp))
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .pressScaleClickable(onClick = onTogglePlayPause),
                contentAlignment = Alignment.Center
            ) {
                if (state.isBuffering) {
                    CircularProgressIndicator(
                        color = MasarColors.EmeraldDeep,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(26.dp)
                    )
                } else {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (state.isPlaying) "إيقاف" else "تشغيل",
                        tint = MasarColors.EmeraldDeep,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            Spacer(Modifier.width(16.dp))
            IconButton(onClick = onNext) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "التالية", tint = Color.White, modifier = Modifier.size(30.dp))
            }
        }
    }
}

@Composable
private fun RadioStationCard(
    station: RadioStation,
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (isActive) MasarColors.EmeraldSubtle else MaterialTheme.colorScheme.surfaceVariant
            )
            .border(
                if (isActive) 1.6.dp else 1.dp,
                if (isActive) MasarColors.BeigeWarm else MaterialTheme.colorScheme.outline.copy(0.6f),
                RoundedCornerShape(18.dp)
            )
            .pressScaleClickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MediaLogoImage(
            url = station.logoUrl,
            contentDescription = station.nameArabic,
            modifier = Modifier.size(58.dp),
            cornerRadius = 14.dp
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = station.nameArabic,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isActive) {
                    LiveBadge(compact = true)
                }
                Text(
                    text = station.tagsArabic.ifBlank { "بث مباشر" },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1
                )
            }
        }
        if (isActive) {
            SoundwaveVisualizer(
                isPlaying = isPlaying,
                barCount = 5,
                modifier = Modifier.width(34.dp).height(24.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MasarColors.EmeraldDeep.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.PlayArrow,
                    contentDescription = "تشغيل الإذاعة",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun FmTunerContent(
    fmState: FmTunerState,
    presets: List<FmPreset>,
    onFmTune: (Float) -> Unit,
    onFmStep: (Float) -> Unit,
    onFmSeek: (Boolean) -> Unit,
    onPresetClick: (FmPreset) -> Unit,
    onLaunchVendorFm: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF0E291E), Color(0xFF0B0E0D)))
                    )
                    .border(1.2.dp, MasarColors.BeigeWarm.copy(0.45f), RoundedCornerShape(24.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MasarColors.EmeraldDeep.copy(alpha = 0.7f))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(
                        Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = MasarColors.BeigeWarm,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = fmState.tier.labelArabic,
                        color = MasarColors.BeigeLight,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    text = "%.1f".format(fmState.frequencyMhz),
                    color = Color.White,
                    fontSize = 54.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "ميجاهرتز",
                    color = MasarColors.BeigeWarm,
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(Modifier.height(12.dp))
                SoundwaveVisualizer(
                    isPlaying = fmState.isTunerActive,
                    barCount = 15,
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(34.dp)
                )

                Spacer(Modifier.height(14.dp))
                Slider(
                    value = fmState.frequencyMhz,
                    onValueChange = onFmTune,
                    valueRange = FmRadioHardwareController.MIN_FREQ..FmRadioHardwareController.MAX_FREQ,
                    colors = SliderDefaults.colors(
                        thumbColor = MasarColors.BeigeWarm,
                        activeTrackColor = MasarColors.EmeraldBright,
                        inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onFmSeek(false) }) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "المحطة السابقة", tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                    TunerStepButton(label = "-٠.١", onClick = { onFmStep(-0.1f) })
                    TunerStepButton(label = "+٠.١", onClick = { onFmStep(0.1f) })
                    IconButton(onClick = { onFmSeek(true) }) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "المحطة التالية", tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = fmState.statusMessageArabic,
                    color = MasarColors.DarkTextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )

                if (fmState.tier == FmHardwareTier.HEAD_UNIT_VENDOR_BRIDGE) {
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onLaunchVendorFm,
                        colors = ButtonDefaults.buttonColors(containerColor = MasarColors.BeigeWarm),
                        shape = RoundedCornerShape(50)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = Color(0xFF1A160E))
                        Spacer(Modifier.width(8.dp))
                        Text("فتح تطبيق راديو السيارة", color = Color(0xFF1A160E), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Text(
                text = "الترددات الشهيرة في هذا البلد",
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        items(presets) { preset ->
            val selected = kotlin.math.abs(fmState.frequencyMhz - preset.frequencyMhz) < 0.05f
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (selected) MasarColors.EmeraldSubtle else MaterialTheme.colorScheme.surfaceVariant)
                    .border(
                        1.dp,
                        if (selected) MasarColors.BeigeWarm else MaterialTheme.colorScheme.outline.copy(0.6f),
                        RoundedCornerShape(16.dp)
                    )
                    .pressScaleClickable { onPresetClick(preset) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = preset.nameArabic,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) MasarColors.BeigeWarm else MasarColors.EmeraldDeep)
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "%.1f ميجاهرتز".format(preset.frequencyMhz),
                        color = if (selected) Color(0xFF1A160E) else Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun TunerStepButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MasarColors.EmeraldPrimary)
            .pressScaleClickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            color = Color.White,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
    }
}
