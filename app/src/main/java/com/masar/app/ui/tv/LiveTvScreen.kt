package com.masar.app.ui.tv

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.masar.app.domain.model.Country
import com.masar.app.domain.model.TvChannel
import com.masar.app.ui.components.CountrySelectorBar
import com.masar.app.ui.components.LiveBadge
import com.masar.app.ui.components.MediaLogoImage
import com.masar.app.ui.components.ShimmerBox
import com.masar.app.ui.components.pressScaleClickable
import com.masar.app.ui.theme.MasarColors

@Composable
fun LiveTvScreen(
    uiState: LiveTvUiState,
    onCountrySelected: (Country) -> Unit,
    onCategorySelected: (String) -> Unit,
    onChannelClicked: (TvChannel, List<TvChannel>) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        // Brand top strip inspired by the reference dashboard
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
                    imageVector = Icons.Rounded.LiveTv,
                    contentDescription = "البث المباشر",
                    tint = MasarColors.BeigeLight,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "مسار • البث المباشر",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = uiState.selectedCountry.shortArabicName,
                color = MasarColors.BeigeLight,
                style = MaterialTheme.typography.labelLarge
            )
        }

        // Animated country selector with custom vector flags
        CountrySelectorBar(
            selectedCountryCode = uiState.selectedCountry.code,
            onCountrySelected = onCountrySelected
        )

        // Category chips
        if (uiState.categories.size > 2) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(uiState.categories) { category ->
                    val active = category == uiState.selectedCategory
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (active) MasarColors.BeigeWarm
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .pressScaleClickable { onCategorySelected(category) }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = category,
                            color = if (active) Color(0xFF1A160E) else MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        AnimatedContent(
            targetState = Triple(uiState.selectedCountry.code, uiState.isLoading, uiState.selectedCategory),
            transitionSpec = {
                (fadeIn() + slideInHorizontally { it / 12 }) togetherWith
                    (fadeOut() + slideOutHorizontally { -it / 12 })
            },
            label = "tv_country_transition",
            modifier = Modifier.weight(1f)
        ) { (_, loading, _) ->
            val list = uiState.filteredChannels
            when {
                loading && list.isEmpty() -> {
                    ShimmerChannelList()
                }
                uiState.errorArabic != null && list.isEmpty() -> {
                    TvErrorState(message = uiState.errorArabic, onRetry = onRetry)
                }
                list.isEmpty() -> {
                    TvErrorState(
                        message = "لا توجد قنوات متاحة في هذا التصنيف حالياً",
                        onRetry = onRetry
                    )
                }
                else -> {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val columns = when {
                            maxWidth >= 900.dp -> 3
                            maxWidth >= 600.dp -> 2
                            else -> 1
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = 120.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Featured Hero Live Card (matching reference UI composition)
                            item(span = { GridItemSpan(maxLineSpan) }, key = "hero_${list.first().id}") {
                                FeaturedChannelCard(
                                    channel = list.first(),
                                    onClick = { onChannelClicked(list.first(), list) }
                                )
                            }

                            items(
                                items = list.drop(1),
                                key = { it.id }
                            ) { channel ->
                                ChannelCard(
                                    channel = channel,
                                    onClick = { onChannelClicked(channel, list) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturedChannelCard(
    channel: TvChannel,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF1F2422), Color(0xFF112A20), Color(0xFF0E1412))
                )
            )
            .border(1.dp, MasarColors.BeigeWarm.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
            .pressScaleClickable(pressedScale = 0.98f, onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MediaLogoImage(
            url = channel.logoUrl,
            contentDescription = channel.nameArabic,
            modifier = Modifier.size(92.dp),
            cornerRadius = 18.dp
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiveBadge()
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MasarColors.EmeraldDeep.copy(alpha = 0.85f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = channel.categoryArabic,
                        color = MasarColors.BeigeLight,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = channel.nameArabic,
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "اضغط لفتح البث المباشر بملء الشاشة",
                color = MasarColors.BeigeWarm,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(MasarColors.EmeraldPrimary),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "تشغيل القناة",
                tint = Color.White,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
private fun ChannelCard(
    channel: TvChannel,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
            .pressScaleClickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MediaLogoImage(
            url = channel.logoUrl,
            contentDescription = channel.nameArabic,
            modifier = Modifier.size(66.dp),
            cornerRadius = 14.dp
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = channel.nameArabic,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiveBadge(compact = true)
                Text(
                    text = channel.categoryArabic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1
                )
            }
        }
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(MasarColors.EmeraldDeep.copy(alpha = 0.9f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "تشغيل",
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun ShimmerChannelList() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ShimmerBox(modifier = Modifier.fillMaxWidth().height(124.dp), cornerRadius = 22.dp)
        repeat(5) {
            ShimmerBox(modifier = Modifier.fillMaxWidth().height(90.dp), cornerRadius = 18.dp)
        }
    }
}

@Composable
private fun TvErrorState(message: String, onRetry: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Rounded.LiveTv,
                contentDescription = null,
                tint = MasarColors.BeigeWarm,
                modifier = Modifier.size(56.dp)
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = message,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = MasarColors.EmeraldPrimary),
                shape = RoundedCornerShape(50)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("إعادة المحاولة", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
