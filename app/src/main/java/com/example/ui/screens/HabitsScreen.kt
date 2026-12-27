package com.example.ui.screens

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.HabitEntity
import com.example.data.repository.TaskRepository
import com.example.model.CalendarMarkStyle
import com.example.model.GlassThemePreset
import com.example.model.StrikeoutStyle
import com.example.model.TaskTag
import com.example.reminder.HabitReminderScheduler
import com.example.ui.components.AnimatedGlassCheckbox
import com.example.ui.components.CalendarMarkStyleSelector
import com.example.ui.components.CelebrationEvent
import com.example.ui.components.CelebrationHostOverlay
import com.example.ui.components.CustomizeToggleRow
import com.example.ui.components.HabitCalendarCard
import com.example.ui.components.HabitReminderDialog
import com.example.ui.components.HabitStreakBarCard
import com.example.ui.components.LiveHabitWidgetPreviewCard
import com.example.ui.components.StrikeoutStylePill
import com.example.ui.components.StrikeoutTaskTitle
import com.example.ui.components.UiStyleToggleButton
import com.example.ui.components.WidgetTransparencyControl
import com.example.ui.theme.GlassRadius
import com.example.ui.theme.GlassSpacing
import com.example.ui.theme.glass
import com.example.ui.viewmodel.HabitItemUi
import com.example.ui.viewmodel.HabitTrackerUiState
import com.example.util.HabitDateUtils
import com.example.util.LauncherIconManager
import com.example.util.SoundEffectPlayer
import com.example.util.StrikeoutHaptics
import com.example.widget.GlassNoteHabitWidgetReceiver
import kotlinx.coroutines.launch

