package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.ContentKind

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val sourceType: String, // "XTREAM", "URL", "FILE", "DEMO"
    val sourceUri: String,
    val epgUrl: String = "",
    val xtreamServer: String = "",
    val xtreamUser: String = "",
    val xtreamPass: String = "",
    val channelCount: Int = 0,
    val lastSyncedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "channels",
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("playlistId"),
        Index("kind"),
        Index("groupTitle"),
    ],
)
data class ChannelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val playlistId: Long,
    val name: String,
    val streamUrl: String,
    val altStreamUrl: String = "",
    val logoUrl: String = "",
    val groupTitle: String = "General",
    val tvgId: String = "",
    val tvgName: String = "",
    val xtreamId: String = "",
    val containerExt: String = "",
    val plot: String = "",
    val cast: String = "",
    val director: String = "",
    val kind: ContentKind = ContentKind.LIVE,
    val isFavorite: Boolean = false,
    val userAgent: String = "",
    val referrer: String = "",
)

@Entity(tableName = "watch_progress")
data class WatchProgressEntity(
    @PrimaryKey val channelId: Long,
    val playlistId: Long,
    val streamUrl: String,
    val title: String,
    val logoUrl: String,
    val groupTitle: String,
    val kind: ContentKind,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "epg_programs",
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("playlistId"), Index("tvgId"), Index("startMs")],
)
data class EpgProgramEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val playlistId: Long,
    val tvgId: String,
    val title: String,
    val description: String = "",
    val startMs: Long,
    val endMs: Long,
)

@Entity(
    tableName = "program_reminders",
    indices = [Index("tvgId"), Index("startMs")],
)
data class ProgramReminderEntity(
    @PrimaryKey val reminderKey: String,
    val channelId: Long,
    val channelName: String,
    val streamUrl: String,
    val groupTitle: String,
    val logoUrl: String,
    val tvgId: String,
    val programTitle: String,
    val startMs: Long,
    val endMs: Long,
    val notifyAtMs: Long,
    val createdAt: Long = System.currentTimeMillis(),
)
