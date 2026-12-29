package com.masar.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.masar.app.ui.theme.MasarColors

/**
 * Bottom navigation order under RTL layout direction (Right -> Left):
 * 1. Far Right: الرئيسية (Home / Live TV)
 * 2. Second:    بودكاست  (Podcasts)
 * 3. Third:     راديو    (Live Radio)
 * 4. Far Left:  الإعدادات (Settings — white gear icon)
 */
enum class MasarTab(val labelArabic: String, val icon: ImageVector) {
    HOME("الرئيسية", Icons.Rounded.Home),
    PODCASTS("بودكاست", Icons.Rounded.VideoLibrary),
    RADIO("راديو", Icons.Rounded.Radio),
    SETTINGS("الإعدادات", Icons.Rounded.Settings)
}

@Composable
fun MasarBottomBar(
    currentTab: MasarTab,
    onTabSelected: (MasarTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                MasarTab.entries.forEach { tab ->
                    val selected = tab == currentTab
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.16f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "tab_scale_${tab.name}"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = when {
                            selected -> MasarColors.BeigeLight
                            tab == MasarTab.SETTINGS -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        label = "tab_color_${tab.name}"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .pressScaleClickable(pressedScale = 0.92f) { onTabSelected(tab) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .width(if (selected) 58.dp else 44.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (selected) MasarColors.EmeraldDeep else Color.Transparent
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.labelArabic,
                                tint = contentColor,
                                modifier = Modifier
                                    .size(25.dp)
                                    .scale(iconScale)
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = tab.labelArabic,
                            color = contentColor,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
