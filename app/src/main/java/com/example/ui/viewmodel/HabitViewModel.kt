package com.example.ui.viewmodel

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.HabitEntity
import com.example.data.local.WidgetPreferences
import com.example.data.repository.HabitRepository
import com.example.model.CalendarMarkStyle
import com.example.model.StrikeoutStyle
import com.example.util.HabitDateUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class HabitItemUi(
    val habit: HabitEntity,
    val isDoneToday: Boolean,
    val currentStreak: Int,
    val completedDateKeys: Set<Int>,
)

data class HabitTrackerUiState(
    val habits: List<HabitItemUi> = emptyList(),
    val selectedHabitId: Long? = null,
    val logsByDateKey: Map<Int, Set<Long>> = emptyMap(),
    val displayedYear: Int = HabitDateUtils.yearOf(HabitDateUtils.todayDateKey()),
    val displayedMonth: Int = HabitDateUtils.monthOf(HabitDateUtils.todayDateKey()),
    val todayKey: Int = HabitDateUtils.todayDateKey(),
    val preferences: WidgetPreferences = WidgetPreferences(),
    val isLoaded: Boolean = false,
) {
    val doneTodayCount: Int get() = habits.count { it.isDoneToday }
    val selectedHabit: HabitItemUi? get() = habits.firstOrNull { it.habit.id == selectedHabitId }
}

private data class HabitDisplayContext(
    val selectedHabitId: Long?,
    val displayedYearMonth: Pair<Int, Int>,
    val todayKey: Int,
)

class HabitViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = HabitRepository.getInstance(application)
    private val todayKeyFlow = MutableStateFlow(HabitDateUtils.todayDateKey())
    private val selectedHabitIdFlow = MutableStateFlow<Long?>(null)
    private val displayedMonthFlow = MutableStateFlow(
        HabitDateUtils.yearOf(todayKeyFlow.value) to HabitDateUtils.monthOf(todayKeyFlow.value)
    )

    private val dateChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshTodayKey()
        }
    }

    init {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(
            application,
            dateChangeReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        viewModelScope.launch {
            while (isActive) {
                val waitMs = HabitDateUtils.millisUntilNextLocalMidnight()
                delay(waitMs)
                refreshTodayKey()
            }
        }
    }

    private fun refreshTodayKey() {
        val oldToday = todayKeyFlow.value
        val newToday = HabitDateUtils.todayDateKey()
        if (newToday != oldToday) {
            val oldYearMonth = HabitDateUtils.yearOf(oldToday) to HabitDateUtils.monthOf(oldToday)
            if (displayedMonthFlow.value == oldYearMonth) {
                displayedMonthFlow.value = HabitDateUtils.yearOf(newToday) to HabitDateUtils.monthOf(newToday)
            }
            todayKeyFlow.value = newToday
        }
    }

    override fun onCleared() {
        runCatching { getApplication<Application>().unregisterReceiver(dateChangeReceiver) }
        super.onCleared()
    }

    private val displayContextFlow = combine(
        selectedHabitIdFlow,
        displayedMonthFlow,
        todayKeyFlow,
    ) { selectedId, yearMonth, activeToday ->
        HabitDisplayContext(
            selectedHabitId = selectedId,
            displayedYearMonth = yearMonth,
            todayKey = activeToday,
        )
    }

    val uiState: StateFlow<HabitTrackerUiState> = combine(
        repository.habitsFlow,
        repository.logsFlow,
        repository.preferencesFlow,
        displayContextFlow,
    ) { habits, logs, prefs, display ->
        val logsByHabit = logs.groupBy({ it.habitId }, { it.dateKey })
        val logsByDate = logs.groupBy({ it.dateKey }, { it.habitId }).mapValues { it.value.toSet() }
        val activeToday = display.todayKey

        val habitItems = habits.map { habit ->
            val completedSet = logsByHabit[habit.id]?.toSet().orEmpty()
            HabitItemUi(
                habit = habit,
                isDoneToday = activeToday in completedSet,
                currentStreak = HabitDateUtils.currentStreak(completedSet, activeToday),
                completedDateKeys = completedSet,
            )
        }

        val resolvedSelectedId = if (
            display.selectedHabitId != null &&
            habitItems.any { it.habit.id == display.selectedHabitId }
        ) {
            display.selectedHabitId
        } else {
            null
        }

        HabitTrackerUiState(
            habits = habitItems,
            selectedHabitId = resolvedSelectedId,
            logsByDateKey = logsByDate,
            displayedYear = display.displayedYearMonth.first,
            displayedMonth = display.displayedYearMonth.second,
            todayKey = activeToday,
            preferences = prefs,
            isLoaded = true,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HabitTrackerUiState(),
    )

    fun selectHabit(habitId: Long?) {
        selectedHabitIdFlow.value = habitId
    }

    fun shiftMonth(deltaMonths: Int) {
        val (year, month) = displayedMonthFlow.value
        displayedMonthFlow.value = HabitDateUtils.shiftMonth(year, month, deltaMonths)
    }

    fun addHabit(title: String) {
        viewModelScope.launch {
            repository.addHabit(title)
        }
    }

    fun updateHabitTitle(habitId: Long, title: String) {
        viewModelScope.launch {
            repository.updateHabitTitle(habitId, title)
        }
    }

    fun setHabitReminder(habitId: Long, enabled: Boolean, hour: Int?, minute: Int?) {
        viewModelScope.launch {
            repository.setHabitReminder(habitId, enabled, hour, minute)
        }
    }

    fun deleteHabit(habitId: Long) {
        viewModelScope.launch {
            if (selectedHabitIdFlow.value == habitId) {
                selectedHabitIdFlow.value = null
            }
            repository.deleteHabit(habitId)
        }
    }

    fun toggleHabitForDate(habitId: Long, dateKey: Int = todayKeyFlow.value) {
        viewModelScope.launch {
            repository.toggleHabitForDate(habitId, dateKey)
        }
    }

    fun setCalendarMarkStyle(style: CalendarMarkStyle) {
        viewModelScope.launch {
            repository.setCalendarMarkStyle(style)
        }
    }

    fun setWidgetTransparency(percent: Int) {
        viewModelScope.launch {
            repository.setWidgetTransparency(percent)
        }
    }

    fun setStrikeoutStyle(style: StrikeoutStyle) {
        viewModelScope.launch {
            repository.setStrikeoutStyle(style)
        }
    }

    fun setHabitCelebrationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setHabitCelebrationEnabled(enabled)
        }
    }

    fun setReminderRingtoneUri(uri: String?) {
        viewModelScope.launch {
            repository.setReminderRingtoneUri(uri)
        }
    }

    fun toggleHabitWidgetMinimized() {
        viewModelScope.launch {
            repository.toggleHabitWidgetMinimized()
        }
    }

    fun setUseClassicUi(useClassic: Boolean) {
        viewModelScope.launch {
            repository.setUseClassicUi(useClassic)
        }
    }
}
