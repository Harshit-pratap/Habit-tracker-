package com.example.data

import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class HabitRepository(private val habitDao: HabitDao) {
    val allActiveHabits: Flow<List<Habit>> = habitDao.getAllHabits()

    suspend fun getHabitById(id: Int): Habit? = habitDao.getHabitById(id)

    suspend fun insertHabit(habit: Habit): Long = habitDao.insertHabit(habit)

    suspend fun updateHabit(habit: Habit) = habitDao.updateHabit(habit)

    suspend fun deleteHabit(habit: Habit) = habitDao.deleteHabit(habit)

    suspend fun deleteHabitById(id: Int) = habitDao.deleteHabitById(id)

    suspend fun toggleHabitCompletion(habitId: Int) {
        val habit = habitDao.getHabitById(habitId) ?: return
        if (habit.isCompletedToday()) {
            val updated = habit.copy(
                lastCompletedTimestamp = 0L,
                streak = (habit.streak - 1).coerceAtLeast(0)
            )
            habitDao.updateHabit(updated)
        } else {
            val now = System.currentTimeMillis()
            val yesterday = LocalDate.now().minusDays(1)
            val lastCompletedDate = if (habit.lastCompletedTimestamp == 0L) null else {
                Instant.ofEpochMilli(habit.lastCompletedTimestamp)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()
            }

            val newStreak = when {
                lastCompletedDate == null -> 1
                lastCompletedDate == yesterday -> habit.streak + 1
                lastCompletedDate == LocalDate.now() -> habit.streak
                else -> 1 // Broken streak reset
            }

            val updated = habit.copy(
                lastCompletedTimestamp = now,
                streak = newStreak
            )
            habitDao.updateHabit(updated)
        }
    }
}
