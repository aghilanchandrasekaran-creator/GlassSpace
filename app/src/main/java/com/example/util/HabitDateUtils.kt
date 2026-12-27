package com.example.util

import java.util.Calendar
import java.util.TimeZone

object HabitDateUtils {

    private val MONTH_NAMES = arrayOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December",
    )

    fun todayDateKey(
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Int {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
        }
        return toDateKey(
            year = cal.get(Calendar.YEAR),
            month1Based = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    /**
     * Computes milliseconds until the next local midnight (plus a small safety buffer).
     * Uses Calendar day addition in the supplied [timeZone] so DST transitions are handled properly.
     */
    fun millisUntilNextLocalMidnight(
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
        bufferMillis: Long = 1_000L,
    ): Long {
        val nextMidnight = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val delta = nextMidnight.timeInMillis - nowMillis
        return (if (delta > 0L) delta else 60_000L) + bufferMillis.coerceAtLeast(0L)
    }

    fun toDateKey(year: Int, month1Based: Int, day: Int): Int =
        year * 10000 + month1Based * 100 + day

    fun yearOf(dateKey: Int): Int = dateKey / 10000

    fun monthOf(dateKey: Int): Int = (dateKey / 100) % 100

    fun dayOf(dateKey: Int): Int = dateKey % 100

    fun monthLabel(year: Int, month1Based: Int): String {
        val idx = (month1Based - 1).coerceIn(0, 11)
        return "${MONTH_NAMES[idx]} $year"
    }

    fun daysInMonth(year: Int, month1Based: Int): Int {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month1Based - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /** Returns 0 for Sunday through 6 for Saturday. */
    fun firstDayOfWeekOffset(year: Int, month1Based: Int): Int {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month1Based - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
    }

    fun shiftMonth(year: Int, month1Based: Int, deltaMonths: Int): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month1Based - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, deltaMonths)
        }
        return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
    }

    fun shiftDays(dateKey: Int, deltaDays: Int): Int {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, yearOf(dateKey))
            set(Calendar.MONTH, monthOf(dateKey) - 1)
            set(Calendar.DAY_OF_MONTH, dayOf(dateKey))
            add(Calendar.DAY_OF_MONTH, deltaDays)
        }
        return toDateKey(
            year = cal.get(Calendar.YEAR),
            month1Based = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    /**
     * Counts consecutive completed days ending at today (or yesterday if today isn't done yet,
     * so an ongoing streak remains visible during the day before check-off).
     */
    fun currentStreak(completedDateKeys: Set<Int>, todayKey: Int = todayDateKey()): Int {
        if (completedDateKeys.isEmpty()) return 0
        var cursor = if (todayKey in completedDateKeys) {
            todayKey
        } else {
            val yesterday = shiftDays(todayKey, -1)
            if (yesterday in completedDateKeys) yesterday else return 0
        }
        var streak = 0
        while (cursor in completedDateKeys) {
            streak++
            cursor = shiftDays(cursor, -1)
        }
        return streak
    }

    fun monthlyCompletionCount(completedDateKeys: Set<Int>, year: Int, month1Based: Int): Int {
        val prefix = year * 100 + month1Based
        return completedDateKeys.count { it / 100 == prefix }
    }
}
