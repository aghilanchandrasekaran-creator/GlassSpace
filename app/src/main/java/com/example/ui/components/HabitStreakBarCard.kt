package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.GlassRadius
import com.example.ui.theme.GlassSpacing
import com.example.ui.theme.glass
import com.example.ui.viewmodel.HabitItemUi
import com.example.util.HabitDateUtils
import java.util.Calendar

@Composable
fun HabitStreakBarCard(
    habits: List<HabitItemUi>,
    selectedHabitId: Long?,
    logsByDateKey: Map<Int, Set<Long>>,
    todayKey: Int,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.glass
    val doneColor = palette.success
    val doneSoft = palette.successSoft
    val cardShape = remember { RoundedCornerShape(GlassRadius.Medium) }

    val selectedHabit = remember(habits, selectedHabitId) {
        habits.firstOrNull { it.habit.id == selectedHabitId }
    }
    val activeHabitIds = remember(habits) { habits.map { it.habit.id }.toSet() }
    val doneTodayCount = remember(habits) { habits.count { it.isDoneToday } }
    val totalHabits = habits.size

    val activeStreak = remember(habits, selectedHabit, logsByDateKey, todayKey) {
        if (selectedHabit != null) {
            selectedHabit.currentStreak
        } else if (habits.isEmpty()) {
            0
        } else {
            val allDoneDays = logsByDateKey.entries
                .filter { (_, ids) -> ids.count { it in activeHabitIds } >= activeHabitIds.size }
                .map { it.key }
                .toSet()
            val fullStreak = HabitDateUtils.currentStreak(allDoneDays, todayKey)
            if (fullStreak > 0) fullStreak else habits.maxOfOrNull { it.currentStreak } ?: 0
        }
    }

    val progressTarget = when {
        totalHabits == 0 -> 0f
        selectedHabit != null -> if (selectedHabit.isDoneToday) 1f else 0f
        else -> (doneTodayCount.toFloat() / totalHabits.toFloat()).coerceIn(0f, 1f)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "habit_streak_bar_progress",
    )

    val allDoneToday = totalHabits > 0 && doneTodayCount == totalHabits

    val lastSevenDays = remember(todayKey) {
        val letters = arrayOf("", "S", "M", "T", "W", "T", "F", "S")
        val cal = Calendar.getInstance().apply {
            clear()
            set(
                HabitDateUtils.yearOf(todayKey),
                HabitDateUtils.monthOf(todayKey) - 1,
                HabitDateUtils.dayOf(todayKey),
            )
            add(Calendar.DAY_OF_YEAR, -6)
        }
        List(7) { idx ->
            val key = HabitDateUtils.toDateKey(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH),
            )
            val label = letters[cal.get(Calendar.DAY_OF_WEEK)]
            val isToday = idx == 6
            cal.add(Calendar.DAY_OF_YEAR, 1)
            Triple(key, label, isToday)
        }
    }

    val statusText = when {
        totalHabits == 0 -> stringResource(R.string.streak_bar_empty)
        selectedHabit != null -> {
            if (selectedHabit.isDoneToday) {
                stringResource(R.string.streak_bar_done_single, selectedHabit.habit.title)
            } else {
                stringResource(R.string.streak_bar_pending_single, selectedHabit.habit.title)
            }
        }
        allDoneToday -> stringResource(R.string.streak_bar_all_done)
        doneTodayCount > 0 -> stringResource(R.string.streak_bar_progress, doneTodayCount, totalHabits)
        activeStreak > 0 -> stringResource(R.string.streak_bar_protect, activeStreak)
        else -> stringResource(R.string.streak_bar_start)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(
                if (palette.isClassicUi) {
                    Brush.verticalGradient(
                        colors = listOf(
                            palette.glassSheenTop.copy(alpha = if (palette.isLight) 0.5f else 0.14f),
                            palette.glassSurface,
                        )
                    )
                } else {
                    Brush.verticalGradient(colors = listOf(palette.surface, palette.surface))
                }
            )
            .border(
                width = if (palette.isClassicUi) 1.dp else 0.75.dp,
                color = if (palette.isClassicUi) accentColor.copy(alpha = 0.45f) else palette.glassBorderSubtle,
                shape = cardShape,
            )
            .padding(horizontal = GlassSpacing.Lg, vertical = GlassSpacing.Lg)
            .testTag("habit_streak_bar_card"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = GlassSpacing.Md),
            ) {
                Text(
                    text = if (activeStreak > 0) {
                        stringResource(R.string.habit_streak_days, activeStreak)
                    } else {
                        stringResource(R.string.streak_bar_title_empty)
                    },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (allDoneToday) doneColor else palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (totalHabits > 0) {
                Text(
                    text = "${(progressTarget * 100).toInt()}%",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (allDoneToday) doneColor else palette.textPrimary,
                    maxLines = 1,
                )
            }
        }

        Spacer(modifier = Modifier.height(GlassSpacing.Md))

        // Clean single-hue progress track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(palette.surfaceVariant)
                .testTag("habit_streak_progress_bar"),
        ) {
            if (animatedProgress > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(
                            when {
                                allDoneToday -> Brush.horizontalGradient(listOf(doneColor, doneColor))
                                palette.isClassicUi -> Brush.horizontalGradient(listOf(accentColor, doneColor))
                                else -> Brush.horizontalGradient(listOf(accentColor, accentColor))
                            }
                        ),
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Quiet 7-day rolling consistency strip (read-only)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            lastSevenDays.forEach { (dateKey, dayLetter, isToday) ->
                val doneCount = logsByDateKey[dateKey]?.count { it in activeHabitIds } ?: 0
                val isComplete = if (selectedHabit != null) {
                    dateKey in selectedHabit.completedDateKeys
                } else {
                    activeHabitIds.isNotEmpty() && doneCount >= activeHabitIds.size
                }
                val isPartial = selectedHabit == null && !isComplete && doneCount > 0

                val chipBg = when {
                    isComplete -> doneColor
                    isPartial -> doneSoft
                    else -> palette.surfaceVariant
                }
                val textColor = when {
                    isComplete -> if (palette.isLight) Color.White else palette.canvasBackground
                    isPartial -> doneColor
                    isToday -> palette.textPrimary
                    else -> palette.textMuted
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(chipBg)
                        .then(
                            when {
                                isToday && !isComplete ->
                                    Modifier.border(1.2.dp, accentColor, RoundedCornerShape(10.dp))
                                palette.isClassicUi ->
                                    Modifier.border(0.75.dp, palette.pillBorder, RoundedCornerShape(10.dp))
                                else -> Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = dayLetter,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isToday || isComplete) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = textColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
