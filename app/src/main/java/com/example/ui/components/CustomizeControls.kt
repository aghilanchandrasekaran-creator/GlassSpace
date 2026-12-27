package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GlassThemePreset
import com.example.model.StrikeoutStyle
import com.example.model.WidgetCornerStyle
import com.example.ui.theme.GlassRadius
import com.example.ui.theme.glass
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
internal fun AppearanceModeSelector(
    isLightMode: Boolean,
    accentColor: Color,
    onSetLightMode: (Boolean) -> Unit,
) {
    val palette = MaterialTheme.glass
    Text(
        text = stringResource(R.string.customize_appearance_mode),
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
        AppearanceTabPill(
            iconRes = R.drawable.ic_ui_dark_mode,
            label = stringResource(R.string.customize_mode_dark),
            selected = !isLightMode,
            accentColor = accentColor,
            onClick = { onSetLightMode(false) },
            modifier = Modifier
                .weight(1f)
                .testTag("appearance_mode_dark"),
        )
        AppearanceTabPill(
            iconRes = R.drawable.ic_ui_light_mode,
            label = stringResource(R.string.customize_mode_light),
            selected = isLightMode,
            accentColor = accentColor,
            onClick = { onSetLightMode(true) },
            modifier = Modifier
                .weight(1f)
                .testTag("appearance_mode_light"),
        )
    }
}

@Composable
private fun AppearanceTabPill(
    @DrawableRes iconRes: Int,
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.glass
    val bg by animateColorAsState(
        targetValue = if (selected) palette.surface else Color.Transparent,
        animationSpec = tween(160),
        label = "appearance_tab_bg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) accentColor else palette.textSecondary,
        animationSpec = tween(160),
        label = "appearance_tab_text",
    )
    Row(
        modifier = modifier
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (selected) palette.textPrimary else palette.textSecondary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun CustomizeToggleRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    enabled: Boolean,
    accentColor: Color,
    badgeTextColor: Color,
    switchTestTag: String,
    onToggle: (Boolean) -> Unit,
) {
    val palette = MaterialTheme.glass
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(GlassRadius.Small))
            .clickable { onToggle(!enabled) }
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(GlassRadius.Small))
                .background(if (enabled) accentColor.copy(alpha = if (palette.isClassicUi) 0.18f else 0.12f) else palette.pillBackground)
                .then(
                    if (palette.isClassicUi) {
                        Modifier.border(
                            0.85.dp,
                            if (enabled) accentColor.copy(alpha = 0.55f) else palette.pillBorder,
                            RoundedCornerShape(GlassRadius.Small),
                        )
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = if (enabled) accentColor else palette.textMuted,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Switch(
            checked = enabled,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = badgeTextColor,
                checkedTrackColor = accentColor,
                uncheckedThumbColor = palette.textSecondary,
                uncheckedTrackColor = palette.inactiveSwitchTrack,
                uncheckedBorderColor = Color.Transparent,
            ),
            modifier = Modifier.testTag(switchTestTag),
        )
    }
}

