package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookmarked_verses")
data class BookmarkedVerse(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val surahNumber: Int,
    val verseNumber: Int,
    val surahNameUrdu: String,
    val arabicText: String,
    val urduTranslation: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasbeeh_logs")
data class TasbeehLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val zikrName: String,
    val currentCount: Int = 0,
    val targetCount: Int = 33,
    val totalDone: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "quiz_records")
data class QuizRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val category: String,
    val level: String,
    val score: Int,
    val totalQuestions: Int,
    val timestamp: Long = System.currentTimeMillis()
)
