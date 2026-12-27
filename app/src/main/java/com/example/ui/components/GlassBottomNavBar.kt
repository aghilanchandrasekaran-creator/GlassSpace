package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.MainActivity
import com.example.R
import com.example.model.GlassThemePreset
import com.example.ui.theme.GlassRadius
import com.example.ui.theme.glass

@Composable
fun GlassBottomNavBar(
    activeTab: String,
    activePreset: GlassThemePreset,
    onSelectTab: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.glass
    val animatedAccent by animateColorAsState(
        targetValue = activePreset.accentColor(palette.isLight),
        animationSpec = tween(180),
        label = "bottom_nav_accent",
    )

    if (palette.isClassicUi) {
        val navShape = remember { RoundedCornerShape(24.dp) }
        val borderColor = activePreset.borderColor(palette.isLight, isClassicUi = true).copy(alpha = 0.55f)
        Box(
            modifier = modifier
                .fillMaxWidth()
                .background(palette.canvasBackground)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .clip(navShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                palette.glassSheenTop.copy(alpha = if (palette.isLight) 0.5f else 0.14f),
                                palette.dockBackground,
                            )
                        )
                    )
                    .border(1.dp, borderColor, navShape)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassNavTabItem(
                    label = stringResource(R.string.nav_tasks),
                    iconRes = R.drawable.ic_ui_tasks,
                    selected = activeTab == MainActivity.TAB_TASKS,
                    accentColor = animatedAccent,
                    onClick = { onSelectTab(MainActivity.TAB_TASKS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_tab_tasks"),
                )
                GlassNavTabItem(
                    label = stringResource(R.string.nav_habits),
                    iconRes = R.drawable.ic_ui_repeat,
                    selected = activeTab == MainActivity.TAB_HABITS,
                    accentColor = animatedAccent,
                    onClick = { onSelectTab(MainActivity.TAB_HABITS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_tab_habits"),
                )
            }
        }
        return
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.dockBackground),
    ) {
        HorizontalDivider(
            thickness = 0.5.dp,
            color = palette.glassBorderSubtle,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassNavTabItem(
                    label = stringResource(R.string.nav_tasks),
                    iconRes = R.drawable.ic_ui_tasks,
                    selected = activeTab == MainActivity.TAB_TASKS,
                    accentColor = animatedAccent,
                    onClick = { onSelectTab(MainActivity.TAB_TASKS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_tab_tasks"),
                )
                GlassNavTabItem(
                    label = stringResource(R.string.nav_habits),
                    iconRes = R.drawable.ic_ui_repeat,
                    selected = activeTab == MainActivity.TAB_HABITS,
                    accentColor = animatedAccent,
                    onClick = { onSelectTab(MainActivity.TAB_HABITS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_tab_habits"),
                )
            }
        }
    }
}

@Composable
private fun GlassNavTabItem(
    label: String,
    iconRes: Int,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.glass
    val isClassic = palette.isClassicUi
    val pillShape = remember(isClassic) { RoundedCornerShape(if (isClassic) 18.dp else GlassRadius.Small) }
    val bgColor by animateColorAsState(
        targetValue = when {
            selected && isClassic -> accentColor.copy(alpha = 0.18f)
            selected -> accentColor.copy(alpha = 0.12f)
            else -> Color.Transparent
        },
        animationSpec = tween(180),
        label = "nav_tab_bg_$label",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) accentColor else palette.textMuted,
        animationSpec = tween(180),
        label = "nav_tab_content_$label",
    )

    Row(
        modifier = modifier
            .height(48.dp)
            .clip(pillShape)
            .background(bgColor)
            .then(
                if (isClassic && selected) {
                    Modifier.border(1.dp, accentColor.copy(alpha = 0.48f), pillShape)
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(19.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
