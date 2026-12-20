package com.example.data.local.db

import com.example.core.model.ClickMode
import com.example.core.model.ProfileType
import com.example.core.model.SessionCompletionStatus
import com.example.core.model.SwipeDirection
import com.example.core.util.PointCodec
import com.example.domain.model.AutomationProfile
import com.example.domain.model.SessionHistoryRecord

fun AutomationProfileEntity.toDomain(): AutomationProfile = AutomationProfile(
    id = id,
    name = name,
    type = runCatching { ProfileType.valueOf(type) }.getOrDefault(ProfileType.CLICK),
    description = description,
    isFavorite = isFavorite,
    clickMode = runCatching { ClickMode.valueOf(clickMode) }.getOrDefault(ClickMode.SINGLE),
    clickPoints = PointCodec.decodeClickPoints(clickPointsEncoded),
    swipeDirection = runCatching { SwipeDirection.valueOf(swipeDirection) }.getOrDefault(SwipeDirection.VERTICAL),
    swipeSegments = PointCodec.decodeSwipeSegments(swipeSegmentsEncoded),
    intervalMs = intervalMs,
    initialDelayMs = initialDelayMs,
    longPressDurationMs = longPressDurationMs,
    repetitionCount = repetitionCount,
    infiniteLoop = infiniteLoop,
    countdownSeconds = countdownSeconds,
    maxDurationSeconds = maxDurationSeconds,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun AutomationProfile.toEntity(): AutomationProfileEntity = AutomationProfileEntity(
    id = id,
    name = name.trim(),
    type = type.name,
    description = description.trim(),
    isFavorite = isFavorite,
    clickMode = clickMode.name,
    clickPointsEncoded = PointCodec.encodeClickPoints(clickPoints),
    swipeDirection = swipeDirection.name,
    swipeSegmentsEncoded = PointCodec.encodeSwipeSegments(swipeSegments),
    intervalMs = intervalMs.coerceAtLeast(25L),
    initialDelayMs = initialDelayMs.coerceAtLeast(0L),
    longPressDurationMs = longPressDurationMs.coerceAtLeast(100L),
    repetitionCount = repetitionCount.coerceAtLeast(1),
    infiniteLoop = infiniteLoop,
    countdownSeconds = countdownSeconds.coerceIn(0, 60),
    maxDurationSeconds = maxDurationSeconds.coerceAtLeast(0),
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun SessionHistoryEntity.toDomain(): SessionHistoryRecord = SessionHistoryRecord(
    id = id,
    profileName = profileName,
    type = runCatching { ProfileType.valueOf(type) }.getOrDefault(ProfileType.CLICK),
    modeLabel = modeLabel,
    startedAt = startedAt,
    endedAt = endedAt,
    durationMs = durationMs,
    actionsExecuted = actionsExecuted,
    completionStatus = runCatching { SessionCompletionStatus.valueOf(completionStatus) }
        .getOrDefault(SessionCompletionStatus.COMPLETED),
    errorMessage = errorMessage
)

fun SessionHistoryRecord.toEntity(): SessionHistoryEntity = SessionHistoryEntity(
    id = id,
    profileName = profileName,
    type = type.name,
    modeLabel = modeLabel,
    startedAt = startedAt,
    endedAt = endedAt,
    durationMs = durationMs.coerceAtLeast(0L),
    actionsExecuted = actionsExecuted.coerceAtLeast(0),
    completionStatus = completionStatus.name,
    errorMessage = errorMessage
)
