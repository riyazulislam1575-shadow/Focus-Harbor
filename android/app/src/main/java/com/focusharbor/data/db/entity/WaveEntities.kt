package com.focusharbor.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sound_assets")
data class SoundAssetEntity(
    @PrimaryKey
    val id: String,
    val displayName: String,
    val category: String,
    val brief: String? = null,
    val originalSource: String = "Moodist",
    val originalCreator: String? = null,
    val sourceUrl: String = "",
    val licenseName: String = "",
    val attributionRequired: Boolean = false,
    val commercialUsePermitted: Boolean = false,
    val redistributionPermitted: Boolean = false,
    val verificationStatus: String = "pending_verification",
    val isNearMatch: Boolean = false,
)

@Entity(tableName = "sound_mixes")
data class SoundMixEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val soundLayers: String,
    val createdAt: Long,
)

@Entity(tableName = "device_audio_playlist_state")
data class DeviceAudioPlaylistStateEntity(
    @PrimaryKey
    val id: Int = 1,
    val sourceType: String = "single_file",
    val sourceUri: String = "",
    val currentFileName: String? = null,
    val positionMs: Long = 0L,
    val updatedAt: Long,
    val recentJson: String? = null,
)

@Entity(tableName = "quran_progress")
data class QuranProgressEntity(
    @PrimaryKey
    val trackId: String,
    val positionMs: Long = 0L,
    val updatedAt: Long,
)

@Entity(tableName = "quran_offline_audio")
data class QuranOfflineAudioEntity(
    @PrimaryKey
    val trackId: String,
    val surahNumber: Int,
    val reciterId: String,
    val fileName: String,
    val bytes: Long,
    val downloadedAt: Long,
    val sourceUrl: String,
)