@Composable
internal fun WidgetTransparencyControl(
    transparencyPercent: Int,
    accentColor: Color,
    isScrubbing: Boolean,
    onScrubStateChanged: (Boolean, Int) -> Unit,
    onSelectTransparency: (Int) -> Unit,
    onBoundsYChanged: (Float) -> Unit = {},
) {
    val palette = MaterialTheme.glass
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isDragged by interactionSource.collectIsDraggedAsState()
    val activeTouch = isPressed || isDragged

    var sliderPosition by remember { mutableFloatStateOf(transparencyPercent.toFloat()) }
    var lastCommittedStep by remember { mutableIntStateOf(((transparencyPercent + 5) / 10) * 10) }

    LaunchedEffect(transparencyPercent) {
        if (!activeTouch) {
            sliderPosition = transparencyPercent.toFloat()
            lastCommittedStep = ((transparencyPercent + 5) / 10) * 10
        }
    }

    LaunchedEffect(activeTouch) {
        onScrubStateChanged(activeTouch, sliderPosition.roundToInt().coerceIn(0, 100))
    }

    DisposableEffect(Unit) {
        onDispose {
            onScrubStateChanged(false, sliderPosition.roundToInt().coerceIn(0, 100))
        }
    }

    val pillShape = remember { RoundedCornerShape(GlassRadius.Medium) }
    val pillBg by animateColorAsState(
        targetValue = if (isScrubbing) palette.dockBackground else Color.Transparent,
        animationSpec = tween(160),
        label = "transparency_pill_bg",
    )
    val pillBorder by animateColorAsState(
        targetValue = if (isScrubbing) palette.glassBorderSubtle else Color.Transparent,
        animationSpec = tween(160),
        label = "transparency_pill_border",
    )
    val displayPercent = sliderPosition.roundToInt().coerceIn(0, 100)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                onBoundsYChanged(coords.boundsInRoot().center.y)
            }
            .clip(pillShape)
            .background(pillBg)
            .border(1.dp, pillBorder, pillShape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.customize_transparency),
                style = MaterialTheme.typography.labelLarge,
                color = if (isScrubbing) palette.textPrimary else palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
            )
            Text(
                text = "$displayPercent%",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                ),
                color = if (isScrubbing) accentColor else palette.textPrimary,
                maxLines = 1,
                softWrap = false,
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        Slider(
            value = sliderPosition,
            onValueChange = { raw ->
                sliderPosition = raw
                val exact = raw.roundToInt().coerceIn(0, 100)
                onScrubStateChanged(true, exact)
                val snapped10 = ((raw / 10f).roundToInt() * 10).coerceIn(0, 100)
                if (snapped10 != lastCommittedStep) {
                    lastCommittedStep = snapped10
                    onSelectTransparency(snapped10)
                }
            },
            onValueChangeFinished = {
                val finalPercent = sliderPosition.roundToInt().coerceIn(0, 100)
                onSelectTransparency(finalPercent)
                onScrubStateChanged(false, finalPercent)
            },
            valueRange = 0f..100f,
            interactionSource = interactionSource,
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = palette.inactiveSwitchTrack,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("transparency_slider"),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.transparency_solid),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
                maxLines = 1,
            )
            Text(
                text = stringResource(R.string.transparency_frosted),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
                maxLines = 1,
            )
            Text(
                text = stringResource(R.string.transparency_clear),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun ThemePresetStrip(
    selectedTheme: GlassThemePreset,
    onSelectTheme: (GlassThemePreset) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp),
) {
    val palette = MaterialTheme.glass
    val pillShape = remember { RoundedCornerShape(GlassRadius.Small) }
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(
            items = GlassThemePreset.entries,
            key = { it.id },
        ) { preset ->
            val isSelected = preset == selectedTheme
            val presetAccent = preset.accentColor(palette.isLight)
            val bg by animateColorAsState(
                targetValue = if (isSelected) presetAccent.copy(alpha = 0.14f) else palette.pillBackground,
                animationSpec = tween(160),
                label = "theme_pill_bg",
            )

            Row(
                modifier = Modifier
                    .height(48.dp)
                    .clip(pillShape)
                    .background(bg)
                    .then(
                        if (palette.isClassicUi) {
                            Modifier.border(
                                width = if (isSelected) 1.2.dp else 0.75.dp,
                                color = if (isSelected) presetAccent.copy(alpha = 0.75f) else palette.pillBorder,
                                shape = pillShape,
                            )
                        } else {
                            Modifier
                        }
                    )
                    .clickable { onSelectTheme(preset) }
                    .padding(horizontal = 14.dp)
                    .testTag("theme_preset_${preset.id}"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(presetAccent),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = preset.displayName,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = if (isSelected) palette.textPrimary else palette.textSecondary,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
internal fun CornerTargetTab(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.glass
    val bg by animateColorAsState(
        targetValue = if (selected) palette.surface else Color.Transparent,
        animationSpec = tween(160),
        label = "corner_target_bg",
    )
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (selected) accentColor else palette.textSecondary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun CornerStylePill(
    cornerStyle: WidgetCornerStyle,
    isSelected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.glass
    val pillRadius by animateDpAsState(
        targetValue = (cornerStyle.outerCornerDp / 2f).coerceIn(3.dp, 12.dp),
        animationSpec = tween(160),
        label = "corner_pill_preview",
    )
    val bg by animateColorAsState(
        targetValue = if (isSelected) accentColor.copy(alpha = 0.14f) else palette.pillBackground,
        animationSpec = tween(160),
        label = "corner_pill_bg",
    )
    val pillShape = remember { RoundedCornerShape(GlassRadius.Small) }

    Column(
        modifier = modifier
            .height(56.dp)
            .clip(pillShape)
            .background(bg)
            .then(
                if (palette.isClassicUi) {
                    Modifier.border(
                        width = if (isSelected) 1.1.dp else 0.75.dp,
                        color = if (isSelected) accentColor.copy(alpha = 0.68f) else palette.pillBorder,
                        shape = pillShape,
                    )
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp)
            .testTag("corner_style_${cornerStyle.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .border(
                    width = 1.5.dp,
                    color = if (isSelected) accentColor else palette.textSecondary,
                    shape = RoundedCornerShape(pillRadius),
                ),
        )
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = cornerStyle.displayName,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (isSelected) palette.textPrimary else palette.textSecondary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun StrikeoutStylePill(
    strikeStyle: StrikeoutStyle,
    isSelected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.glass
    val bg by animateColorAsState(
        targetValue = if (isSelected) accentColor.copy(alpha = 0.14f) else palette.pillBackground,
        animationSpec = tween(160),
        label = "strike_pill_bg",
    )
    val strokeColor = if (isSelected) accentColor else palette.textSecondary
    val pillShape = remember { RoundedCornerShape(GlassRadius.Small) }

    Column(
        modifier = modifier
            .height(56.dp)
            .clip(pillShape)
            .background(bg)
            .then(
                if (palette.isClassicUi) {
                    Modifier.border(
                        width = if (isSelected) 1.1.dp else 0.75.dp,
                        color = if (isSelected) accentColor.copy(alpha = 0.68f) else palette.pillBorder,
                        shape = pillShape,
                    )
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 7.dp)
            .testTag("strikeout_style_${strikeStyle.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.68f)
                .height(14.dp)
                .drawWithCache {
                    val midY = size.height / 2f
                    val strokeWidthPx = 1.7.dp.toPx()
                    val cachedPath = when (strikeStyle) {
                        StrikeoutStyle.REGULAR -> null
                        StrikeoutStyle.SQUIGGLY -> Path().apply {
                            val waveLength = 8.dp.toPx()
                            val amp = 2.4.dp.toPx()
                            moveTo(0f, midY)
                            var x = 2f
                            while (x <= size.width) {
                                lineTo(x, midY + sin((x / waveLength) * 2f * PI.toFloat()) * amp)
                                x += 2f
                            }
                        }
                        StrikeoutStyle.ZIGZAG -> Path().apply {
                            val step = 4.5.dp.toPx()
                            val amp = 2.5.dp.toPx()
                            moveTo(0f, midY)
                            var x = step
                            var up = true
                            while (x <= size.width) {
                                lineTo(x, if (up) midY - amp else midY + amp)
                                up = !up
                                x += step
                            }
                        }
                    }
                    onDrawBehind {
                        if (cachedPath == null) {
                            drawLine(
                                color = strokeColor,
                                start = Offset(0f, midY),
                                end = Offset(size.width, midY),
                                strokeWidth = strokeWidthPx,
                                cap = StrokeCap.Round,
                            )
                        } else {
                            drawPath(
                                path = cachedPath,
                                color = strokeColor,
                                style = Stroke(
                                    width = strokeWidthPx,
                                    cap = StrokeCap.Round,
                                    join = if (strikeStyle == StrikeoutStyle.SQUIGGLY) {
                                        StrokeJoin.Round
                                    } else {
                                        StrokeJoin.Miter
                                    },
                                ),
                            )
                        }
                    }
                },
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = strikeStyle.displayName,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (isSelected) palette.textPrimary else palette.textSecondary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
