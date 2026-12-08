package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.database.AbkDatabase
import com.example.database.FavoriteEntity
import com.example.database.HistoryEntity
import com.example.database.PlaylistEntity
import com.example.database.PlaylistItemEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AbkDatabase

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AbkDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `app name matches ABK Player`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("ABK Player", appName)
    }

    @Test
    fun `playlists create, add, reorder, and delete persist in Room`() = runTest {
        val dao = db.playlistDao()
        val playlistId = dao.insertPlaylist(PlaylistEntity(name = "Road Trip"))
        dao.addItemToPlaylist(
            playlistId,
            PlaylistItemEntity(
                playlistId = playlistId,
                mediaUri = "content://media/external/audio/1",
                mediaType = "AUDIO",
                title = "Track One",
                subtitle = "Artist A",
                durationMs = 180_000L,
                sizeBytes = 4_000_000L,
                artworkUri = null,
                positionIndex = 0
            )
        )
        dao.addItemToPlaylist(
            playlistId,
            PlaylistItemEntity(
                playlistId = playlistId,
                mediaUri = "content://media/external/audio/2",
                mediaType = "AUDIO",
                title = "Track Two",
                subtitle = "Artist B",
                durationMs = 210_000L,
                sizeBytes = 5_000_000L,
                artworkUri = null,
                positionIndex = 1
            )
        )

        val loaded = dao.getPlaylistWithItems(playlistId).first()!!
        assertEquals("Road Trip", loaded.playlist.name)
        assertEquals(2, loaded.items.size)

        val reversed = loaded.items.sortedByDescending { it.positionIndex }
        dao.reorderPlaylistItems(playlistId, reversed)
        val reordered = dao.getItemsForPlaylistSync(playlistId)
        assertEquals("Track Two", reordered[0].title)
        assertEquals("Track One", reordered[1].title)

        dao.deletePlaylist(playlistId)
        assertEquals(0, dao.getAllPlaylistsWithItems().first().size)
    }

    @Test
    fun `favorites and playback history persist accurately`() = runTest {
        val favDao = db.favoriteDao()
        val histDao = db.historyDao()

        favDao.addFavorite(
            FavoriteEntity(
                mediaUri = "content://media/external/video/42",
                mediaType = "VIDEO",
                title = "Concert 4K",
                subtitle = "Downloads",
                durationMs = 600_000L,
                sizeBytes = 120_000_000L,
                artworkUri = null
            )
        )
        assertTrue(favDao.isFavorite("content://media/external/video/42"))

        histDao.upsertHistory(
            HistoryEntity(
                mediaUri = "content://media/external/video/42",
                mediaType = "VIDEO",
                title = "Concert 4K",
                subtitle = "Downloads",
                durationMs = 600_000L,
                sizeBytes = 120_000_000L,
                artworkUri = null,
                lastPositionMs = 125_000L
            )
        )
        val continueList = histDao.getContinueWatching(5).first()
        assertEquals(1, continueList.size)
        assertEquals(125_000L, continueList[0].lastPositionMs)

        histDao.clearHistory()
        assertEquals(0, histDao.getAllHistory().first().size)
    }
}
