package com.kmpabilities.framework.abilityapi.data

/**
 * 媒体元信息（演示用 DTO）。
 */
data class MediaData(
    val id: String,
    val title: String,
    val durationMs: Long,
    val sourceUri: String,
)
