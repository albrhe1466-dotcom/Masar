package com.masar.app.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.masar.app.BuildConfig
import com.masar.app.domain.model.BufferProfile
import com.masar.app.domain.model.SupportedCountries
import com.masar.app.domain.model.ThemeMode
import com.masar.app.domain.model.UpdateStatus
import com.masar.app.domain.model.UserSettings
import com.masar.app.domain.model.VideoQuality
import com.masar.app.ui.components.pressScaleClickable
import com.masar.app.ui.theme.MasarColors

@Composable
fun SettingsScreen(
    settings: UserSettings,
    storageStats: StorageStats,
    updateStatus: UpdateStatus,
    onVideoQualityChanged: (VideoQuality) -> Unit,
    onFontScaleChanged: (Float) -> Unit,
    onThemeModeChanged: (ThemeMode) -> Unit,
    onAutoPlayChanged: (Boolean) -> Unit,
    onClearCache: () -> Unit,
    onBufferProfileChanged: (BufferProfile) -> Unit,
    onKeepScreenOnChanged: (Boolean) -> Unit,
    onDefaultCountryChanged: (String) -> Unit,
    onCheckUpdates: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showCountryDialog by remember { mutableStateOf(false) }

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
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = "الإعدادات",
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "الإعدادات",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            val columns = if (maxWidth >= 720.dp) 2 else 1
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 120.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Widget 1: Video Quality — STRICTLY ONLY "1080p HD" and "720p"
                item {
                    SettingsCard(
                        icon = Icons.Rounded.HighQuality,
                        title = "دقة الفيديو",
                        subtitle = "اختر دقة البث المباشر المناسبة لشاشتك"
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listOf(VideoQuality.HD_1080P, VideoQuality.HD_720P).forEach { quality ->
                                val active = settings.videoQuality == quality
                                OptionChip(
                                    label = quality.label,
                                    selected = active,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onVideoQualityChanged(quality) }
                                )
                            }
                        }
                    }
                }

                // Widget 2: Font Size slider
                item {
                    val percent = (settings.fontScale * 100).toInt()
                    SettingsCard(
                        icon = Icons.Rounded.FormatSize,
                        title = "حجم الخط",
                        subtitle = "الحجم الحالي: $percent%"
                    ) {
                        Slider(
                            value = settings.fontScale,
                            onValueChange = onFontScaleChanged,
                            valueRange = 0.85f..1.35f,
                            steps = 9,
                            colors = SliderDefaults.colors(
                                thumbColor = MasarColors.BeigeWarm,
                                activeTrackColor = MasarColors.EmeraldBright,
                                inactiveTrackColor = MaterialTheme.colorScheme.outline
                            )
                        )
                    }
                }

                // Widget 3: Theme & Brightness
                item {
                    SettingsCard(
                        icon = Icons.Rounded.Brightness6,
                        title = "المظهر والسطوع",
                        subtitle = "التبديل بين الوضع الليلي والنهاري والتلقائي"
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                OptionChip(
                                    label = mode.labelArabic,
                                    selected = settings.themeMode == mode,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onThemeModeChanged(mode) }
                                )
                            }
                        }
                    }
                }

                // Widget 4: Auto-Play
                item {
                    SettingsToggleCard(
                        icon = Icons.Rounded.PlayCircle,
                        title = "التشغيل التلقائي",
                        subtitle = "استئناف آخر قناة أو إذاعة تلقائياً عند فتح مسار",
                        checked = settings.autoPlayEnabled,
                        onCheckedChange = onAutoPlayChanged
                    )
                }

                // Widget 5: Cache & Saved Podcasts
                item {
                    val podcastsMb = formatMegabytes(storageStats.downloadedPodcastsBytes)
                    val cacheMb = formatMegabytes(storageStats.tempCacheBytes)
                    SettingsCard(
                        icon = Icons.Rounded.Storage,
                        title = "التخزين المؤقت والتنزيلات",
                        subtitle = "البودكاست المحفوظ: $podcastsMb م.ب  •  الذاكرة المؤقتة: $cacheMb م.ب"
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Button(
                                onClick = onClearCache,
                                colors = ButtonDefaults.buttonColors(containerColor = MasarColors.EmeraldPrimary),
                                shape = RoundedCornerShape(50)
                            ) {
                                Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("مسح الذاكرة المؤقتة", fontWeight = FontWeight.Bold)
                            }
                            if (!storageStats.clearedNoticeArabic.isNullOrBlank()) {
                                Text(
                                    text = storageStats.clearedNoticeArabic,
                                    color = MasarColors.BeigeWarm,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }

                // Widget 6: Loading & Buffer Speed
                item {
                    SettingsCard(
                        icon = Icons.Rounded.Speed,
                        title = "سرعة التحميل والتخزين",
                        subtitle = settings.bufferProfile.descArabic
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BufferProfile.entries.forEach { profile ->
                                OptionChip(
                                    label = profile.labelArabic,
                                    selected = settings.bufferProfile == profile,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onBufferProfileChanged(profile) }
                                )
                            }
                        }
                    }
                }

                // Widget 7: Keep Screen On
                item {
                    SettingsToggleCard(
                        icon = Icons.Rounded.ScreenLockPortrait,
                        title = "إبقاء الشاشة مضاءة",
                        subtitle = "منع انطفاء أو خفوت الشاشة أثناء مشاهدة البث المباشر",
                        checked = settings.keepScreenOn,
                        onCheckedChange = onKeepScreenOnChanged
                    )
                }

                // Widget 8: Default Country
                item {
                    val selectedCountry = SupportedCountries.fromCode(settings.defaultCountryCode)
                    SettingsCard(
                        icon = Icons.Rounded.Public,
                        title = "البلد الافتراضي",
                        subtitle = "البلد الذي يُفتح تلقائياً عند تشغيل التطبيق"
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.background)
                                .border(1.dp, MasarColors.BeigeWarm.copy(0.4f), RoundedCornerShape(14.dp))
                                .pressScaleClickable { showCountryDialog = true }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(selectedCountry.flagResId),
                                    contentDescription = selectedCountry.arabicName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .width(32.dp)
                                        .height(22.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = selectedCountry.arabicName,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "تغيير",
                                color = MasarColors.BeigeWarm,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Subtle footer with version and update check
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "الإصدار ${BuildConfig.VERSION_NAME}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
                                .pressScaleClickable(enabled = updateStatus !is UpdateStatus.Checking) {
                                    onCheckUpdates()
                                }
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (updateStatus is UpdateStatus.Checking) {
                                CircularProgressIndicator(
                                    color = MasarColors.BeigeWarm,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = MasarColors.BeigeWarm,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "التحقق من التحديثات",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        Spacer(Modifier.height(8.dp))
                        when (updateStatus) {
                            is UpdateStatus.UpToDate -> Text(
                                "أنت تستخدم أحدث إصدار من مسار",
                                color = MasarColors.EmeraldBright,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            is UpdateStatus.UpdateAvailable -> {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        "يتوفر إصدار جديد: ${updateStatus.latestVersion}",
                                        color = MasarColors.BeigeLight,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    TextButton(
                                        onClick = {
                                            val target = updateStatus.apkUrl ?: updateStatus.releaseUrl
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)))
                                            }
                                        }
                                    ) {
                                        Text("تنزيل التحديث الآن", color = MasarColors.EmeraldBright, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            is UpdateStatus.Error -> Text(
                                updateStatus.messageArabic,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelMedium
                            )
                            else -> Unit
                        }
                    }
                }
            }
        }
    }

    if (showCountryDialog) {
        AlertDialog(
            onDismissRequest = { showCountryDialog = false },
            title = { Text("اختر البلد الافتراضي", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SupportedCountries.all.forEach { country ->
                        val active = country.code == settings.defaultCountryCode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) MasarColors.EmeraldSubtle else Color.Transparent)
                                .pressScaleClickable {
                                    onDefaultCountryChanged(country.code)
                                    showCountryDialog = false
                                }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(country.flagResId),
                                contentDescription = country.arabicName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(30.dp)
                                    .height(20.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = country.arabicName,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCountryDialog = false }) { Text("إغلاق") }
            }
        )
    }
}

@Composable
private fun SettingsCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(0.65f), RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MasarColors.EmeraldDeep),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MasarColors.BeigeLight, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        content()
    }
}

@Composable
private fun SettingsToggleCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(0.65f), RoundedCornerShape(20.dp))
            .pressScaleClickable(pressedScale = 0.985f) { onCheckedChange(!checked) }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MasarColors.EmeraldDeep),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = MasarColors.BeigeLight, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = MasarColors.EmeraldPrimary,
                uncheckedThumbColor = MasarColors.BeigeWarm
            )
        )
    }
}

@Composable
private fun OptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) MasarColors.EmeraldPrimary else MaterialTheme.colorScheme.background)
            .border(
                if (selected) 1.5.dp else 1.dp,
                if (selected) MasarColors.BeigeWarm else MaterialTheme.colorScheme.outline,
                RoundedCornerShape(14.dp)
            )
            .pressScaleClickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

private fun formatMegabytes(bytes: Long): String {
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return "%.1f".format(mb)
}
