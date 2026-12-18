package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class HistoryModule(val persianTitle: String) {
    CALCULATOR("ماشین‌حساب"),
    ALGEBRA("حل معادله"),
    SET_VISUALIZER("مجموعه‌ها"),
    REPEATING_DECIMAL("اعشار متناوب"),
    RATIONALIZE("گویا کردن مخرج"),
}

@Entity(tableName = "history_entries")
data class HistoryEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val module: String,
    val expression: String,
    val result: String,
    val timestamp: Long = System.currentTimeMillis(),
) {
    val historyModule: HistoryModule
        get() = HistoryModule.entries.firstOrNull { it.name == module } ?: HistoryModule.CALCULATOR
}
