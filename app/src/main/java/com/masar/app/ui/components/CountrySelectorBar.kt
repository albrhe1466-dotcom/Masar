package com.masar.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.masar.app.domain.model.Country
import com.masar.app.domain.model.SupportedCountries
import com.masar.app.ui.theme.MasarColors

@Composable
fun CountrySelectorBar(
    selectedCountryCode: String,
    onCountrySelected: (Country) -> Unit,
    modifier: Modifier = Modifier
) {
    val countries = SupportedCountries.all
    val listState = rememberLazyListState()
    val selectedIndex = countries.indexOfFirst { it.code == selectedCountryCode.lowercase() }.coerceAtLeast(0)

    LaunchedEffect(selectedIndex) {
        runCatching {
            listState.animateScrollToItem(index = (selectedIndex - 1).coerceAtLeast(0))
        }
    }

    LazyRow(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        itemsIndexed(countries, key = { _, item -> item.code }) { _, country ->
            val isSelected = country.code.equals(selectedCountryCode, ignoreCase = true)
            CountryPill(
                country = country,
                isSelected = isSelected,
                onClick = { onCountrySelected(country) }
            )
        }
    }
}

@Composable
private fun CountryPill(
    country: Country,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.05f else 0.98f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "country_scale"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isSelected) 1.8.dp else 1.dp,
        animationSpec = tween(220),
        label = "country_border"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) MasarColors.BeigeWarm else MaterialTheme.colorScheme.outline,
        animationSpec = tween(220),
        label = "country_border_color"
    )
    val textColor by animateColorAsState(
        targetValue = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(220),
        label = "country_text_color"
    )

    val backgroundBrush = if (isSelected) {
        Brush.horizontalGradient(listOf(MasarColors.EmeraldDeep, MasarColors.EmeraldPrimary))
    } else {
        Brush.horizontalGradient(
            listOf(
                MaterialTheme.colorScheme.surfaceVariant,
                MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }

    Row(
        modifier = Modifier
            .scale(scale)
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .background(backgroundBrush)
            .border(borderWidth, borderColor, RoundedCornerShape(50))
            .pressScaleClickable(pressedScale = 0.93f, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(country.flagResId),
            contentDescription = country.arabicName,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(28.dp)
                .height(19.dp)
                .clip(RoundedCornerShape(4.dp))
                .border(0.6.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(4.dp))
        )
        Spacer(Modifier.width(9.dp))
        Text(
            text = country.shortArabicName,
            color = textColor,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}
