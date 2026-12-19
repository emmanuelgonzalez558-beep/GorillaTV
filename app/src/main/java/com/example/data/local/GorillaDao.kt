package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface GorillaDao {
    @Query("SELECT * FROM playlists ORDER BY lastSyncedAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE id = :id LIMIT 1")
    suspend fun getPlaylistById(id: Long): PlaylistEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET channelCount = :count, lastSyncedAt = :syncedAt, epgUrl = :epgUrl WHERE id = :id")
    suspend fun updatePlaylistMeta(id: Long, count: Int, syncedAt: Long, epgUrl: String)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Query("SELECT * FROM channels WHERE playlistId IN (:playlistIds) ORDER BY id ASC")
    fun observeChannelsForPlaylists(playlistIds: List<Long>): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE playlistId IN (:playlistIds) AND isFavorite = 1 ORDER BY name ASC")
    fun observeFavoriteChannels(playlistIds: List<Long>): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE id = :channelId LIMIT 1")
    suspend fun getChannelById(channelId: Long): ChannelEntity?

    @Query("SELECT streamUrl FROM channels WHERE playlistId = :playlistId AND isFavorite = 1")
    suspend fun getFavoriteStreamUrls(playlistId: Long): List<String>

    @Query("DELETE FROM channels WHERE playlistId = :playlistId")
    suspend fun deleteChannelsForPlaylist(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannels(channels: List<ChannelEntity>)

    @Query("UPDATE channels SET isFavorite = :favorite WHERE id = :channelId")
    suspend fun setFavorite(channelId: Long, favorite: Boolean)

    @Transaction
    suspend fun replacePlaylistChannels(playlistId: Long, newChannels: List<ChannelEntity>, epgUrl: String) {
        val prevFavorites = getFavoriteStreamUrls(playlistId).toSet()
        deleteChannelsForPlaylist(playlistId)
        val merged = newChannels.map { channel ->
            channel.copy(
                playlistId = playlistId,
                isFavorite = prevFavorites.contains(channel.streamUrl),
            )
        }
        merged.chunked(500).forEach { chunk ->
            insertChannels(chunk)
        }
        updatePlaylistMeta(
            id = playlistId,
            count = merged.size,
            syncedAt = System.currentTimeMillis(),
            epgUrl = epgUrl,
        )
    }

    @Upsert
    suspend fun upsertWatchProgress(progress: WatchProgressEntity)

    @Query("SELECT * FROM watch_progress ORDER BY updatedAt DESC LIMIT 20")
    fun observeWatchProgress(): Flow<List<WatchProgressEntity>>

    @Query("DELETE FROM watch_progress")
    suspend fun clearWatchProgress()

    @Query("DELETE FROM epg_programs WHERE playlistId = :playlistId")
    suspend fun deleteEpgForPlaylist(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEpgPrograms(programs: List<EpgProgramEntity>)

    @Transaction
    suspend fun replaceEpgForPlaylist(playlistId: Long, programs: List<EpgProgramEntity>) {
        deleteEpgForPlaylist(playlistId)
        programs.chunked(500).forEach { insertEpgPrograms(it) }
    }

    @Query(
        "SELECT * FROM epg_programs WHERE playlistId IN (:playlistIds) AND endMs >= :nowMs AND startMs <= :horizonMs ORDER BY startMs ASC"
    )
    fun observeActiveEpgPrograms(
        playlistIds: List<Long>,
        nowMs: Long,
        horizonMs: Long,
    ): Flow<List<EpgProgramEntity>>

    @Query("SELECT * FROM channels WHERE isFavorite = 1 ORDER BY name ASC")
    suspend fun getAllFavoriteChannels(): List<ChannelEntity>

    @Query("SELECT * FROM channels WHERE streamUrl IN (:streamUrls)")
    suspend fun getChannelsByStreamUrls(streamUrls: List<String>): List<ChannelEntity>

    @Query("SELECT * FROM channels WHERE streamUrl = :streamUrl LIMIT 1")
    suspend fun getChannelByStreamUrl(streamUrl: String): ChannelEntity?

    @Query("UPDATE channels SET isFavorite = :favorite WHERE streamUrl = :streamUrl")
    suspend fun setFavoriteByStreamUrl(streamUrl: String, favorite: Boolean)

    @Upsert
    suspend fun upsertReminder(reminder: ProgramReminderEntity)

    @Query("SELECT * FROM program_reminders WHERE endMs >= :nowMs ORDER BY startMs ASC")
    fun observeReminders(nowMs: Long): Flow<List<ProgramReminderEntity>>

    @Query("DELETE FROM program_reminders WHERE reminderKey = :key")
    suspend fun deleteReminder(key: String)

    @Query("DELETE FROM program_reminders WHERE endMs < :cutoffMs")
    suspend fun pruneExpiredReminders(cutoffMs: Long)
}
