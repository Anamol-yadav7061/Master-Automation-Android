package com.example.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "automation_profiles")
data class AutomationProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val type: String,
    val description: String,
    val isFavorite: Boolean,
    val clickMode: String,
    val clickPointsEncoded: String,
    val swipeDirection: String,
    val swipeSegmentsEncoded: String,
    val intervalMs: Long,
    val initialDelayMs: Long,
    val longPressDurationMs: Long,
    val repetitionCount: Int,
    val infiniteLoop: Boolean,
    val countdownSeconds: Int,
    val maxDurationSeconds: Int,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "session_history")
data class SessionHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val profileName: String,
    val type: String,
    val modeLabel: String,
    val startedAt: Long,
    val endedAt: Long,
    val durationMs: Long,
    val actionsExecuted: Int,
    val completionStatus: String,
    val errorMessage: String?
)
