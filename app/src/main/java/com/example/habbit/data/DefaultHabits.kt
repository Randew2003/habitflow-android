package com.example.habbit.data

import java.util.*

object DefaultHabits {
    
    val defaultHabits = listOf(
        Habit(
            id = "default_water",
            name = "Drink Water",
            description = "Stay hydrated throughout the day",
            icon = "💧",
            color = "#2196F3",
            reminderTime = "09:00",
            isActive = false
        ),
        Habit(
            id = "default_exercise",
            name = "Exercise",
            description = "Get your body moving",
            icon = "🏃",
            color = "#4CAF50",
            reminderTime = "07:00",
            isActive = false
        ),
        Habit(
            id = "default_meditation",
            name = "Meditation",
            description = "Take time to center yourself",
            icon = "🧘",
            color = "#9C27B0",
            reminderTime = "08:00",
            isActive = false
        ),
        Habit(
            id = "default_reading",
            name = "Read",
            description = "Expand your knowledge",
            icon = "📖",
            color = "#FF9800",
            reminderTime = "20:00",
            isActive = false
        ),
        Habit(
            id = "default_sleep",
            name = "Sleep Early",
            description = "Get enough rest for tomorrow",
            icon = "💤",
            color = "#673AB7",
            reminderTime = "22:00",
            isActive = false
        ),
        Habit(
            id = "default_fruits",
            name = "Eat Fruits",
            description = "Get your daily vitamins",
            icon = "🍎",
            color = "#F44336",
            reminderTime = "15:00",
            isActive = false
        ),
        Habit(
            id = "default_walk",
            name = "Take a Walk",
            description = "Get some fresh air",
            icon = "🚶",
            color = "#009688",
            reminderTime = "18:00",
            isActive = false
        ),
        Habit(
            id = "default_gratitude",
            name = "Gratitude Journal",
            description = "Write down what you're grateful for",
            icon = "📝",
            color = "#E91E63",
            reminderTime = "21:00",
            isActive = false
        )
    )
    
}

