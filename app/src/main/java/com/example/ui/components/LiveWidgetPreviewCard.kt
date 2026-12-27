package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.TodoTaskEntity
import com.example.model.GlassThemePreset
import com.example.model.StrikeoutStyle
import com.example.model.TaskTag
import com.example.model.WidgetCornerStyle
import com.example.ui.theme.GlassRadius
import com.example.ui.theme.GlassSpacing
import com.example.ui.theme.glass

@Composable
fun LiveWidgetPreviewCard(
    theme: GlassThemePreset,
    widgetTransparency: Int,
    minimizedCornerStyle: WidgetCornerStyle,
    expandedCornerStyle: WidgetCornerStyle,
    strikeoutStyle: StrikeoutStyle,
    tasks: List<TodoTaskEntity>,
    isMinimized: Boolean,
    showCompletedInWidget: Boolean,
    celebrationEnabled: Boolean,
    onToggleMinimized: () -> Unit,
    onToggleTask: (Long) -> Unit,
    onEditTask: (Long) -> Unit,
    onQuickAddClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.glass
    val activeCorner = if (isMinimized) minimizedCornerStyle else expandedCornerStyle
    val outerCornerDp by animateDpAsState(
        targetValue = activeCorner.outerCornerDp,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "preview_outer_corner",
    )
    val innerCornerDp by animateDpAsState(
        targetValue = activeCorner.innerCornerDp,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "preview_inner_corner",
    )

    val targetFillAlpha = ((1f - widgetTransparency.coerceIn(0, 100) / 100f) * 0.96f).coerceIn(0f, 0.96f)
    val animatedFillAlpha by animateFloatAsState(
        targetValue = targetFillAlpha,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "preview_fill_alpha",
    )
    val animatedBorder by animateColorAsState(
        targetValue = theme.borderColor(palette.isLight, isClassicUi = palette.isClassicUi),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "preview_border",
    )
    val animatedAccent by animateColorAsState(
        targetValue = theme.accentColor(palette.isLight),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "preview_accent",
    )
    val animatedFill = theme.glassFillColor(palette.isLight, isClassicUi = palette.isClassicUi)
        .copy(alpha = animatedFillAlpha)
    val frameBorderWidth = if (palette.isClassicUi) 1.4.dp else 0.85.dp

    val activeCount = remember(tasks) { tasks.count { !it.isCompleted } }
    val previewTasks = remember(tasks, showCompletedInWidget) {
        if (showCompletedInWidget) tasks else tasks.filter { !it.isCompleted }
    }
    val shape = RoundedCornerShape(outerCornerDp)
    val innerShape = RoundedCornerShape(innerCornerDp)

    if (isMinimized) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(GlassSpacing.Sm),
        ) {
            if (previewTasks.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(animatedFill)
                        .border(width = frameBorderWidth, color = animatedBorder, shape = shape)
                        .padding(horizontal = GlassSpacing.Lg, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(22.dp)
                            .clip(CircleShape)
                            .background(animatedAccent),
                    )
                    Spacer(modifier = Modifier.width(GlassSpacing.Md))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = GlassSpacing.Sm),
                    ) {
                        Text(
                            text = stringResource(R.string.preview_no_tasks),
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(
                                if (palette.isClassicUi) R.string.classic_preview_tap_plus_add
                                else R.string.preview_tap_plus_add
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (palette.isClassicUi) animatedAccent else palette.textSecondary,
                            maxLines = 1,
                        )
                    }
                    PreviewActionButtons(
                        isMinimized = true,
                        animatedAccent = animatedAccent,
                        onToggleMinimized = onToggleMinimized,
                        onQuickAddClick = onQuickAddClick,
                    )
                }
            } else {
                previewTasks.take(3).forEachIndexed { index, task ->
                    key(task.id) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(animatedFill)
                                .border(width = frameBorderWidth, color = animatedBorder, shape = shape)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { onToggleTask(task.id) },
                                contentAlignment = Alignment.Center,
                            ) {
                                AnimatedGlassCheckbox(
                                    checked = task.isCompleted,
                                    accentColor = animatedAccent,
                                    celebrationEnabled = celebrationEnabled,
                                )
                            }
                            val taskTagColor = if (task.tag != TaskTag.NONE) {
                                task.tag.displayColor(palette.isLight)
                            } else {
                                animatedAccent
                            }
                            if (task.tag != TaskTag.NONE) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(14.dp)
                                        .clip(CircleShape)
                                        .background(taskTagColor),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onEditTask(task.id) }
                                    .horizontalScroll(rememberScrollState())
                                    .padding(end = 8.dp, top = 8.dp, bottom = 8.dp),
                            ) {
                                StrikeoutTaskTitle(
                                    text = task.title,
                                    isCompleted = task.isCompleted,
                                    strikeoutStyle = strikeoutStyle,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (task.isCompleted) palette.textMuted else palette.textPrimary,
                                    strikeColor = taskTagColor,
                                    celebrationEnabled = celebrationEnabled,
                                )
                            }
                            if (index == 0) {
                                PreviewActionButtons(
                                    isMinimized = true,
                                    animatedAccent = animatedAccent,
                                    onToggleMinimized = onToggleMinimized,
                                    onQuickAddClick = onQuickAddClick,
                                )
                            }
                        }
                    }
                }
                if (previewTasks.size > 3) {
                    Text(
                        text = stringResource(R.string.preview_more_stacked, previewTasks.size - 3),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
        return
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (palette.isClassicUi) {
                    Brush.verticalGradient(
                        colors = listOf(
                            palette.glassSheenTop.copy(alpha = (if (palette.isLight) 0.45f else 0.14f) * animatedFillAlpha),
                            animatedFill,
                        )
                    )
                } else {
                    Brush.verticalGradient(colors = listOf(animatedFill, animatedFill))
                }
            )
            .border(width = frameBorderWidth, color = animatedBorder, shape = shape)
            .padding(horizontal = GlassSpacing.Lg, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(innerShape)
                    .background(palette.pillBackground)
                    .then(
                        if (palette.isClassicUi) {
                            Modifier.border(0.85.dp, palette.pillBorder, innerShape)
                        } else {
                            Modifier
                        }
                    )
                    .clickable(onClick = onQuickAddClick)
                    .padding(horizontal = 14.dp)
                    .testTag("preview_quick_add_button"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_ui_add),
                    contentDescription = stringResource(R.string.cd_add_task),
                    tint = animatedAccent,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.widget_add_task_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (activeCount == 0) {
                        stringResource(
                            if (palette.isClassicUi) R.string.classic_preview_all_clear
                            else R.string.preview_all_clear
                        )
                    } else {
                        stringResource(
                            if (palette.isClassicUi) R.string.classic_preview_left_count
                            else R.string.preview_left_count,
                            activeCount,
                        )
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = when {
                        activeCount == 0 -> palette.success
                        palette.isClassicUi -> animatedAccent
                        else -> palette.textSecondary
                    },
                    maxLines = 1,
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(GlassRadius.Small))
                    .clickable(onClick = onToggleMinimized)
                    .testTag("preview_minimize_toggle"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.pillBackground),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ui_expand_less),
                        contentDescription = stringResource(R.string.cd_minimize_widget),
                        tint = palette.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        Column(modifier = Modifier.padding(top = GlassSpacing.Md)) {
            if (previewTasks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(innerShape)
                        .background(palette.pillBackground)
                        .clickable(onClick = onQuickAddClick)
                        .padding(vertical = 18.dp, horizontal = GlassSpacing.Lg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.preview_empty_tasks_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    previewTasks.take(3).forEach { task ->
                        key(task.id) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(innerShape)
                                    .background(palette.pillBackground)
                                    .then(
                                        if (palette.isClassicUi) {
                                            Modifier.border(0.75.dp, palette.pillBorder, innerShape)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable { onToggleTask(task.id) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    AnimatedGlassCheckbox(
                                        checked = task.isCompleted,
                                        accentColor = animatedAccent,
                                        celebrationEnabled = celebrationEnabled,
                                    )
                                }
                                val taskTagColor = if (task.tag != TaskTag.NONE) {
                                    task.tag.displayColor(palette.isLight)
                                } else {
                                    animatedAccent
                                }
                                if (task.tag != TaskTag.NONE) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .height(14.dp)
                                            .clip(CircleShape)
                                            .background(taskTagColor),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onEditTask(task.id) }
                                        .horizontalScroll(rememberScrollState())
                                        .padding(vertical = 10.dp, horizontal = 2.dp),
                                ) {
                                    StrikeoutTaskTitle(
                                        text = task.title,
                                        isCompleted = task.isCompleted,
                                        strikeoutStyle = strikeoutStyle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (task.isCompleted) palette.textMuted else palette.textPrimary,
                                        strikeColor = taskTagColor,
                                        celebrationEnabled = celebrationEnabled,
                                    )
                                }
                            }
                        }
                    }
                    if (previewTasks.size > 3) {
                        Text(
                            text = stringResource(R.string.preview_more_scrollable, previewTasks.size - 3),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted,
                            modifier = Modifier.padding(start = 6.dp, top = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewActionButtons(
    isMinimized: Boolean,
    animatedAccent: Color,
    onToggleMinimized: () -> Unit,
    onQuickAddClick: () -> Unit,
) {
    val palette = MaterialTheme.glass
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(GlassRadius.Small))
                .clickable(onClick = onToggleMinimized)
                .testTag("preview_minimize_toggle"),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.pillBackground),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(
                        if (isMinimized) R.drawable.ic_ui_expand_more else R.drawable.ic_ui_expand_less
                    ),
                    contentDescription = stringResource(
                        if (isMinimized) R.string.cd_maximize_widget else R.string.cd_minimize_widget
                    ),
                    tint = palette.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(GlassRadius.Small))
                .clickable(onClick = onQuickAddClick)
                .testTag("preview_quick_add_button"),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(animatedAccent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_ui_add),
                    contentDescription = stringResource(R.string.cd_add_task),
                    tint = animatedAccent,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
