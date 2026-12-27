package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GlassThemePreset
import com.example.model.StrikeoutStyle
import com.example.model.WidgetCornerStyle
import com.example.ui.theme.GlassRadius
import com.example.ui.theme.glass

@Composable
fun CustomizeSectionCard(
    selectedTheme: GlassThemePreset,
    isLightMode: Boolean,
    widgetTransparency: Int,
    minimizedCornerStyle: WidgetCornerStyle,
    expandedCornerStyle: WidgetCornerStyle,
    strikeoutStyle: StrikeoutStyle,
    completionCelebrationEnabled: Boolean,
    strikeoutVibrationEnabled: Boolean,
    completionSoundEnabled: Boolean,
    isScrubbingTransparency: Boolean,
    chromeAlpha: Float,
    onSetLightMode: (Boolean) -> Unit,
    onSelectTheme: (GlassThemePreset) -> Unit,
    onSelectTransparency: (Int) -> Unit,
    onTransparencyScrubChanged: (Boolean, Int) -> Unit,
    onTransparencyBoundsYChanged: (Float) -> Unit,
    onSelectMinimizedCornerStyle: (WidgetCornerStyle) -> Unit,
    onSelectExpandedCornerStyle: (WidgetCornerStyle) -> Unit,
    onSelectStrikeoutStyle: (StrikeoutStyle) -> Unit,
    onToggleCompletionCelebration: (Boolean) -> Unit,
    onToggleStrikeoutVibration: (Boolean) -> Unit,
    onToggleCompletionSound: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.glass
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    var editingMinimizedCorners by rememberSaveable { mutableStateOf(true) }

    val animatedAccent by animateColorAsState(
        targetValue = selectedTheme.accentColor(isLightMode),
        animationSpec = tween(180),
        label = "customize_accent",
    )
    val cardShape = remember { RoundedCornerShape(GlassRadius.Medium) }
    val modeName = stringResource(if (isLightMode) R.string.customize_mode_light else R.string.customize_mode_dark)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(cardShape)
            .background(
                if (palette.isClassicUi) {
                    Brush.verticalGradient(
                        colors = listOf(
                            palette.glassSheenTop.copy(alpha = (if (palette.isLight) 0.5f else 0.14f) * chromeAlpha),
                            palette.glassSurface.copy(alpha = chromeAlpha),
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            palette.surface.copy(alpha = chromeAlpha),
                            palette.surface.copy(alpha = chromeAlpha),
                        )
                    )
                }
            )
            .border(
                width = if (palette.isClassicUi) 1.dp else 0.75.dp,
                color = if (palette.isClassicUi) {
                    selectedTheme.borderColor(isLightMode, isClassicUi = true).copy(alpha = 0.5f * chromeAlpha)
                } else {
                    palette.glassBorderSubtle.copy(alpha = palette.glassBorderSubtle.alpha * chromeAlpha)
                },
                shape = cardShape,
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { alpha = chromeAlpha }
                .heightIn(min = 60.dp)
                .clickable(enabled = !isScrubbingTransparency) { isExpanded = !isExpanded }
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("customize_section_toggle"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(GlassRadius.Small))
                    .background(
                        if (palette.isClassicUi) animatedAccent.copy(alpha = 0.16f) else palette.pillBackground
                    )
                    .then(
                        if (palette.isClassicUi) {
                            Modifier.border(
                                0.9.dp,
                                animatedAccent.copy(alpha = 0.48f),
                                RoundedCornerShape(GlassRadius.Small),
                            )
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_ui_tune),
                    contentDescription = null,
                    tint = if (palette.isClassicUi) animatedAccent else palette.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
            ) {
                Text(
                    text = stringResource(R.string.section_customize),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(
                        R.string.customize_summary_format,
                        modeName,
                        selectedTheme.displayName,
                        widgetTransparency,
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                painter = painterResource(
                    if (isExpanded) R.drawable.ic_ui_expand_less else R.drawable.ic_ui_expand_more
                ),
                contentDescription = stringResource(
                    if (isExpanded) R.string.customize_collapse_cd else R.string.customize_expand_cd
                ),
                tint = palette.textMuted,
                modifier = Modifier.size(20.dp),
            )
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                expandVertically(tween(220, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(140, easing = FastOutSlowInEasing)) +
                shrinkVertically(tween(180, easing = FastOutSlowInEasing)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
            ) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = palette.glassBorderSubtle.copy(alpha = palette.glassBorderSubtle.alpha * chromeAlpha),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .graphicsLayer { alpha = chromeAlpha },
                ) {
                    AppearanceModeSelector(
                        isLightMode = isLightMode,
                        accentColor = animatedAccent,
                        onSetLightMode = onSetLightMode,
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Column(modifier = Modifier.graphicsLayer { alpha = chromeAlpha }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.customize_color_theme),
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                        )
                        Text(
                            text = stringResource(R.string.customize_icon_syncs),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    ThemePresetStrip(
                        selectedTheme = selectedTheme,
                        onSelectTheme = onSelectTheme,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Box(modifier = Modifier.padding(horizontal = 6.dp)) {
                    WidgetTransparencyControl(
                        transparencyPercent = widgetTransparency,
                        accentColor = animatedAccent,
                        isScrubbing = isScrubbingTransparency,
                        onScrubStateChanged = onTransparencyScrubChanged,
                        onSelectTransparency = onSelectTransparency,
                        onBoundsYChanged = onTransparencyBoundsYChanged,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .graphicsLayer { alpha = chromeAlpha },
                ) {
                    Text(
                        text = stringResource(R.string.customize_edge_sharpness),
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(GlassRadius.Small))
                            .background(palette.surfaceVariant)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        CornerTargetTab(
                            label = stringResource(R.string.customize_minimized),
                            selected = editingMinimizedCorners,
                            accentColor = animatedAccent,
                            onClick = { editingMinimizedCorners = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("corner_target_minimized"),
                        )
                        CornerTargetTab(
                            label = stringResource(R.string.customize_maximized),
                            selected = !editingMinimizedCorners,
                            accentColor = animatedAccent,
                            onClick = { editingMinimizedCorners = false },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("corner_target_maximized"),
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    val activeCornerStyle = if (editingMinimizedCorners) {
                        minimizedCornerStyle
                    } else {
                        expandedCornerStyle
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        WidgetCornerStyle.entries.forEach { corner ->
                            CornerStylePill(
                                cornerStyle = corner,
                                isSelected = corner == activeCornerStyle,
                                accentColor = animatedAccent,
                                onClick = {
                                    if (editingMinimizedCorners) {
                                        onSelectMinimizedCornerStyle(corner)
                                    } else {
                                        onSelectExpandedCornerStyle(corner)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = stringResource(R.string.customize_strikeout_style),
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StrikeoutStyle.entries.forEach { strike ->
                            StrikeoutStylePill(
                                strikeStyle = strike,
                                isSelected = strike == strikeoutStyle,
                                accentColor = animatedAccent,
                                onClick = { onSelectStrikeoutStyle(strike) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(thickness = 0.5.dp, color = palette.glassBorderSubtle)
                    Spacer(modifier = Modifier.height(6.dp))

                    val badgeText = selectedTheme.badgeTextColor(isLightMode)

                    CustomizeToggleRow(
                        iconRes = if (completionSoundEnabled) {
                            R.drawable.ic_ui_volume_up
                        } else {
                            R.drawable.ic_ui_volume_off
                        },
                        title = stringResource(R.string.customize_sound_title),
                        subtitle = stringResource(
                            if (completionSoundEnabled) R.string.customize_sound_subtitle
                            else R.string.customize_sound_muted_subtitle
                        ),
                        enabled = completionSoundEnabled,
                        accentColor = animatedAccent,
                        badgeTextColor = badgeText,
                        switchTestTag = "toggle_completion_sound",
                        onToggle = onToggleCompletionSound,
                    )

                    CustomizeToggleRow(
                        iconRes = R.drawable.ic_ui_vibration,
                        title = stringResource(R.string.customize_vibration_title),
                        subtitle = stringResource(R.string.customize_vibration_subtitle),
                        enabled = strikeoutVibrationEnabled,
                        accentColor = animatedAccent,
                        badgeTextColor = badgeText,
                        switchTestTag = "toggle_strikeout_vibration",
                        onToggle = onToggleStrikeoutVibration,
                    )

                    CustomizeToggleRow(
                        iconRes = R.drawable.ic_ui_auto_awesome,
                        title = stringResource(R.string.customize_celebration_title),
                        subtitle = stringResource(R.string.customize_celebration_subtitle),
                        enabled = completionCelebrationEnabled,
                        accentColor = animatedAccent,
                        badgeTextColor = badgeText,
                        switchTestTag = "toggle_completion_celebration",
                        onToggle = onToggleCompletionCelebration,
                    )
                }
            }
        }
    }
}
