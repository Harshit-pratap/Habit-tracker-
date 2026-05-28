package com.example.ui

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.Habit
import com.example.data.HabitRepository
import com.example.receiver.HabitReminderReceiver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.util.Calendar

class HabitViewModel(private val repository: HabitRepository) : ViewModel() {

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory

    // Complete list of habits
    val allHabits: StateFlow<List<Habit>> = repository.allActiveHabits
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Filtered list based on selected category
    val filteredHabits: StateFlow<List<Habit>> = combine(allHabits, _selectedCategory) { habits, category ->
        if (category == "All") habits else habits.filter { it.category == category }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Completion percentage helper
    val completionPercentage: StateFlow<Float> = allHabits.combine(_selectedCategory) { habits, _ ->
        if (habits.isEmpty()) 0f
        else {
            val completed = habits.count { it.isCompletedToday() }
            completed.toFloat() / habits.size
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0f
    )

    init {
        // Pre-populate with high-value templates if database is empty
        viewModelScope.launch {
            repository.allActiveHabits.collect { list ->
                if (list.isEmpty()) {
                    val templates = listOf(
                        Habit(
                            name = "Drink 2L Water",
                            description = "Keep hydrated for glowing skin and focus.",
                            category = "Health",
                            reminderTime = "09:00"
                        ),
                        Habit(
                            name = "10-Min Mindfulness",
                            description = "Breathe deeply, align thoughts, reduce stress.",
                            category = "Mind",
                            reminderTime = "08:00"
                        ),
                        Habit(
                            name = "Daily Active Walk",
                            description = "Get moving to boost heart health and energy.",
                            category = "Fitness",
                            reminderTime = "17:30"
                        ),
                        Habit(
                            name = "Read 10 Pages",
                            description = "Expand your horizons and power creative brains.",
                            category = "Learning",
                            reminderTime = "21:00"
                        )
                    )
                    templates.forEach { repository.insertHabit(it) }
                }
            }
        }
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun addHabit(context: Context, name: String, description: String, category: String, reminderTime: String?) {
        viewModelScope.launch {
            val habit = Habit(
                name = name,
                description = description,
                category = category,
                reminderTime = reminderTime
            )
            val newId = repository.insertHabit(habit)
            if (reminderTime != null) {
                scheduleAlarm(context, habit.copy(id = newId.toInt()))
            }
        }
    }

    fun toggleHabit(habitId: Int) {
        viewModelScope.launch {
            repository.toggleHabitCompletion(habitId)
        }
    }

    fun deleteHabit(context: Context, habit: Habit) {
        viewModelScope.launch {
            repository.deleteHabit(habit)
            cancelAlarm(context, habit)
        }
    }

    // Trigger local alarm reminder
    private fun scheduleAlarm(context: Context, habit: Habit) {
        val reminderStr = habit.reminderTime ?: return
        val parts = reminderStr.split(":")
        if (parts.size != 2) return
        val hour = parts[0].toIntOrNull() ?: return
        val minute = parts[1].toIntOrNull() ?: return

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, HabitReminderReceiver::class.java).apply {
            putExtra(HabitReminderReceiver.EXTRA_HABIT_NAME, habit.name)
            putExtra(HabitReminderReceiver.EXTRA_HABIT_CATEGORY, habit.category)
            putExtra(HabitReminderReceiver.EXTRA_NOTIFICATION_ID, habit.id)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            habit.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            if (before(Calendar.getInstance())) {
                add(Calendar.DATE, 1) // Schedule for tomorrow if time already passed
            }
        }

        // Schedule repeating alarm safely
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            calendar.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    private fun cancelAlarm(context: Context, habit: Habit) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, HabitReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            habit.id,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    // Interactive Demo Trigger: Immediate notification for Play Store feel
    fun triggerInstantDemoNotification(context: Context) {
        val intent = Intent(context, HabitReminderReceiver::class.java).apply {
            putExtra(HabitReminderReceiver.EXTRA_HABIT_NAME, "Instant Streak Check-in ⚡")
            putExtra(HabitReminderReceiver.EXTRA_HABIT_CATEGORY, "Health")
            putExtra(HabitReminderReceiver.EXTRA_NOTIFICATION_ID, 99990)
        }
        context.sendBroadcast(intent)
    }
}

class HabitViewModelFactory(private val repository: HabitRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HabitViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return HabitViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
