package com.example.database

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class PlaylistWithItems(
    @Embedded val playlist: PlaylistEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "playlistId"
    )
    val items: List<PlaylistItemEntity>
)

@Dao
interface PlaylistDao {
    @Transaction
    @Query("SELECT * FROM playlists ORDER BY updatedAt DESC")
    fun getAllPlaylistsWithItems(): Flow<List<PlaylistWithItems>>

    @Transaction
    @Query("SELECT * FROM playlists WHERE id = :playlistId")
    fun getPlaylistWithItems(playlistId: Long): Flow<PlaylistWithItems?>

    @Query("SELECT * FROM playlist_items WHERE playlistId = :playlistId ORDER BY positionIndex ASC")
    fun getItemsForPlaylist(playlistId: Long): Flow<List<PlaylistItemEntity>>

    @Query("SELECT * FROM playlist_items WHERE playlistId = :playlistId ORDER BY positionIndex ASC")
    suspend fun getItemsForPlaylistSync(playlistId: Long): List<PlaylistItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :newName, updatedAt = :updatedAt WHERE id = :playlistId")
    suspend fun renamePlaylist(playlistId: Long, newName: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistItem(item: PlaylistItemEntity): Long

    @Query("SELECT COALESCE(MAX(positionIndex), -1) FROM playlist_items WHERE playlistId = :playlistId")
    suspend fun getMaxPositionIndex(playlistId: Long): Int

    @Query("DELETE FROM playlist_items WHERE id = :itemId")
    suspend fun deletePlaylistItem(itemId: Long)

    @Update
    suspend fun updatePlaylistItems(items: List<PlaylistItemEntity>)

    @Query("UPDATE playlists SET updatedAt = :updatedAt WHERE id = :playlistId")
    suspend fun touchPlaylist(playlistId: Long, updatedAt: Long = System.currentTimeMillis())

    @Transaction
    suspend fun addItemToPlaylist(playlistId: Long, item: PlaylistItemEntity) {
        val nextIndex = getMaxPositionIndex(playlistId) + 1
        insertPlaylistItem(item.copy(playlistId = playlistId, positionIndex = nextIndex))
        touchPlaylist(playlistId)
    }

    @Transaction
    suspend fun reorderPlaylistItems(playlistId: Long, reorderedItems: List<PlaylistItemEntity>) {
        val updated = reorderedItems.mapIndexed { index, entity ->
            entity.copy(positionIndex = index)
        }
        updatePlaylistItems(updated)
        touchPlaylist(playlistId)
    }
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun getAllFavorites(): Flow<List<FavoriteEntity>>

    @Query("SELECT mediaUri FROM favorites")
    fun getFavoriteUris(): Flow<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE mediaUri = :mediaUri)")
    suspend fun isFavorite(mediaUri: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE mediaUri = :mediaUri")
    suspend fun removeFavorite(mediaUri: String)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM playback_history ORDER BY lastPlayedAt DESC")
    fun getAllHistory(): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM playback_history WHERE mediaType = :mediaType ORDER BY lastPlayedAt DESC LIMIT :limit")
    fun getRecentByType(mediaType: String, limit: Int): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM playback_history WHERE mediaType = 'VIDEO' AND lastPositionMs > 3000 AND (durationMs <= 0 OR lastPositionMs < durationMs - 5000) ORDER BY lastPlayedAt DESC LIMIT :limit")
    fun getContinueWatching(limit: Int): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM playback_history WHERE mediaUri = :mediaUri LIMIT 1")
    suspend fun getHistoryForUri(mediaUri: String): HistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(history: HistoryEntity)

    @Query("UPDATE playback_history SET lastPositionMs = :positionMs, lastPlayedAt = :playedAt WHERE mediaUri = :mediaUri")
    suspend fun updateProgress(mediaUri: String, positionMs: Long, playedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM playback_history WHERE mediaUri = :mediaUri")
    suspend fun deleteHistoryItem(mediaUri: String)

    @Query("DELETE FROM playback_history")
    suspend fun clearHistory()
}