@Composable
fun HabitsScreen(
    uiState: HabitTrackerUiState,
    onBackToTasks: () -> Unit,
    onAddHabit: (String) -> Unit,
    onToggleHabitForDate: (Long, Int) -> Unit,
    onSelectHabit: (Long?) -> Unit,
    onShiftMonth: (Int) -> Unit,
    onEditHabit: (Long) -> Unit,
    onSetHabitReminder: (Long, Boolean, Int?, Int?) -> Unit,
    onSetReminderRingtone: (String?) -> Unit = {},
    onDeleteHabit: (Long) -> Unit,
    onSelectCalendarMarkStyle: (CalendarMarkStyle) -> Unit,
    onSelectTransparency: (Int) -> Unit,
    onSelectStrikeoutStyle: (StrikeoutStyle) -> Unit,
    onToggleHabitCelebration: (Boolean) -> Unit,
    onToggleHabitWidgetMinimized: () -> Unit,
    onSetUseClassicUi: (Boolean) -> Unit = {},
    onLaunchQuickAddHabitOverlay: () -> Unit,
    onTransparencyPeekChanged: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var draftHabit by rememberSaveable { mutableStateOf("") }
    var showCustomizeCard by rememberSaveable { mutableStateOf(false) }
    var activeCelebration by remember { mutableStateOf<CelebrationEvent?>(null) }
    var reminderDialogHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var deleteConfirmHabit by remember { mutableStateOf<HabitEntity?>(null) }
    val notificationDeniedMsg = stringResource(R.string.habit_reminder_permission_denied)

    BackHandler {
        when {
            reminderDialogHabit != null -> reminderDialogHabit = null
            deleteConfirmHabit != null -> deleteConfirmHabit = null
            showCustomizeCard -> showCustomizeCard = false
            else -> onBackToTasks()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (!granted) {
            scope.launch {
                snackbarHostState.showSnackbar(notificationDeniedMsg)
            }
        }
    }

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
        label = "habits_chrome_alpha",
    )

    val palette = MaterialTheme.glass
    val isLightMode = uiState.preferences.isLightMode
    val activePreset = uiState.preferences.themePreset
    val celebrationEnabled = uiState.preferences.habitCelebrationEnabled
    val vibrationEnabled = uiState.preferences.strikeoutVibrationEnabled
    val soundEnabled = uiState.preferences.completionSoundEnabled
    val doneColor = palette.success

    LaunchedEffect(celebrationEnabled) {
        if (!celebrationEnabled) {
            activeCelebration = null
        }
    }

    val animatedAccent by animateColorAsState(
        targetValue = activePreset.accentColor(isLightMode),
        animationSpec = tween(durationMillis = 180),
        label = "habits_screen_accent",
    )

    val handleToggleHabitToday: (Long) -> Unit = { habitId ->
        val item = uiState.habits.firstOrNull { it.habit.id == habitId }
        val wasDone = item?.isDoneToday == true
        if (item != null && !wasDone) {
            if (vibrationEnabled) {
                StrikeoutHaptics.playStrikeoutFeel(context)
            }
            if (soundEnabled) {
                SoundEffectPlayer.playCheckOffChime(context)
            }
            if (celebrationEnabled) {
                val remaining = (uiState.habits.size - uiState.doneTodayCount - 1).coerceAtLeast(0)
                val newStreak = HabitDateUtils.currentStreak(
                    item.completedDateKeys + uiState.todayKey,
                    uiState.todayKey,
                )
                activeCelebration = CelebrationEvent(
                    eventId = System.nanoTime(),
                    taskTitle = item.habit.title,
                    tag = TaskTag.NONE,
                    remainingActiveCount = remaining,
                    isHabit = true,
                    streakDays = newStreak,
                )
            }
        } else if (item != null && wasDone && soundEnabled) {
            SoundEffectPlayer.playUncheckTap(context)
        }
        onToggleHabitForDate(habitId, uiState.todayKey)
    }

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
                                center = Offset(900f, 160f),
                                radius = 820f,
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
                            text = stringResource(R.string.nav_habits),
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
                        val allHabitsDone = uiState.habits.isNotEmpty() && uiState.doneTodayCount == uiState.habits.size
                        val subtitleText = if (isClassicUi) {
                            when {
                                uiState.habits.isEmpty() -> stringResource(R.string.classic_habits_empty_subtitle)
                                else -> stringResource(
                                    R.string.classic_habits_done_of_total,
                                    uiState.doneTodayCount,
                                    uiState.habits.size,
                                )
                            }
                        } else {
                            when {
                                uiState.habits.isEmpty() -> stringResource(R.string.habits_empty_subtitle)
                                allHabitsDone -> stringResource(R.string.habits_all_done_today)
                                else -> stringResource(
                                    R.string.habits_done_of_total,
                                    uiState.doneTodayCount,
                                    uiState.habits.size,
                                )
                            }
                        }
                        Text(
                            text = subtitleText,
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
                            color = when {
                                allHabitsDone -> doneColor
                                isClassicUi -> animatedAccent
                                else -> palette.textSecondary
                            },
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
                                    requestPinHabitWidget(
                                        context = context,
                                        onFeedback = { message ->
                                            scope.launch { snackbarHostState.showSnackbar(message) }
                                        },
                                    )
                                }
                                .padding(horizontal = 10.dp)
                                .testTag("pin_habit_widget_button"),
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

                // Scrollable content — today's habits first, analytics & widget preview below
                val habitCustomizeCard: @Composable () -> Unit = {
                    val cardShape = remember { RoundedCornerShape(GlassRadius.Medium) }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = GlassSpacing.Screen)
                            .clip(cardShape)
                            .background(
                                if (isClassicUi) {
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            palette.glassSheenTop.copy(alpha = (if (isLightMode) 0.5f else 0.14f) * chromeAlpha),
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
                                width = if (isClassicUi) 1.dp else 0.75.dp,
                                color = if (isClassicUi) {
                                    activePreset.borderColor(isLightMode, isClassicUi = true).copy(alpha = 0.5f * chromeAlpha)
                                } else {
                                    palette.glassBorderSubtle.copy(alpha = chromeAlpha)
                                },
                                shape = cardShape,
                            ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer { alpha = chromeAlpha }
                                .heightIn(min = 58.dp)
                                .clickable(enabled = !isScrubbingTransparency) {
                                    showCustomizeCard = !showCustomizeCard
                                }
                                .padding(horizontal = GlassSpacing.Lg, vertical = GlassSpacing.Md)
                                .testTag("habit_calendar_settings_toggle"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (isClassicUi) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(GlassRadius.Small))
                                        .background(animatedAccent.copy(alpha = 0.16f))
                                        .border(0.9.dp, animatedAccent.copy(alpha = 0.48f), RoundedCornerShape(GlassRadius.Small)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_ui_tune),
                                        contentDescription = null,
                                        tint = animatedAccent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            } else {
                                Icon(
                                    painter = painterResource(R.drawable.ic_ui_tune),
                                    contentDescription = null,
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(GlassSpacing.Md))
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = GlassSpacing.Sm),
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
                                        R.string.customize_habits_summary_format,
                                        uiState.preferences.calendarMarkStyle.displayName,
                                        uiState.preferences.widgetTransparency,
                                        uiState.preferences.strikeoutStyle.displayName,
                                    ),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                painter = painterResource(
                                    if (showCustomizeCard) R.drawable.ic_ui_expand_less
                                    else R.drawable.ic_ui_expand_more
                                ),
                                contentDescription = stringResource(
                                    if (showCustomizeCard) R.string.customize_collapse_cd
                                    else R.string.customize_expand_cd
                                ),
                                tint = palette.textMuted,
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        AnimatedVisibility(
                            visible = showCustomizeCard,
                            enter = fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                                expandVertically(tween(220, easing = FastOutSlowInEasing)),
                            exit = fadeOut(tween(150, easing = FastOutSlowInEasing)) +
                                shrinkVertically(tween(190, easing = FastOutSlowInEasing)),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 18.dp),
                            ) {
                                HorizontalDivider(
                                    modifier = Modifier
                                        .graphicsLayer { alpha = chromeAlpha }
                                        .padding(horizontal = GlassSpacing.Lg),
                                    color = palette.glassBorderSubtle.copy(alpha = 0.7f),
                                    thickness = 0.5.dp,
                                )
                                Spacer(modifier = Modifier.height(GlassSpacing.Lg))

                                Column(
                                    modifier = Modifier
                                        .padding(horizontal = GlassSpacing.Lg)
                                        .graphicsLayer { alpha = chromeAlpha },
                                ) {
                                    CalendarMarkStyleSelector(
                                        selectedStyle = uiState.preferences.calendarMarkStyle,
                                        accentColor = animatedAccent,
                                        onSelectStyle = onSelectCalendarMarkStyle,
                                    )
                                }

                                Spacer(modifier = Modifier.height(GlassSpacing.Lg))

                                Box(modifier = Modifier.padding(horizontal = 6.dp)) {
                                    WidgetTransparencyControl(
                                        transparencyPercent = uiState.preferences.widgetTransparency,
                                        accentColor = animatedAccent,
                                        isScrubbing = isScrubbingTransparency,
                                        onScrubStateChanged = { scrubbing, live ->
                                            isScrubbingTransparency = scrubbing
                                            scrubPreviewPercent = live
                                        },
                                        onSelectTransparency = onSelectTransparency,
                                        onBoundsYChanged = { centerY ->
                                            sliderCenterY = centerY
                                        },
                                    )
                                }

                                Spacer(modifier = Modifier.height(GlassSpacing.Lg))

                                Column(
                                    modifier = Modifier
                                        .padding(horizontal = GlassSpacing.Lg)
                                        .graphicsLayer { alpha = chromeAlpha },
                                ) {
                                    Text(
                                        text = stringResource(R.string.customize_strikeout_style),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(modifier = Modifier.height(GlassSpacing.Sm))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(GlassSpacing.Sm),
                                    ) {
                                        StrikeoutStyle.entries.forEach { strike ->
                                            StrikeoutStylePill(
                                                strikeStyle = strike,
                                                isSelected = strike == uiState.preferences.strikeoutStyle,
                                                accentColor = animatedAccent,
                                                onClick = { onSelectStrikeoutStyle(strike) },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(GlassSpacing.Lg))

                                    CustomizeToggleRow(
                                        iconRes = R.drawable.ic_ui_auto_awesome,
                                        title = stringResource(R.string.customize_habit_celebration_title),
                                        subtitle = stringResource(R.string.customize_habit_celebration_subtitle),
                                        enabled = celebrationEnabled,
                                        accentColor = animatedAccent,
                                        badgeTextColor = activePreset.badgeTextColor(isLightMode),
                                        switchTestTag = "toggle_habit_celebration",
                                        onToggle = onToggleHabitCelebration,
                                    )
                                }
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(top = GlassSpacing.Xs, bottom = GlassSpacing.Section),
                ) {
                    if (isClassicUi) {
                        // Classic order: Widget preview -> Streak bar -> Calendar -> Customize -> Daily Habits list
                        item(key = "classic_habit_widget_preview") {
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
                                LiveHabitWidgetPreviewCard(
                                    theme = activePreset,
                                    widgetTransparency = uiState.preferences.widgetTransparency,
                                    minimizedCornerStyle = uiState.preferences.minimizedCornerStyle,
                                    expandedCornerStyle = uiState.preferences.expandedCornerStyle,
                                    strikeoutStyle = uiState.preferences.strikeoutStyle,
                                    habits = uiState.habits,
                                    isMinimized = uiState.preferences.isHabitWidgetMinimized,
                                    celebrationEnabled = celebrationEnabled,
                                    onToggleMinimized = onToggleHabitWidgetMinimized,
                                    onToggleHabitToday = handleToggleHabitToday,
                                    onSelectHabit = { habitId -> onSelectHabit(habitId) },
                                    onQuickAddClick = onLaunchQuickAddHabitOverlay,
                                )
                            }
                            Spacer(modifier = Modifier.height(GlassSpacing.Lg))
                        }

                        item(key = "classic_habit_streak_bar") {
                            HabitStreakBarCard(
                                habits = uiState.habits,
                                selectedHabitId = uiState.selectedHabitId,
                                logsByDateKey = uiState.logsByDateKey,
                                todayKey = uiState.todayKey,
                                accentColor = animatedAccent,
                                modifier = Modifier
                                    .graphicsLayer { alpha = chromeAlpha }
                                    .padding(horizontal = GlassSpacing.Screen),
                            )
                            Spacer(modifier = Modifier.height(GlassSpacing.Lg))
                        }

                        item(key = "classic_habit_calendar") {
                            HabitCalendarCard(
                                habits = uiState.habits,
                                selectedHabitId = uiState.selectedHabitId,
                                logsByDateKey = uiState.logsByDateKey,
                                displayedYear = uiState.displayedYear,
                                displayedMonth = uiState.displayedMonth,
                                todayKey = uiState.todayKey,
                                markStyle = uiState.preferences.calendarMarkStyle,
                                accentColor = animatedAccent,
                                onSelectHabit = onSelectHabit,
                                onShiftMonth = onShiftMonth,
                                modifier = Modifier
                                    .graphicsLayer { alpha = chromeAlpha }
                                    .padding(horizontal = GlassSpacing.Screen),
                            )
                            Spacer(modifier = Modifier.height(GlassSpacing.Lg))
                        }

                        item(key = "classic_calendar_style_settings") {
                            habitCustomizeCard()
                            Spacer(modifier = Modifier.height(GlassSpacing.Lg))
                        }
                    }

                    // Daily Habits list header & items
                    item(key = "habits_list_header") {
                        Text(
                            text = stringResource(
                                if (isClassicUi) R.string.classic_section_daily_habits
                                else R.string.section_today
                            ),
                            style = if (isClassicUi) {
                                MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                            } else {
                                MaterialTheme.typography.titleSmall
                            },
                            color = if (isClassicUi) animatedAccent else palette.textSecondary,
                            modifier = Modifier
                                .graphicsLayer { alpha = chromeAlpha }
                                .padding(horizontal = GlassSpacing.Screen, vertical = GlassSpacing.Xs),
                        )
                        Spacer(modifier = Modifier.height(GlassSpacing.Xs))
                    }

                    if (uiState.isLoaded && uiState.habits.isEmpty()) {
                        item(key = "habits_empty_state") {
                            val emptyShape = RoundedCornerShape(GlassRadius.Medium)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer { alpha = chromeAlpha }
                                    .padding(horizontal = GlassSpacing.Screen, vertical = if (isClassicUi) 8.dp else 24.dp)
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
                                            painter = painterResource(R.drawable.ic_ui_repeat),
                                            contentDescription = null,
                                            tint = animatedAccent,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                                Text(
                                    text = stringResource(R.string.habits_empty_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.habits_empty_body),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.widthIn(max = 280.dp),
                                )
                            }
                        }
                    } else {
                        items(
                            items = uiState.habits,
                            key = { item -> item.habit.id },
                        ) { item ->
                            HabitItemCard(
                                item = item,
                                isSelected = uiState.selectedHabitId == item.habit.id,
                                accentColor = animatedAccent,
                                doneColor = doneColor,
                                strikeoutStyle = uiState.preferences.strikeoutStyle,
                                celebrationEnabled = celebrationEnabled,
                                onToggleToday = { handleToggleHabitToday(item.habit.id) },
                                onSelect = {
                                    val next = if (uiState.selectedHabitId == item.habit.id) null else item.habit.id
                                    onSelectHabit(next)
                                },
                                onEdit = { onEditHabit(item.habit.id) },
                                onOpenReminder = { reminderDialogHabit = item.habit },
                                onDelete = { deleteConfirmHabit = item.habit },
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
                        // Quiet Premium: analytics, widget preview, and customize below today's habits
                        item(key = "habit_streak_bar") {
                            Spacer(modifier = Modifier.height(GlassSpacing.Section))
                            HabitStreakBarCard(
                                habits = uiState.habits,
                                selectedHabitId = uiState.selectedHabitId,
                                logsByDateKey = uiState.logsByDateKey,
                                todayKey = uiState.todayKey,
                                accentColor = animatedAccent,
                                modifier = Modifier
                                    .graphicsLayer { alpha = chromeAlpha }
                                    .padding(horizontal = GlassSpacing.Screen),
                            )
                            Spacer(modifier = Modifier.height(GlassSpacing.Lg))
                        }

                        item(key = "habit_calendar") {
                            HabitCalendarCard(
                                habits = uiState.habits,
                                selectedHabitId = uiState.selectedHabitId,
                                logsByDateKey = uiState.logsByDateKey,
                                displayedYear = uiState.displayedYear,
                                displayedMonth = uiState.displayedMonth,
                                todayKey = uiState.todayKey,
                                markStyle = uiState.preferences.calendarMarkStyle,
                                accentColor = animatedAccent,
                                onSelectHabit = onSelectHabit,
                                onShiftMonth = onShiftMonth,
                                modifier = Modifier
                                    .graphicsLayer { alpha = chromeAlpha }
                                    .padding(horizontal = GlassSpacing.Screen),
                            )
                        }

                        item(key = "habit_widget_preview") {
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
                                LiveHabitWidgetPreviewCard(
                                    theme = activePreset,
                                    widgetTransparency = uiState.preferences.widgetTransparency,
                                    minimizedCornerStyle = uiState.preferences.minimizedCornerStyle,
                                    expandedCornerStyle = uiState.preferences.expandedCornerStyle,
                                    strikeoutStyle = uiState.preferences.strikeoutStyle,
                                    habits = uiState.habits,
                                    isMinimized = uiState.preferences.isHabitWidgetMinimized,
                                    celebrationEnabled = celebrationEnabled,
                                    onToggleMinimized = onToggleHabitWidgetMinimized,
                                    onToggleHabitToday = handleToggleHabitToday,
                                    onSelectHabit = { habitId -> onSelectHabit(habitId) },
                                    onQuickAddClick = onLaunchQuickAddHabitOverlay,
                                )
                            }
                        }

                        item(key = "calendar_style_settings") {
                            Spacer(modifier = Modifier.height(GlassSpacing.Lg))
                            habitCustomizeCard()
                        }
                    }
                }

                // 6. Floating frosted quick-add habit dock
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = chromeAlpha }
                        .background(palette.canvasBackground)
                        .imePadding()
                        .padding(horizontal = GlassSpacing.Screen, vertical = 10.dp),
                ) {
                    FloatingQuickAddHabitDock(
                        text = draftHabit,
                        onTextChange = { draftHabit = it.take(TaskRepository.MAX_TITLE_LENGTH) },
                        onSubmit = {
                            if (draftHabit.isNotBlank()) {
                                onAddHabit(draftHabit)
                                draftHabit = ""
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
                    modifier = Modifier.testTag("peek_habit_widget_preview"),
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
                    LiveHabitWidgetPreviewCard(
                        theme = activePreset,
                        widgetTransparency = scrubPreviewPercent,
                        minimizedCornerStyle = uiState.preferences.minimizedCornerStyle,
                        expandedCornerStyle = uiState.preferences.expandedCornerStyle,
                        strikeoutStyle = uiState.preferences.strikeoutStyle,
                        habits = uiState.habits,
                        isMinimized = uiState.preferences.isHabitWidgetMinimized,
                        celebrationEnabled = celebrationEnabled,
                        onToggleMinimized = {},
                        onToggleHabitToday = {},
                        onSelectHabit = {},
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

            reminderDialogHabit?.let { targetHabit ->
                HabitReminderDialog(
                    habitTitle = targetHabit.title,
                    initialEnabled = targetHabit.reminderEnabled,
                    initialHour = targetHabit.reminderHour,
                    initialMinute = targetHabit.reminderMinute,
                    initialRingtoneUri = uiState.preferences.reminderRingtoneUri,
                    activePreset = activePreset,
                    onSave = { enabled, hour, minute, ringtoneUri ->
                        if (ringtoneUri != uiState.preferences.reminderRingtoneUri) {
                            onSetReminderRingtone(ringtoneUri)
                        }
                        onSetHabitReminder(targetHabit.id, enabled, hour, minute)
                        reminderDialogHabit = null
                        val formatted = HabitReminderScheduler.formatReminderTime(context, hour, minute)
                        if (enabled) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS,
                                ) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Daily alarm set for $formatted")
                                }
                            }
                        } else {
                            scope.launch {
                                snackbarHostState.showSnackbar("Reminder paused for ${targetHabit.title}")
                            }
                        }
                    },
                    onRemove = {
                        onSetHabitReminder(targetHabit.id, false, null, null)
                        reminderDialogHabit = null
                        scope.launch {
                            snackbarHostState.showSnackbar("Reminder removed")
                        }
                    },
                    onDismiss = { reminderDialogHabit = null },
                )
            }

            deleteConfirmHabit?.let { targetHabit ->
                AlertDialog(
                    onDismissRequest = { deleteConfirmHabit = null },
                    containerColor = palette.surface,
                    shape = RoundedCornerShape(GlassRadius.Large),
                    title = {
                        Text(
                            text = stringResource(R.string.habit_delete_dialog_title),
                            color = palette.textPrimary,
                        )
                    },
                    text = {
                        Text(
                            text = stringResource(R.string.habit_delete_dialog_message, targetHabit.title),
                            color = palette.textSecondary,
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                onDeleteHabit(targetHabit.id)
                                deleteConfirmHabit = null
                            },
                            modifier = Modifier.testTag("confirm_delete_habit_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.action_delete),
                                color = palette.danger,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { deleteConfirmHabit = null },
                            modifier = Modifier.testTag("cancel_delete_habit_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.action_cancel),
                                color = palette.textSecondary,
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun HabitItemCard(
    item: HabitItemUi,
    isSelected: Boolean,
    accentColor: Color,
    doneColor: Color,
    strikeoutStyle: StrikeoutStyle,
    celebrationEnabled: Boolean,
    onToggleToday: () -> Unit,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onOpenReminder: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val palette = MaterialTheme.glass
    val cardShape = remember { RoundedCornerShape(GlassRadius.Medium) }
    val borderColor by animateColorAsState(
        targetValue = when {
            isSelected -> accentColor.copy(alpha = 0.65f)
            else -> palette.glassBorderSubtle
        },
        animationSpec = tween(160),
        label = "habit_card_border",
    )
    val hasActiveReminder = item.habit.reminderEnabled &&
        item.habit.reminderHour != null &&
        item.habit.reminderMinute != null
    val reminderLabel = remember(context, item.habit.reminderHour, item.habit.reminderMinute, hasActiveReminder) {
        if (hasActiveReminder) {
            HabitReminderScheduler.formatReminderTime(
                context,
                item.habit.reminderHour!!,
                item.habit.reminderMinute!!,
            )
        } else {
            null
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(
                if (palette.isClassicUi) {
                    Brush.verticalGradient(
                        colors = listOf(
                            palette.glassSheenTop.copy(alpha = if (palette.isLight) 0.45f else 0.12f),
                            palette.glassSurface,
                        )
                    )
                } else {
                    Brush.verticalGradient(colors = listOf(palette.surface, palette.surface))
                }
            )
            .border(
                width = if (palette.isClassicUi) 1.dp else 0.75.dp,
                color = if (palette.isClassicUi && isSelected) accentColor.copy(alpha = 0.75f) else borderColor,
                shape = cardShape,
            )
            .clickable(onClick = onSelect)
            .padding(start = 6.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
            .testTag("habit_item_${item.habit.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onToggleToday)
                .testTag("habit_check_${item.habit.id}"),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedGlassCheckbox(
                checked = item.isDoneToday,
                accentColor = doneColor,
                celebrationEnabled = celebrationEnabled,
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 4.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(end = 6.dp),
            ) {
                StrikeoutTaskTitle(
                    text = item.habit.title,
                    isCompleted = item.isDoneToday,
                    strikeoutStyle = strikeoutStyle,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = if (item.isDoneToday) FontWeight.Normal else FontWeight.Medium,
                    ),
                    color = if (item.isDoneToday) palette.textMuted else palette.textPrimary,
                    strikeColor = doneColor,
                    celebrationEnabled = celebrationEnabled,
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                Text(
                    text = if (item.currentStreak > 0) {
                        stringResource(R.string.habit_streak_days, item.currentStreak)
                    } else {
                        stringResource(R.string.habit_no_streak)
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (item.currentStreak > 0) doneColor else palette.textMuted,
                    maxLines = 1,
                    softWrap = false,
                )

                // Quiet inline reminder button (no boxed pill clutter)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onOpenReminder)
                        .testTag("habit_reminder_chip_${item.habit.id}"),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (reminderLabel != null) accentColor.copy(alpha = 0.12f)
                                else Color.Transparent
                            )
                            .padding(horizontal = if (reminderLabel != null) 6.dp else 0.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_ui_alarm),
                            contentDescription = stringResource(R.string.cd_set_habit_reminder),
                            tint = if (reminderLabel != null) accentColor else palette.textMuted,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = reminderLabel ?: stringResource(R.string.habit_reminder_add),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (reminderLabel != null) FontWeight.Medium else FontWeight.Normal,
                                fontFeatureSettings = "tnum",
                            ),
                            color = if (reminderLabel != null) accentColor else palette.textMuted,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                if (isSelected) {
                    Text(
                        text = stringResource(R.string.habit_calendar_active),
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }

        IconButton(
            onClick = onEdit,
            modifier = Modifier
                .size(48.dp)
                .testTag("edit_habit_${item.habit.id}"),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_ui_edit),
                contentDescription = stringResource(R.string.cd_edit_habit),
                tint = palette.textSecondary,
                modifier = Modifier.size(17.dp),
            )
        }
        IconButton(
            onClick = onDelete,
            modifier = Modifier
                .size(48.dp)
                .testTag("delete_habit_${item.habit.id}"),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_ui_close),
                contentDescription = stringResource(R.string.cd_delete_habit),
                tint = palette.textMuted,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

@Composable
private fun FloatingQuickAddHabitDock(
    text: String,
    onTextChange: (String) -> Unit,
    onSubmit: () -> Unit,
    activePreset: GlassThemePreset,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.glass
    val animatedAccent by animateColorAsState(
        targetValue = activePreset.accentColor(palette.isLight),
        animationSpec = tween(180),
        label = "habit_dock_accent",
    )
    val dockShape = remember { RoundedCornerShape(GlassRadius.Large) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = palette.dockBackground,
        shape = dockShape,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(0.75.dp, palette.glassBorderSubtle, dockShape)
                .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 10.dp),
            ) {
                if (text.isEmpty()) {
                    Text(
                        text = stringResource(R.string.habit_add_hint),
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = text,
                    onValueChange = onTextChange,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.textPrimary),
                    cursorBrush = SolidColor(animatedAccent),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { onSubmit() },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("habit_add_input"),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            val canSubmit = text.isNotBlank()
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(GlassRadius.Medium))
                    .background(if (canSubmit) animatedAccent else palette.surfaceVariant)
                    .clickable(enabled = canSubmit, onClick = onSubmit)
                    .testTag("habit_add_submit_button"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_ui_add),
                    contentDescription = stringResource(R.string.cd_add_habit),
                    tint = if (canSubmit) activePreset.badgeTextColor(palette.isLight) else palette.textMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

private fun requestPinHabitWidget(
    context: Context,
    onFeedback: (String) -> Unit,
) {
    val prompt = context.getString(R.string.pin_habits_prompt)
    val fallback = context.getString(R.string.pin_habits_fallback)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val provider = ComponentName(context, GlassNoteHabitWidgetReceiver::class.java)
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
