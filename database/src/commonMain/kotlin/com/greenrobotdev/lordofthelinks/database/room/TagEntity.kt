package com.greenrobotdev.lordofthelinks.database.room

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * Room entity for Tag data persistence
 */
@Entity(tableName = "tags")
@Serializable
data class TagEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val description: String? = null,
    val iconType: String = "psychology",
    val createdAt: Long = kotlin.time.Clock.System.now().toEpochMilliseconds(),
    val updatedAt: Long = kotlin.time.Clock.System.now().toEpochMilliseconds()
)