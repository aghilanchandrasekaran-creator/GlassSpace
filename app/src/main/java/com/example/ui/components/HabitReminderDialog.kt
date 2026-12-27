package com.example.ui.components

import android.app.Activity
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.GlassThemePreset
import com.example.reminder.HabitReminderScheduler
import com.example.ui.theme.glass
import java.util.Calendar
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

private data class QuickReminderPreset(val label: String, val hour: Int, val minute: Int)

private val QUICK_REMINDER_PRESETS = listOf(
    QuickReminderPreset("7 AM", 7, 0),
    QuickReminderPreset("9 AM", 9, 0),
    QuickReminderPreset("6 PM", 18, 0),
    QuickReminderPreset("9 PM", 21, 0),
)

private val WHEEL_ITEM_HEIGHT = 48.dp
private const val WHEEL_VISIBLE_ROWS = 3

@Composable
fun HabitReminderDialog(
    habitTitle: String,
    initialEnabled: Boolean,
    initialHour: Int?,
    initialMinute: Int?,
    initialRingtoneUri: String?,
    activePreset: GlassThemePreset,
    onSave: (enabled: Boolean, hour: Int, minute: Int, ringtoneUri: String?) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val palette = MaterialTheme.glass
    val isLight = palette.isLight
    val accentColor = activePreset.accentColor(isLight)
    val badgeTextColor = activePreset.badgeTextColor(isLight)
    val is24Hour = remember(context) {
        runCatching { DateFormat.is24HourFormat(context) }.getOrDefault(false)
    }

    val safeInitHour = (initialHour ?: 18).coerceIn(0, 23)
    val safeInitMinute = (initialMinute ?: 0).coerceIn(0, 59)

    var reminderEnabled by remember {
        mutableStateOf(if (initialHour != null && initialMinute != null) initialEnabled else true)
    }
    var selectedHour24 by remember { mutableIntStateOf(safeInitHour) }
    var selectedMinute by remember { mutableIntStateOf(safeInitMinute) }
    var isPm by remember { mutableStateOf(safeInitHour >= 12) }
    var draftRingtoneUri by remember(initialRingtoneUri) { mutableStateOf(initialRingtoneUri) }
    var pickerUnavailable by remember { mutableStateOf(false) }
    var presetPulse by remember { mutableIntStateOf(0) }

    var previewRingtone by remember { mutableStateOf<Ringtone?>(null) }
    var isPreviewPlaying by remember { mutableStateOf(false) }

    fun stopPreview() {
        runCatching { previewRingtone?.stop() }
        previewRingtone = null
        isPreviewPlaying = false
    }

    fun togglePreview() {
        if (isPreviewPlaying) {
            stopPreview()
            return
        }
        val uri = HabitReminderScheduler.resolveAlarmUri(context, draftRingtoneUri) ?: return
        stopPreview()
        val ringtone = runCatching { RingtoneManager.getRingtone(context, uri) }.getOrNull() ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                ringtone.audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ringtone.isLooping = false
            }
            ringtone.play()
            previewRingtone = ringtone
            isPreviewPlaying = true
        }
    }

    DisposableEffect(Unit) {
        onDispose { stopPreview() }
    }

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data
            val pickedUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            stopPreview()
            pickerUnavailable = false
            draftRingtoneUri = when {
                pickedUri == null -> HabitReminderScheduler.SILENT_RINGTONE_URI
                else -> pickedUri.toString()
            }
        }
    }

    val ringtoneTitle = remember(context, draftRingtoneUri) {
        HabitReminderScheduler.resolveRingtoneTitle(context, draftRingtoneUri)
    }
    val isSilentRingtone = draftRingtoneUri?.trim() == HabitReminderScheduler.SILENT_RINGTONE_URI

    val displayHour12 = remember(selectedHour24) {
        val mod = selectedHour24 % 12
        if (mod == 0) 12 else mod
    }

    val hasExistingReminder = initialEnabled && initialHour != null && initialMinute != null
    val cardShape = remember { RoundedCornerShape(28.dp) }
    val innerCardColor = palette.surfaceVariant

    val pausedLabel = stringResource(R.string.habit_reminder_paused)
    val nextRingSummary = remember(selectedHour24, selectedMinute, reminderEnabled, context, pausedLabel) {
        if (!reminderEnabled) {
            pausedLabel
        } else {
            val now = System.currentTimeMillis()
            val nextMillis = HabitReminderScheduler.computeNextTriggerMillis(
                hour = selectedHour24,
                minute = selectedMinute,
                nowMillis = now,
            )
            val nowCal = Calendar.getInstance().apply { timeInMillis = now }
            val nextCal = Calendar.getInstance().apply { timeInMillis = nextMillis }
            val isToday = nowCal.get(Calendar.DAY_OF_YEAR) == nextCal.get(Calendar.DAY_OF_YEAR) &&
                nowCal.get(Calendar.YEAR) == nextCal.get(Calendar.YEAR)
            val formattedTime = HabitReminderScheduler.formatReminderTime(context, selectedHour24, selectedMinute)
            val formatRes = if (isToday) {
                R.string.habit_reminder_next_today
            } else {
                R.string.habit_reminder_next_tomorrow
            }
            context.getString(formatRes, formattedTime)
        }
    }

    Dialog(
        onDismissRequest = {
            stopPreview()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .widthIn(max = 396.dp)
                .clip(cardShape)
                .background(palette.surface)
                .border(0.75.dp, palette.glassBorderSubtle, cardShape)
                .testTag("habit_reminder_dialog"),
        ) {
            // Zone 1: Pinned Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentColor.copy(alpha = if (reminderEnabled) 0.14f else 0.08f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(
                            if (reminderEnabled) R.drawable.ic_ui_alarm else R.drawable.ic_ui_alarm_off
                        ),
                        contentDescription = null,
                        tint = if (reminderEnabled) accentColor else palette.textMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.habit_reminder_dialog_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.2).sp,
                        ),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (habitTitle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = habitTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(
                    onClick = {
                        stopPreview()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("habit_reminder_close_button"),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ui_close),
                        contentDescription = stringResource(R.string.cd_close_dialog),
                        tint = palette.textMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Zone 2: Scrollable middle content (wheel, presets, ringtone, remove)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
            ) {
                // Daily alarm toggle row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (reminderEnabled) accentColor.copy(alpha = 0.08f) else innerCardColor
                        )
                        .clickable { reminderEnabled = !reminderEnabled }
                        .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.habit_reminder_enabled_label),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = nextRingSummary,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = if (reminderEnabled) accentColor else palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { reminderEnabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = badgeTextColor,
                            checkedTrackColor = accentColor,
                            uncheckedThumbColor = palette.textSecondary,
                            uncheckedTrackColor = palette.inactiveSwitchTrack,
                            uncheckedBorderColor = Color.Transparent,
                        ),
                        modifier = Modifier.testTag("habit_reminder_enabled_switch"),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Aligned scroll-wheel time picker (highlight band strictly wraps hour : minute)
                GlassWheelTimePicker(
                    hourValue = if (is24Hour) selectedHour24 else displayHour12,
                    minuteValue = selectedMinute,
                    isPm = isPm,
                    is24Hour = is24Hour,
                    syncKey = presetPulse,
                    containerColor = innerCardColor,
                    accentColor = accentColor,
                    enabled = reminderEnabled,
                    onHourChanged = { newHour ->
                        selectedHour24 = if (is24Hour) {
                            newHour.coerceIn(0, 23)
                        } else {
                            to24Hour(newHour, isPm)
                        }
                    },
                    onMinuteChanged = { newMin ->
                        selectedMinute = newMin.coerceIn(0, 59)
                    },
                    onAmPmChanged = { nextPm ->
                        isPm = nextPm
                        if (!is24Hour) {
                            selectedHour24 = to24Hour(displayHour12, nextPm)
                        }
                    },
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Balanced 4-column quick presets — flush aligned, never clipped
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    QUICK_REMINDER_PRESETS.forEach { preset ->
                        val isSelected = selectedHour24 == preset.hour && selectedMinute == preset.minute
                        val chipBg by animateColorAsState(
                            targetValue = if (isSelected) accentColor.copy(alpha = 0.14f) else innerCardColor,
                            animationSpec = tween(160),
                            label = "preset_chip_bg",
                        )
                        val chipTextColor by animateColorAsState(
                            targetValue = if (isSelected) accentColor else palette.textSecondary,
                            animationSpec = tween(160),
                            label = "preset_chip_text",
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedHour24 = preset.hour
                                    selectedMinute = preset.minute
                                    isPm = preset.hour >= 12
                                    reminderEnabled = true
                                    presetPulse++
                                }
                                .testTag("reminder_preset_${preset.hour}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(chipBg)
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(
                                                0.85.dp,
                                                accentColor.copy(alpha = 0.4f),
                                                RoundedCornerShape(10.dp),
                                            )
                                        } else {
                                            Modifier
                                        }
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = chipTextColor,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Alarm ringtone selector row (shows current phone ringtone + preview + system picker)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(innerCardColor)
                        .clickable {
                            stopPreview()
                            pickerUnavailable = false
                            val intent = HabitReminderScheduler.buildRingtonePickerIntent(
                                context = context,
                                currentRingtoneUri = draftRingtoneUri,
                            )
                            runCatching { ringtonePickerLauncher.launch(intent) }
                                .onFailure { pickerUnavailable = true }
                        }
                        .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
                        .testTag("habit_reminder_ringtone_row"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSilentRingtone) palette.pillBackground else accentColor.copy(alpha = 0.14f)
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(
                                if (isSilentRingtone) R.drawable.ic_ui_volume_off else R.drawable.ic_ui_volume_up
                            ),
                            contentDescription = null,
                            tint = if (isSilentRingtone) palette.textMuted else accentColor,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.habit_reminder_ringtone_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = ringtoneTitle,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = if (isSilentRingtone) palette.textSecondary else palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("habit_reminder_ringtone_name"),
                        )
                    }
                    if (!isSilentRingtone) {
                        IconButton(
                            onClick = { togglePreview() },
                            modifier = Modifier.testTag("habit_reminder_ringtone_preview_button"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isPreviewPlaying) accentColor.copy(alpha = 0.22f)
                                        else palette.pillBackground
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(
                                        if (isPreviewPlaying) R.drawable.ic_ui_stop else R.drawable.ic_ui_play_arrow
                                    ),
                                    contentDescription = stringResource(
                                        if (isPreviewPlaying) R.string.cd_stop_ringtone_preview
                                        else R.string.cd_preview_ringtone
                                    ),
                                    tint = if (isPreviewPlaying) accentColor else palette.textSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                    Icon(
                        painter = painterResource(R.drawable.ic_ui_chevron_right),
                        contentDescription = null,
                        tint = palette.textMuted,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(18.dp),
                    )
                }

                if (pickerUnavailable) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.habit_reminder_ringtone_picker_unavailable),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.danger,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }

                if (hasExistingReminder) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        TextButton(
                            onClick = {
                                stopPreview()
                                onRemove()
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("habit_reminder_remove_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.habit_reminder_remove_full),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                color = palette.danger,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }

            // Zone 3: Pinned bottom action bar (always visible on compact screens & large font scale)
            androidx.compose.material3.HorizontalDivider(
                color = palette.glassBorderSubtle.copy(alpha = 0.7f),
                thickness = 0.5.dp,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(innerCardColor)
                        .clickable {
                            stopPreview()
                            onDismiss()
                        }
                        .testTag("habit_reminder_cancel_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = palette.textSecondary,
                        maxLines = 1,
                        softWrap = false,
                    )
                }

                Button(
                    onClick = {
                        stopPreview()
                        onSave(reminderEnabled, selectedHour24, selectedMinute, draftRingtoneUri)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = badgeTextColor,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("habit_reminder_save_button"),
                ) {
                    Text(
                        text = stringResource(R.string.action_save),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassWheelTimePicker(
    hourValue: Int,
    minuteValue: Int,
    isPm: Boolean,
    is24Hour: Boolean,
    syncKey: Int,
    containerColor: Color,
    accentColor: Color,
    enabled: Boolean,
    onHourChanged: (Int) -> Unit,
    onMinuteChanged: (Int) -> Unit,
    onAmPmChanged: (Boolean) -> Unit,
) {
    val palette = MaterialTheme.glass
    val pickerHeight = WHEEL_ITEM_HEIGHT * WHEEL_VISIBLE_ROWS
    val containerShape = remember { RoundedCornerShape(20.dp) }
    val hours = remember(is24Hour) {
        if (is24Hour) (0..23).toList() else (1..12).toList()
    }
    val minutes = remember { (0..59).toList() }
    val activeAccent = if (enabled) accentColor else palette.textMuted
    val contentAlpha = if (enabled) 1f else 0.55f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(containerShape)
            .background(containerColor)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .alpha(contentAlpha),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Hour : Minute wheel drum with its OWN isolated selection band
        Box(
            modifier = Modifier
                .weight(1f)
                .height(pickerHeight),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(WHEEL_ITEM_HEIGHT)
                    .clip(RoundedCornerShape(14.dp))
                    .background(activeAccent.copy(alpha = if (enabled) 0.14f else 0.06f))
                    .border(
                        width = 1.dp,
                        color = activeAccent.copy(alpha = if (enabled) 0.34f else 0.16f),
                        shape = RoundedCornerShape(14.dp),
                    ),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(pickerHeight),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                TimeWheelColumn(
                    items = hours,
                    selectedValue = hourValue,
                    syncKey = syncKey,
                    fadeColor = containerColor,
                    accentColor = activeAccent,
                    labelFormatter = { it.toString().padStart(2, '0') },
                    onValueSelected = onHourChanged,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("reminder_hour_wheel"),
                )

                Text(
                    text = ":",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        fontFeatureSettings = "tnum",
                    ),
                    color = activeAccent,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(16.dp),
                )

                TimeWheelColumn(
                    items = minutes,
                    selectedValue = minuteValue,
                    syncKey = syncKey,
                    fadeColor = containerColor,
                    accentColor = activeAccent,
                    labelFormatter = { it.toString().padStart(2, '0') },
                    onValueSelected = onMinuteChanged,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("reminder_minute_wheel"),
                )
            }
        }

        // Dedicated AM / PM segmented toggle — completely clear of the wheel highlight band
        if (!is24Hour) {
            AmPmColumnToggle(
                isPm = isPm,
                accentColor = activeAccent,
                onSelectPm = onAmPmChanged,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TimeWheelColumn(
    items: List<Int>,
    selectedValue: Int,
    syncKey: Int,
    fadeColor: Color,
    accentColor: Color,
    labelFormatter: (Int) -> String,
    onValueSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.glass
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val halfItemHeightPx = with(LocalDensity.current) { (WHEEL_ITEM_HEIGHT / 2).toPx() }

    val initialIndex = items.indexOf(selectedValue).coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    val centerIndex by remember(halfItemHeightPx) {
        derivedStateOf {
            val idx = listState.firstVisibleItemIndex
            val offset = listState.firstVisibleItemScrollOffset
            val threshold = if (offset > halfItemHeightPx) idx + 1 else idx
            threshold.coerceIn(0, items.lastIndex)
        }
    }

    LaunchedEffect(syncKey) {
        val target = items.indexOf(selectedValue).coerceAtLeast(0)
        if (listState.firstVisibleItemIndex != target || listState.firstVisibleItemScrollOffset != 0) {
            listState.animateScrollToItem(target)
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { centerIndex }
            .distinctUntilChanged()
            .drop(1)
            .collect { idx ->
                val value = items[idx]
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onValueSelected(value)
            }
    }

    Box(modifier = modifier.height(WHEEL_ITEM_HEIGHT * WHEEL_VISIBLE_ROWS)) {
        LazyColumn(
            state = listState,
            flingBehavior = flingBehavior,
            contentPadding = PaddingValues(vertical = WHEEL_ITEM_HEIGHT),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(count = items.size, key = { items[it] }) { idx ->
                val itemVal = items[idx]
                val isCenter = idx == centerIndex
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(WHEEL_ITEM_HEIGHT)
                        .clickable {
                            scope.launch { listState.animateScrollToItem(idx) }
                            onValueSelected(itemVal)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = labelFormatter(itemVal),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = if (isCenter) 26.sp else 18.sp,
                            fontWeight = if (isCenter) FontWeight.Bold else FontWeight.Normal,
                            fontFeatureSettings = "tnum",
                        ),
                        color = if (isCenter) accentColor else palette.textMuted.copy(alpha = 0.65f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }

        // Seamless edge fades matched directly to containerColor
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(WHEEL_ITEM_HEIGHT * 0.78f)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(colors = listOf(fadeColor, Color.Transparent))
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(WHEEL_ITEM_HEIGHT * 0.78f)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(colors = listOf(Color.Transparent, fadeColor))
                ),
        )
    }
}

@Composable
private fun AmPmColumnToggle(
    isPm: Boolean,
    accentColor: Color,
    onSelectPm: (Boolean) -> Unit,
) {
    val palette = MaterialTheme.glass
    Column(
        modifier = Modifier
            .width(64.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.pillBackground)
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        AmPmPill(
            label = "AM",
            selected = !isPm,
            accentColor = accentColor,
            onClick = { onSelectPm(false) },
            modifier = Modifier.testTag("reminder_ampm_am"),
        )
        AmPmPill(
            label = "PM",
            selected = isPm,
            accentColor = accentColor,
            onClick = { onSelectPm(true) },
            modifier = Modifier.testTag("reminder_ampm_pm"),
        )
    }
}

@Composable
private fun AmPmPill(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.glass
    val bg by animateColorAsState(
        targetValue = if (selected) accentColor.copy(alpha = 0.22f) else Color.Transparent,
        animationSpec = tween(160),
        label = "ampm_pill_bg",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) accentColor else palette.textMuted,
        animationSpec = tween(160),
        label = "ampm_pill_text",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .then(
                if (selected) {
                    Modifier.border(1.dp, accentColor.copy(alpha = 0.38f), RoundedCornerShape(12.dp))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = textColor,
            maxLines = 1,
            softWrap = false,
        )
    }
}

private fun to24Hour(hour12: Int, isPm: Boolean): Int {
    val safe = hour12.coerceIn(1, 12)
    return when {
        safe == 12 && !isPm -> 0
        safe == 12 && isPm -> 12
        isPm -> safe + 12
        else -> safe
    }
}
