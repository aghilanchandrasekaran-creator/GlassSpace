package com.example.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.TodoTaskEntity
import com.example.data.repository.TaskRepository
import com.example.model.GlassThemePreset
import com.example.model.StrikeoutStyle
import com.example.model.TaskTag
import com.example.model.WidgetCornerStyle
import com.example.ui.components.CategoryFilterBar
import com.example.ui.components.CelebrationEvent
import com.example.ui.components.CelebrationHostOverlay
import com.example.ui.components.CustomizeSectionCard
import com.example.ui.components.FloatingQuickAddDock
import com.example.ui.components.LiveWidgetPreviewCard
import com.example.ui.components.TaskItemCard
import com.example.ui.components.UiStyleToggleButton
import com.example.ui.theme.GlassRadius
import com.example.ui.theme.GlassSpacing
import com.example.ui.theme.glass
import com.example.ui.viewmodel.GlassNoteUiState
import com.example.util.LauncherIconManager
import com.example.util.SoundEffectPlayer
import com.example.util.StrikeoutHaptics
import com.example.widget.GlassNoteWidgetReceiver
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    uiState: GlassNoteUiState,
    onAddTask: (String, TaskTag) -> Unit,
    onToggleTask: (Long) -> Unit,
    onEditTask: (Long) -> Unit,
    onUpdateTaskTag: (Long, TaskTag) -> Unit,
    onSelectFilterTag: (TaskTag?) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onRestoreTask: (TodoTaskEntity) -> Unit = {},
    onClearCompleted: () -> Unit,
    onSelectTheme: (GlassThemePreset) -> Unit,
    onSetLightMode: (Boolean) -> Unit,
    onSelectTransparency: (Int) -> Unit,
    onSelectMinimizedCornerStyle: (WidgetCornerStyle) -> Unit,
    onSelectExpandedCornerStyle: (WidgetCornerStyle) -> Unit,
    onSelectStrikeoutStyle: (StrikeoutStyle) -> Unit,
    onToggleCompletionCelebration: (Boolean) -> Unit,
    onToggleStrikeoutVibration: (Boolean) -> Unit,
    onToggleCompletionSound: (Boolean) -> Unit,
    onToggleWidgetMinimized: () -> Unit,
    onToggleShowCompletedInWidget: (Boolean) -> Unit,
    onSetUseClassicUi: (Boolean) -> Unit = {},
    onLaunchQuickAddOverlay: () -> Unit,
    onTransparencyPeekChanged: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var draftTask by rememberSaveable { mutableStateOf("") }
    var draftTagId by rememberSaveable { mutableStateOf(TaskTag.NONE.id) }
    val draftTag = TaskTag.fromId(draftTagId)
    val taskDeletedMessage = stringResource(R.string.task_deleted_snackbar)
    val undoActionLabel = stringResource(R.string.action_undo)
    var activeCelebration by remember { mutableStateOf<CelebrationEvent?>(null) }

    var isScrubbingTransparency by remember { mutableStateOf(false) }
    var scrubPreviewPercent by remember(uiState.preferences.widgetTransparency) {
        mutableIntStateOf(uiState.preferences.widgetTransparency)
    }
    var sliderCenterY by remember { mutableFloatStateOf(Float.MAX_VALUE) }
    var rootHeightPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isScrubbingTransparency) {
        onTransparencyPeekChanged(isScrubbingTransparency)
    }

    val chromeAlpha by animateFloatAsState(
        targetValue = if (isScrubbingTransparency) 0f else 1f,
        animationSpec = tween(durationMillis = if (isScrubbingTransparency) 150 else 210),
        label = "home_chrome_alpha",
    )

    val palette = MaterialTheme.glass
    val isLightMode = uiState.preferences.isLightMode
    val celebrationEnabled = uiState.preferences.completionCelebrationEnabled
    val vibrationEnabled = uiState.preferences.strikeoutVibrationEnabled
    val soundEnabled = uiState.preferences.completionSoundEnabled
    LaunchedEffect(celebrationEnabled) {
        if (!celebrationEnabled) {
            activeCelebration = null
        }
    }

    val handleToggleTask: (Long) -> Unit = { taskId ->
        val target = uiState.tasks.firstOrNull { it.id == taskId }
        if (target != null && !target.isCompleted) {
            if (vibrationEnabled) {
                StrikeoutHaptics.playStrikeoutFeel(context)
            }
            if (soundEnabled) {
                SoundEffectPlayer.playCheckOffChime(context)
            }
            if (celebrationEnabled) {
                activeCelebration = CelebrationEvent(
                    eventId = System.nanoTime(),
                    taskTitle = target.title,
                    tag = target.tag,
                    remainingActiveCount = (uiState.activeCount - 1).coerceAtLeast(0),
                )
            }
        } else if (target != null && target.isCompleted && soundEnabled) {
            SoundEffectPlayer.playUncheckTap(context)
        }
        onToggleTask(taskId)
    }

    val activePreset = uiState.preferences.themePreset
    val animatedAccent by animateColorAsState(
        targetValue = activePreset.accentColor(isLightMode),
        animationSpec = tween(durationMillis = 180),
        label = "screen_accent",
    )

    val isClassicUi = palette.isClassicUi

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .graphicsLayer { alpha = chromeAlpha }
                    .padding(bottom = 84.dp),
            )
        },
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { rootHeightPx = it.height.toFloat() }
                .background(palette.canvasBackground.copy(alpha = chromeAlpha)),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (isClassicUi) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = chromeAlpha }
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    activePreset.accentGlowColor(isLightMode, isClassicUi = true),
                                    Color.Transparent,
                                ),
                                center = Offset(140f, 120f),
                                radius = 780f,
                            )
                        ),
                )
            }
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars),
            ) {
                // 1. Calm editorial header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = chromeAlpha }
                        .padding(
                            start = GlassSpacing.Screen,
                            end = GlassSpacing.Screen,
                            top = GlassSpacing.Lg,
                            bottom = GlassSpacing.Md,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = GlassSpacing.Sm),
                    ) {
                        Text(
                            text = stringResource(R.string.nav_tasks),
                            style = if (isClassicUi) {
                                MaterialTheme.typography.headlineMedium
                            } else {
                                MaterialTheme.typography.displaySmall
                            },
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val statusText = if (isClassicUi) {
                            when {
                                uiState.tasks.isEmpty() || uiState.activeCount == 0 ->
                                    stringResource(R.string.classic_tasks_all_complete)
                                uiState.activeCount == 1 ->
                                    stringResource(R.string.classic_tasks_active_one)
                                else ->
                                    stringResource(R.string.classic_tasks_active_count, uiState.activeCount)
                            }
                        } else {
                            when {
                                uiState.tasks.isEmpty() -> stringResource(R.string.tasks_all_complete)
                                uiState.activeCount == 0 -> stringResource(R.string.tasks_all_complete)
                                uiState.completedCount > 0 -> stringResource(
                                    R.string.tasks_done_of_total,
                                    uiState.completedCount,
                                    uiState.tasks.size,
                                )
                                uiState.activeCount == 1 -> stringResource(R.string.tasks_active_one)
                                else -> stringResource(R.string.tasks_active_count, uiState.activeCount)
                            }
                        }
                        Text(
                            text = statusText,
                            style = if (isClassicUi) {
                                MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                )
                            } else {
                                MaterialTheme.typography.bodyMedium.copy(
                                    fontFeatureSettings = "tnum",
                                )
                            },
                            color = if (isClassicUi) animatedAccent else palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        UiStyleToggleButton(
                            useClassicUi = isClassicUi,
                            accentColor = animatedAccent,
                            onToggle = { onSetUseClassicUi(!isClassicUi) },
                        )

                        val pinShape = RoundedCornerShape(if (isClassicUi) 24.dp else GlassRadius.Small)
                        Row(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(pinShape)
                                .background(
                                    if (isClassicUi) animatedAccent.copy(alpha = 0.14f) else palette.surface
                                )
                                .border(
                                    width = if (isClassicUi) 1.dp else 0.75.dp,
                                    color = if (isClassicUi) animatedAccent.copy(alpha = 0.58f) else palette.glassBorderSubtle,
                                    shape = pinShape,
                                )
                                .clickable {
                                    requestPinWidget(
                                        context = context,
                                        onFeedback = { message ->
                                            scope.launch { snackbarHostState.showSnackbar(message) }
                                        },
                                    )
                                }
                                .padding(horizontal = 10.dp)
                                .testTag("pin_widget_button"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_ui_widgets),
                                contentDescription = stringResource(R.string.action_pin_widget),
                                tint = if (isClassicUi) animatedAccent else palette.textSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.action_pin_widget_short),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isClassicUi) animatedAccent else palette.textPrimary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }

                // Scrollable workspace — tasks first, widget preview & customize below
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(top = GlassSpacing.Xs, bottom = GlassSpacing.Section),
                ) {
                    if (isClassicUi) {
                        // Classic layout order: Widget Preview -> Show Completed Box -> Customize -> Checklist & Tasks
                        item(key = "classic_widget_preview") {
                            Column(
                                modifier = Modifier
                                    .padding(horizontal = GlassSpacing.Screen)
                                    .padding(top = GlassSpacing.Xs)
                                    .graphicsLayer { alpha = chromeAlpha },
                            ) {
                                Text(
                                    text = stringResource(R.string.classic_section_widget_preview),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = animatedAccent,
                                    modifier = Modifier.padding(bottom = GlassSpacing.Sm),
                                )
                                LiveWidgetPreviewCard(
                                    theme = activePreset,
                                    widgetTransparency = uiState.preferences.widgetTransparency,
                                    minimizedCornerStyle = uiState.preferences.minimizedCornerStyle,
                                    expandedCornerStyle = uiState.preferences.expandedCornerStyle,
                                    strikeoutStyle = uiState.preferences.strikeoutStyle,
                                    tasks = uiState.tasks,
                                    isMinimized = uiState.preferences.isWidgetMinimized,
                                    showCompletedInWidget = uiState.preferences.showCompletedInWidget,
                                    celebrationEnabled = celebrationEnabled,
                                    onToggleMinimized = onToggleWidgetMinimized,
                                    onToggleTask = handleToggleTask,
                                    onEditTask = onEditTask,
                                    onQuickAddClick = onLaunchQuickAddOverlay,
                                )
                                Spacer(modifier = Modifier.height(GlassSpacing.Md))
                                val boxShape = RoundedCornerShape(16.dp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(boxShape)
                                        .background(palette.glassSurface)
                                        .border(1.dp, activePreset.borderColor(isLightMode, isClassicUi = true).copy(alpha = 0.42f), boxShape)
                                        .clickable {
                                            onToggleShowCompletedInWidget(!uiState.preferences.showCompletedInWidget)
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = GlassSpacing.Md),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.show_completed_in_widget),
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = palette.textPrimary,
                                        )
                                        Text(
                                            text = stringResource(R.string.show_completed_in_widget_subtitle),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary,
                                        )
                                    }
                                    Switch(
                                        checked = uiState.preferences.showCompletedInWidget,
                                        onCheckedChange = onToggleShowCompletedInWidget,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = activePreset.badgeTextColor(isLightMode),
                                            checkedTrackColor = animatedAccent,
                                            uncheckedThumbColor = palette.textSecondary,
                                            uncheckedTrackColor = palette.inactiveSwitchTrack,
                                            uncheckedBorderColor = palette.glassBorderSubtle,
                                        ),
                                        modifier = Modifier.testTag("toggle_show_completed_chip"),
                                    )
                                }
                            }
                        }

                        item(key = "classic_customize_section") {
                            Spacer(modifier = Modifier.height(GlassSpacing.Md))
                            CustomizeSectionCard(
                                selectedTheme = activePreset,
                                isLightMode = isLightMode,
                                widgetTransparency = uiState.preferences.widgetTransparency,
                                minimizedCornerStyle = uiState.preferences.minimizedCornerStyle,
                                expandedCornerStyle = uiState.preferences.expandedCornerStyle,
                                strikeoutStyle = uiState.preferences.strikeoutStyle,
                                completionCelebrationEnabled = celebrationEnabled,
                                strikeoutVibrationEnabled = vibrationEnabled,
                                completionSoundEnabled = soundEnabled,
                                isScrubbingTransparency = isScrubbingTransparency,
                                chromeAlpha = chromeAlpha,
                                onSelectTheme = onSelectTheme,
                                onSetLightMode = onSetLightMode,
                                onSelectTransparency = onSelectTransparency,
                                onTransparencyScrubChanged = { scrubbing, live ->
                                    isScrubbingTransparency = scrubbing
                                    scrubPreviewPercent = live
                                },
                                onTransparencyBoundsYChanged = { centerY ->
                                    sliderCenterY = centerY
                                },
                                onSelectMinimizedCornerStyle = onSelectMinimizedCornerStyle,
                                onSelectExpandedCornerStyle = onSelectExpandedCornerStyle,
                                onSelectStrikeoutStyle = onSelectStrikeoutStyle,
                                onToggleCompletionCelebration = onToggleCompletionCelebration,
                                onToggleStrikeoutVibration = onToggleStrikeoutVibration,
                                onToggleCompletionSound = onToggleCompletionSound,
                            )
                        }

                        item(key = "classic_tasks_header") {
                            Column(
                                modifier = Modifier
                                    .padding(top = GlassSpacing.Lg)
                                    .graphicsLayer { alpha = chromeAlpha },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = GlassSpacing.Screen),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = stringResource(R.string.classic_section_checklist),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = animatedAccent,
                                        modifier = Modifier.weight(1f),
                                    )
                                    AnimatedVisibility(
                                        visible = uiState.completedCount > 0,
                                        enter = fadeIn(tween(160)),
                                        exit = fadeOut(tween(140)),
                                    ) {
                                        TextButton(
                                            onClick = onClearCompleted,
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("clear_completed_button"),
                                        ) {
                                            Text(
                                                text = stringResource(R.string.action_clear_done),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = animatedAccent,
                                            )
                                        }
                                    }
                                }
                                CategoryFilterBar(
                                    selectedTag = uiState.selectedFilterTag,
                                    totalCount = uiState.tasks.size,
                                    tagCounts = uiState.tagCounts,
                                    themeAccent = animatedAccent,
                                    onSelectFilter = { tag ->
                                        onSelectFilterTag(tag)
                                        draftTagId = (tag ?: TaskTag.NONE).id
                                    },
                                )
                                Spacer(modifier = Modifier.height(GlassSpacing.Xs))
                            }
                        }
                    } else {
                        // Quiet Premium layout order: Category filter strip & checklist first
                        item(key = "tasks_header") {
                            Column(modifier = Modifier.graphicsLayer { alpha = chromeAlpha }) {
                                CategoryFilterBar(
                                    selectedTag = uiState.selectedFilterTag,
                                    totalCount = uiState.tasks.size,
                                    tagCounts = uiState.tagCounts,
                                    themeAccent = animatedAccent,
                                    onSelectFilter = { tag ->
                                        onSelectFilterTag(tag)
                                        draftTagId = (tag ?: TaskTag.NONE).id
                                    },
                                )
                                Spacer(modifier = Modifier.height(GlassSpacing.Sm))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = GlassSpacing.Screen),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = stringResource(R.string.section_checklist),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.textSecondary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    AnimatedVisibility(
                                        visible = uiState.completedCount > 0,
                                        enter = fadeIn(tween(160)),
                                        exit = fadeOut(tween(140)),
                                    ) {
                                        TextButton(
                                            onClick = onClearCompleted,
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("clear_completed_button"),
                                        ) {
                                            Text(
                                                text = stringResource(R.string.action_clear_done),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = animatedAccent,
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(GlassSpacing.Xs))
                            }
                        }
                    }

                    // Active tasks list (shared data/actions; classic uses bordered empty card)
                    if (uiState.isLoaded && uiState.tasks.isEmpty()) {
                        item(key = "empty_state") {
                            val emptyShape = RoundedCornerShape(GlassRadius.Medium)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer { alpha = chromeAlpha }
                                    .padding(horizontal = GlassSpacing.Screen, vertical = if (isClassicUi) 8.dp else 28.dp)
                                    .then(
                                        if (isClassicUi) {
                                            Modifier
                                                .clip(emptyShape)
                                                .background(palette.glassSurface)
                                                .border(1.dp, activePreset.borderColor(isLightMode, isClassicUi = true).copy(alpha = 0.42f), emptyShape)
                                                .padding(vertical = 24.dp, horizontal = 16.dp)
                                        } else {
                                            Modifier
                                        }
                                    ),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                if (isClassicUi) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(animatedAccent.copy(alpha = 0.16f))
                                            .border(1.dp, animatedAccent.copy(alpha = 0.55f), CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_ui_tasks),
                                            contentDescription = null,
                                            tint = animatedAccent,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                                Text(
                                    text = stringResource(R.string.tasks_empty_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.tasks_empty_body),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.widthIn(max = 280.dp),
                                )
                            }
                        }
                    } else if (uiState.isLoaded && uiState.filteredTasks.isEmpty() && uiState.selectedFilterTag != null) {
                        val activeFilter = uiState.selectedFilterTag
                        item(key = "filtered_empty_state") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer { alpha = chromeAlpha }
                                    .padding(horizontal = GlassSpacing.Screen, vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.tasks_filtered_empty_title,
                                        activeFilter.displayName,
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(
                                        R.string.tasks_filtered_empty_body,
                                        activeFilter.displayName,
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.widthIn(max = 280.dp),
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                TextButton(
                                    onClick = { onSelectFilterTag(null) },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("show_all_tasks_button"),
                                ) {
                                    Text(
                                        text = stringResource(R.string.action_show_all_tasks),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = animatedAccent,
                                    )
                                }
                            }
                        }
                    } else {
                        items(
                            items = uiState.filteredTasks,
                            key = { task -> task.id },
                        ) { task ->
                            TaskItemCard(
                                task = task,
                                accentColor = animatedAccent,
                                strikeoutStyle = uiState.preferences.strikeoutStyle,
                                celebrationEnabled = celebrationEnabled,
                                onToggle = { handleToggleTask(task.id) },
                                onEdit = { onEditTask(task.id) },
                                onDelete = {
                                    val deletedSnapshot = task
                                    onDeleteTask(task.id)
                                    scope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        val result = snackbarHostState.showSnackbar(
                                            message = taskDeletedMessage,
                                            actionLabel = undoActionLabel,
                                            duration = SnackbarDuration.Short,
                                        )
                                        if (result == SnackbarResult.ActionPerformed) {
                                            onRestoreTask(deletedSnapshot)
                                        }
                                    }
                                },
                                onSelectTag = { newTag -> onUpdateTaskTag(task.id, newTag) },
                                modifier = Modifier
                                    .graphicsLayer { alpha = chromeAlpha }
                                    .animateItem(
                                        fadeInSpec = tween(180),
                                        placementSpec = spring(
                                            dampingRatio = 0.88f,
                                            stiffness = Spring.StiffnessMediumLow,
                                        ),
                                        fadeOutSpec = tween(140),
                                    )
                                    .padding(horizontal = GlassSpacing.Screen, vertical = GlassSpacing.Xs),
                            )
                        }
                    }

                    if (!isClassicUi) {
                        // Quiet Premium: Home widget preview & customize below tasks
                        item(key = "widget_preview") {
                            Column(
                                modifier = Modifier
                                    .padding(horizontal = GlassSpacing.Screen)
                                    .padding(top = GlassSpacing.Section)
                                    .graphicsLayer { alpha = chromeAlpha },
                            ) {
                                Text(
                                    text = stringResource(R.string.section_home_widget),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(bottom = GlassSpacing.Md),
                                )

                                LiveWidgetPreviewCard(
                                    theme = activePreset,
                                    widgetTransparency = uiState.preferences.widgetTransparency,
                                    minimizedCornerStyle = uiState.preferences.minimizedCornerStyle,
                                    expandedCornerStyle = uiState.preferences.expandedCornerStyle,
                                    strikeoutStyle = uiState.preferences.strikeoutStyle,
                                    tasks = uiState.tasks,
                                    isMinimized = uiState.preferences.isWidgetMinimized,
                                    showCompletedInWidget = uiState.preferences.showCompletedInWidget,
                                    celebrationEnabled = celebrationEnabled,
                                    onToggleMinimized = onToggleWidgetMinimized,
                                    onToggleTask = handleToggleTask,
                                    onEditTask = onEditTask,
                                    onQuickAddClick = onLaunchQuickAddOverlay,
                                )

                                Spacer(modifier = Modifier.height(GlassSpacing.Sm))

                                // Clean borderless setting row below preview
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(GlassRadius.Small))
                                        .clickable {
                                            onToggleShowCompletedInWidget(
                                                !uiState.preferences.showCompletedInWidget
                                            )
                                        }
                                        .padding(horizontal = 4.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = GlassSpacing.Md),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.show_completed_in_widget),
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            color = palette.textPrimary,
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = stringResource(R.string.show_completed_in_widget_subtitle),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary,
                                        )
                                    }
                                    Switch(
                                        checked = uiState.preferences.showCompletedInWidget,
                                        onCheckedChange = onToggleShowCompletedInWidget,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = activePreset.badgeTextColor(isLightMode),
                                            checkedTrackColor = animatedAccent,
                                            uncheckedThumbColor = palette.textSecondary,
                                            uncheckedTrackColor = palette.inactiveSwitchTrack,
                                            uncheckedBorderColor = palette.glassBorderSubtle,
                                        ),
                                        modifier = Modifier.testTag("toggle_show_completed_chip"),
                                    )
                                }
                                HorizontalDivider(
                                    color = palette.glassBorderSubtle.copy(alpha = 0.6f),
                                    thickness = 0.5.dp,
                                )
                            }
                        }

                        item(key = "customize_section") {
                            Spacer(modifier = Modifier.height(GlassSpacing.Lg))
                            CustomizeSectionCard(
                                selectedTheme = activePreset,
                                isLightMode = isLightMode,
                                widgetTransparency = uiState.preferences.widgetTransparency,
                                minimizedCornerStyle = uiState.preferences.minimizedCornerStyle,
                                expandedCornerStyle = uiState.preferences.expandedCornerStyle,
                                strikeoutStyle = uiState.preferences.strikeoutStyle,
                                completionCelebrationEnabled = celebrationEnabled,
                                strikeoutVibrationEnabled = vibrationEnabled,
                                completionSoundEnabled = soundEnabled,
                                isScrubbingTransparency = isScrubbingTransparency,
                                chromeAlpha = chromeAlpha,
                                onSelectTheme = onSelectTheme,
                                onSetLightMode = onSetLightMode,
                                onSelectTransparency = onSelectTransparency,
                                onTransparencyScrubChanged = { scrubbing, live ->
                                    isScrubbingTransparency = scrubbing
                                    scrubPreviewPercent = live
                                },
                                onTransparencyBoundsYChanged = { centerY ->
                                    sliderCenterY = centerY
                                },
                                onSelectMinimizedCornerStyle = onSelectMinimizedCornerStyle,
                                onSelectExpandedCornerStyle = onSelectExpandedCornerStyle,
                                onSelectStrikeoutStyle = onSelectStrikeoutStyle,
                                onToggleCompletionCelebration = onToggleCompletionCelebration,
                                onToggleStrikeoutVibration = onToggleStrikeoutVibration,
                                onToggleCompletionSound = onToggleCompletionSound,
                            )
                        }
                    }
                }

                // 6. Single floating frosted quick-add dock
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = chromeAlpha }
                        .background(palette.canvasBackground)
                        .imePadding()
                        .padding(horizontal = GlassSpacing.Screen, vertical = 10.dp),
                ) {
                    FloatingQuickAddDock(
                        text = draftTask,
                        selectedTag = draftTag,
                        onTextChange = { draftTask = it.take(TaskRepository.MAX_TITLE_LENGTH) },
                        onSelectTag = { draftTagId = it.id },
                        onSubmit = {
                            if (draftTask.isNotBlank()) {
                                onAddTask(draftTask, draftTag)
                                draftTask = ""
                            }
                        },
                        activePreset = activePreset,
                    )
                }
            }

            // Floating Home Screen Peek Preview while scrubbing transparency
            val showPreviewAtTop = rootHeightPx <= 0f || sliderCenterY >= rootHeightPx * 0.42f
            AnimatedVisibility(
                visible = isScrubbingTransparency,
                enter = fadeIn(tween(durationMillis = 150)),
                exit = fadeOut(tween(durationMillis = 180)),
                modifier = Modifier
                    .align(if (showPreviewAtTop) Alignment.TopCenter else Alignment.BottomCenter)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .navigationBarsPadding()
                    .padding(horizontal = GlassSpacing.Screen, vertical = 14.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.testTag("peek_home_widget_preview"),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.dockBackground.copy(alpha = 0.9f))
                            .border(0.75.dp, palette.glassBorderSubtle, CircleShape)
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = "${stringResource(R.string.transparency_peek_badge)} · $scrubPreviewPercent%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum",
                            ),
                            color = palette.textPrimary,
                            maxLines = 1,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LiveWidgetPreviewCard(
                        theme = activePreset,
                        widgetTransparency = scrubPreviewPercent,
                        minimizedCornerStyle = uiState.preferences.minimizedCornerStyle,
                        expandedCornerStyle = uiState.preferences.expandedCornerStyle,
                        strikeoutStyle = uiState.preferences.strikeoutStyle,
                        tasks = uiState.tasks,
                        isMinimized = uiState.preferences.isWidgetMinimized,
                        showCompletedInWidget = uiState.preferences.showCompletedInWidget,
                        celebrationEnabled = celebrationEnabled,
                        onToggleMinimized = {},
                        onToggleTask = {},
                        onEditTask = {},
                        onQuickAddClick = {},
                    )
                }
            }

            CelebrationHostOverlay(
                event = activeCelebration,
                theme = activePreset,
                onDismiss = { activeCelebration = null },
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .fillMaxSize(),
            )
        }
    }
}

private fun requestPinWidget(
    context: android.content.Context,
    onFeedback: (String) -> Unit,
) {
    val prompt = context.getString(R.string.pin_tasks_prompt)
    val fallback = context.getString(R.string.pin_tasks_fallback)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val provider = ComponentName(context, GlassNoteWidgetReceiver::class.java)
        val supported = runCatching { appWidgetManager.isRequestPinAppWidgetSupported }.getOrDefault(false)
        if (supported) {
            LauncherIconManager.suppressNextBackgroundSwitch()
            val accepted = runCatching { appWidgetManager.requestPinAppWidget(provider, null, null) }
                .getOrDefault(false)
            onFeedback(if (accepted) prompt else fallback)
        } else {
            onFeedback(fallback)
        }
    } else {
        onFeedback(fallback)
    }
}
