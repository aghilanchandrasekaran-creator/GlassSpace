package com.example.ui.quickadd

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.glance.action.ActionParameters
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.repository.HabitRepository
import com.example.data.repository.TaskRepository
import com.example.model.GlassThemePreset
import com.example.model.TaskTag
import com.example.model.WidgetCornerStyle
import com.example.reminder.HabitReminderScheduler
import com.example.ui.components.HabitReminderDialog
import com.example.ui.components.TaskTagSelectorRow
import com.example.ui.theme.GlassNoteTheme
import com.example.ui.theme.glass
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class QuickAddActivity : ComponentActivity() {

    private var editTaskIdState = mutableLongStateOf(-1L)
    private var isHabitModeState = mutableStateOf(false)
    private var editHabitIdState = mutableLongStateOf(-1L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawable(ColorDrawable(AndroidColor.TRANSPARENT))
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (savedInstanceState != null) {
            isHabitModeState.value = savedInstanceState.getBoolean(STATE_IS_HABIT, false)
            editHabitIdState.longValue = savedInstanceState.getLong(STATE_HABIT_ID, -1L)
            editTaskIdState.longValue = savedInstanceState.getLong(STATE_TASK_ID, -1L)
        } else {
            applyIntent(intent)
        }

        val repository = TaskRepository.getInstance(applicationContext)
        val habitRepository = HabitRepository.getInstance(applicationContext)

        setContent {
            val prefsState by repository.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = null
            )
            val scope = rememberCoroutineScope()
            val isHabitMode = isHabitModeState.value
            val editTaskId = editTaskIdState.longValue
            val editHabitId = editHabitIdState.longValue
            val sessionKey = "${isHabitMode}_${editTaskId}_${editHabitId}"

            var draftTitle by rememberSaveable(sessionKey) { mutableStateOf("") }
            var draftCompleted by rememberSaveable(sessionKey) { mutableStateOf(false) }
            var draftTagId by rememberSaveable(sessionKey) { mutableStateOf(TaskTag.NONE.id) }
            var draftReminderEnabled by rememberSaveable(sessionKey) { mutableStateOf(false) }
            var draftReminderHour by rememberSaveable(sessionKey) { mutableStateOf<Int?>(null) }
            var draftReminderMinute by rememberSaveable(sessionKey) { mutableStateOf<Int?>(null) }
            var hasHydrated by rememberSaveable(sessionKey) {
                mutableStateOf(if (isHabitMode) editHabitId <= 0L else editTaskId <= 0L)
            }
            var isSubmitting by remember(sessionKey) { mutableStateOf(false) }
            var errorText by remember(sessionKey) { mutableStateOf<String?>(null) }

            val emptyTitleError = stringResource(R.string.quick_add_error_empty)
            val missingItemError = stringResource(R.string.quick_add_error_missing_item)

            LaunchedEffect(sessionKey) {
                if (hasHydrated) return@LaunchedEffect
                if (isHabitMode && editHabitId > 0L) {
                    val existing = habitRepository.getHabitById(editHabitId)
                    if (existing != null) {
                        draftTitle = existing.title
                        draftCompleted = habitRepository.isHabitCompletedForDate(editHabitId)
                        draftReminderEnabled = existing.reminderEnabled
                        draftReminderHour = existing.reminderHour
                        draftReminderMinute = existing.reminderMinute
                    } else {
                        errorText = missingItemError
                    }
                    draftTagId = TaskTag.NONE.id
                } else if (!isHabitMode && editTaskId > 0L) {
                    val existing = repository.getTaskById(editTaskId)
                    if (existing != null) {
                        draftTitle = existing.title
                        draftCompleted = existing.isCompleted
                        draftTagId = existing.tag.id
                    } else {
                        errorText = missingItemError
                    }
                }
                hasHydrated = true
            }

            val prefs = prefsState
            if (prefs != null) {
                GlassNoteTheme(
                    activePreset = prefs.themePreset,
                    isLightMode = prefs.isLightMode,
                ) {
                    if (hasHydrated) {
                        HomeScreenFloatingBar(
                            isHabitMode = isHabitMode,
                            isEditMode = if (isHabitMode) editHabitId > 0L else editTaskId > 0L,
                            title = draftTitle,
                            isCompleted = draftCompleted,
                            selectedTag = TaskTag.fromId(draftTagId),
                            reminderEnabled = draftReminderEnabled,
                            reminderHour = draftReminderHour,
                            reminderMinute = draftReminderMinute,
                            reminderRingtoneUri = prefs.reminderRingtoneUri,
                            isSubmitting = isSubmitting,
                            errorMessage = errorText,
                            activePreset = prefs.themePreset,
                            cornerStyle = prefs.expandedCornerStyle,
                            onTitleChange = {
                                draftTitle = it.take(TaskRepository.MAX_TITLE_LENGTH)
                                if (errorText != null) errorText = null
                            },
                            onToggleCompleted = { draftCompleted = !draftCompleted },
                            onSelectTag = { draftTagId = it.id },
                            onReminderChange = { enabled, hour, minute, ringtoneUri ->
                                draftReminderEnabled = enabled
                                draftReminderHour = hour
                                draftReminderMinute = minute
                                if (ringtoneUri != prefs.reminderRingtoneUri) {
                                    scope.launch {
                                        habitRepository.setReminderRingtoneUri(ringtoneUri)
                                    }
                                }
                            },
                            onSubmit = {
                                if (isSubmitting) return@HomeScreenFloatingBar
                                if (draftTitle.isBlank()) {
                                    errorText = emptyTitleError
                                    return@HomeScreenFloatingBar
                                }
                                isSubmitting = true
                                errorText = null
                                scope.launch {
                                    try {
                                        val selectedTag = TaskTag.fromId(draftTagId)
                                        if (isHabitMode) {
                                            if (editHabitId > 0L) {
                                                val updated = habitRepository.updateHabitTitle(editHabitId, draftTitle)
                                                if (!updated) {
                                                    errorText = missingItemError
                                                    return@launch
                                                }
                                                habitRepository.setHabitReminder(
                                                    editHabitId,
                                                    draftReminderEnabled,
                                                    draftReminderHour,
                                                    draftReminderMinute,
                                                )
                                                val wasDone = habitRepository.isHabitCompletedForDate(editHabitId)
                                                if (wasDone != draftCompleted) {
                                                    habitRepository.toggleHabitForDate(editHabitId)
                                                }
                                                finishOverlay()
                                            } else if (
                                                habitRepository.addHabit(
                                                    rawTitle = draftTitle,
                                                    reminderEnabled = draftReminderEnabled,
                                                    reminderHour = draftReminderHour,
                                                    reminderMinute = draftReminderMinute,
                                                )
                                            ) {
                                                finishOverlay()
                                            } else {
                                                errorText = emptyTitleError
                                            }
                                        } else {
                                            if (editTaskId > 0L) {
                                                val updated = repository.updateTask(
                                                    editTaskId,
                                                    draftTitle,
                                                    draftCompleted,
                                                    selectedTag,
                                                )
                                                if (!updated) {
                                                    errorText = missingItemError
                                                    return@launch
                                                }
                                                finishOverlay()
                                            } else if (repository.addTask(draftTitle, selectedTag)) {
                                                finishOverlay()
                                            } else {
                                                errorText = emptyTitleError
                                            }
                                        }
                                    } finally {
                                        isSubmitting = false
                                    }
                                }
                            },
                            onDeleteTask = {
                                if (isSubmitting) return@HomeScreenFloatingBar
                                isSubmitting = true
                                scope.launch {
                                    try {
                                        if (isHabitMode && editHabitId > 0L) {
                                            habitRepository.deleteHabit(editHabitId)
                                        } else if (!isHabitMode && editTaskId > 0L) {
                                            repository.deleteTask(editTaskId)
                                        }
                                        finishOverlay()
                                    } finally {
                                        isSubmitting = false
                                    }
                                }
                            },
                            onDismiss = { finishOverlay() },
                        )
                    }
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(STATE_IS_HABIT, isHabitModeState.value)
        outState.putLong(STATE_HABIT_ID, editHabitIdState.longValue)
        outState.putLong(STATE_TASK_ID, editTaskIdState.longValue)
        super.onSaveInstanceState(outState)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyIntent(intent)
    }

    private fun applyIntent(intent: Intent?) {
        val isHabit = runCatching {
            intent?.getBooleanExtra(EXTRA_IS_HABIT, false) == true ||
                intent?.extras?.getBoolean(KEY_IS_HABIT.name, false) == true
        }.getOrDefault(false)
        val habitId = extractLongExtra(intent, EXTRA_HABIT_ID, KEY_HABIT_ID.name)
        isHabitModeState.value = isHabit || habitId > 0L
        editHabitIdState.longValue = habitId
        editTaskIdState.longValue = if (isHabitModeState.value) -1L else extractEditTaskId(intent)
    }

    private fun finishOverlay() {
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, android.R.anim.fade_out)
    }

    private fun extractEditTaskId(intent: Intent?): Long =
        extractLongExtra(intent, EXTRA_TASK_ID, KEY_TASK_ID.name)

    private fun extractLongExtra(intent: Intent?, directKey: String, paramKey: String): Long {
        if (intent == null) return -1L
        return runCatching {
            val direct = intent.getLongExtra(directKey, -1L)
            if (direct > 0L) direct else (intent.extras?.getLong(paramKey, -1L) ?: -1L)
        }.getOrDefault(-1L)
    }

    companion object {
        private const val STATE_IS_HABIT = "state_is_habit"
        private const val STATE_HABIT_ID = "state_habit_id"
        private const val STATE_TASK_ID = "state_task_id"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_HABIT_ID = "extra_habit_id"
        const val EXTRA_IS_HABIT = "extra_is_habit"
        val KEY_TASK_ID = ActionParameters.Key<Long>(EXTRA_TASK_ID)
        val KEY_HABIT_ID = ActionParameters.Key<Long>(EXTRA_HABIT_ID)
        val KEY_IS_HABIT = ActionParameters.Key<Boolean>(EXTRA_IS_HABIT)
    }
}

@Composable
private fun HomeScreenFloatingBar(
    isHabitMode: Boolean,
    isEditMode: Boolean,
    title: String,
    isCompleted: Boolean,
    selectedTag: TaskTag,
    reminderEnabled: Boolean,
    reminderHour: Int?,
    reminderMinute: Int?,
    reminderRingtoneUri: String?,
    isSubmitting: Boolean,
    errorMessage: String?,
    activePreset: GlassThemePreset,
    cornerStyle: WidgetCornerStyle,
    onTitleChange: (String) -> Unit,
    onToggleCompleted: () -> Unit,
    onSelectTag: (TaskTag) -> Unit,
    onReminderChange: (Boolean, Int?, Int?, String?) -> Unit,
    onSubmit: () -> Unit,
    onDeleteTask: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var showReminderDialog by rememberSaveable { mutableStateOf(false) }
    var entered by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {}

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    val barOffsetY by animateFloatAsState(
        targetValue = if (entered) 0f else 48f,
        animationSpec = spring(
            dampingRatio = 0.85f,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "floating_bar_offset",
    )
    val barAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        label = "floating_bar_alpha",
    )

    val palette = MaterialTheme.glass
    val animatedBorder by animateColorAsState(
        targetValue = activePreset.borderColor(palette.isLight),
        label = "quick_add_border",
    )
    val animatedAccent by animateColorAsState(
        targetValue = activePreset.accentColor(palette.isLight),
        label = "quick_add_accent",
    )
    val animatedGlass by animateColorAsState(
        targetValue = activePreset.glassFillColor(palette.isLight).copy(alpha = 0.95f),
        label = "quick_add_glass",
    )
    val activeTagColor by animateColorAsState(
        targetValue = if (selectedTag != TaskTag.NONE) {
            selectedTag.displayColor(palette.isLight)
        } else {
            animatedAccent
        },
        label = "quick_add_tag_color",
    )

    LaunchedEffect(Unit) {
        entered = true
        delay(60)
        runCatching { focusRequester.requestFocus() }
        keyboardController?.show()
    }

    // Transparent full-screen scrim; tapping outside on the home screen dismisses immediately.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val shape = RoundedCornerShape(cornerStyle.outerCornerDp.coerceIn(8.dp, 24.dp))
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    translationY = barOffsetY
                    alpha = barAlpha
                }
                .clip(shape)
                .background(animatedGlass)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            animatedAccent.copy(alpha = 0.14f),
                            Color.Transparent,
                        )
                    )
                )
                .border(width = 1.4.dp, color = animatedBorder, shape = shape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            if (isEditMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(enabled = !isSubmitting, onClick = onToggleCompleted)
                            .testTag("quick_edit_toggle_done"),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isCompleted) animatedAccent.copy(alpha = 0.18f) else palette.pillBackground
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isCompleted) animatedBorder else palette.pillBorder,
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_ui_check),
                                contentDescription = null,
                                tint = if (isCompleted) animatedAccent else palette.textSecondary,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(
                                    if (isCompleted) R.string.quick_add_completed else R.string.quick_add_mark_done
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isCompleted) animatedAccent else palette.textSecondary,
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onDeleteTask,
                            enabled = !isSubmitting,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("quick_edit_delete_button"),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_ui_delete_outline),
                                contentDescription = stringResource(
                                    if (isHabitMode) R.string.cd_delete_habit else R.string.cd_delete_task
                                ),
                                tint = palette.danger,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("quick_add_close_button"),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_ui_close),
                                contentDescription = stringResource(R.string.action_cancel),
                                tint = palette.textSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            if (!isHabitMode) {
                TaskTagSelectorRow(
                    selectedTag = selectedTag,
                    onSelectTag = onSelectTag,
                    testTagPrefix = "quick_add_tag",
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            } else {
                val hasActiveReminder = reminderEnabled && reminderHour != null && reminderMinute != null
                val reminderText = if (hasActiveReminder) {
                    stringResource(
                        R.string.quick_add_daily_at,
                        HabitReminderScheduler.formatReminderTime(context, reminderHour!!, reminderMinute!!),
                    )
                } else {
                    stringResource(R.string.quick_add_add_reminder)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable {
                                keyboardController?.hide()
                                showReminderDialog = true
                            }
                            .testTag("quick_add_habit_reminder_chip"),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (hasActiveReminder) animatedAccent.copy(alpha = 0.18f)
                                    else palette.pillBackground
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (hasActiveReminder) animatedBorder else palette.pillBorder,
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_ui_alarm),
                                contentDescription = stringResource(R.string.cd_set_habit_reminder),
                                tint = if (hasActiveReminder) animatedAccent else palette.textSecondary,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = reminderText,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (hasActiveReminder) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (hasActiveReminder) animatedAccent else palette.textSecondary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.danger,
                    modifier = Modifier
                        .padding(start = 16.dp, bottom = 6.dp)
                        .testTag("quick_add_error_text"),
                )
            }

            // Compact inline-style glass input bar floating right above keyboard
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(22.dp)
                        .clip(CircleShape)
                        .background(activeTagColor),
                )
                Spacer(modifier = Modifier.width(12.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 10.dp),
                ) {
                    if (title.isEmpty()) {
                        Text(
                            text = stringResource(
                                if (isHabitMode) R.string.habit_add_hint else R.string.quick_add_hint
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textMuted,
                        )
                    }
                    BasicTextField(
                        value = title,
                        onValueChange = onTitleChange,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.textPrimary),
                        cursorBrush = SolidColor(activeTagColor),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (!isSubmitting && title.isNotBlank()) {
                                    onSubmit()
                                }
                            },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .testTag("quick_add_input"),
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                val canSubmit = title.isNotBlank() && !isSubmitting
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (canSubmit) animatedAccent else animatedAccent.copy(alpha = 0.22f)
                        )
                        .clickable(enabled = canSubmit, onClick = onSubmit)
                        .testTag("quick_add_submit_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(
                            if (isEditMode) R.drawable.ic_ui_check else R.drawable.ic_ui_add
                        ),
                        contentDescription = stringResource(
                            if (isEditMode) R.string.action_save else R.string.action_add
                        ),
                        tint = if (canSubmit) activePreset.badgeTextColor(palette.isLight) else palette.textMuted,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            if (title.length >= TaskRepository.MAX_TITLE_LENGTH - 40) {
                Text(
                    text = "${title.length}/${TaskRepository.MAX_TITLE_LENGTH}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (title.length >= TaskRepository.MAX_TITLE_LENGTH) palette.danger else palette.textMuted,
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(end = 6.dp, top = 2.dp)
                        .testTag("quick_add_char_counter"),
                )
            }
        }
    }

    if (showReminderDialog && isHabitMode) {
        HabitReminderDialog(
            habitTitle = title,
            initialEnabled = reminderEnabled,
            initialHour = reminderHour,
            initialMinute = reminderMinute,
            initialRingtoneUri = reminderRingtoneUri,
            activePreset = activePreset,
            onSave = { enabled, hour, minute, ringtoneUri ->
                onReminderChange(enabled, hour, minute, ringtoneUri)
                showReminderDialog = false
                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS,
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            onRemove = {
                onReminderChange(false, null, null, reminderRingtoneUri)
                showReminderDialog = false
            },
            onDismiss = { showReminderDialog = false },
        )
    }
}
