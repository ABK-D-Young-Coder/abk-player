package com.example.navigation

import kotlinx.serialization.Serializable

sealed interface AbkRoute {
    @Serializable data object Splash : AbkRoute
    @Serializable data object Home : AbkRoute
    @Serializable data object Videos : AbkRoute
    @Serializable data object VideoFolders : AbkRoute
    @Serializable data object VideoPlayer : AbkRoute
    @Serializable data object Music : AbkRoute
    @Serializable data object Artists : AbkRoute
    @Serializable data object Albums : AbkRoute
    @Serializable data object MusicPlayer : AbkRoute
    @Serializable data object Playlists : AbkRoute
    @Serializable data class PlaylistDetail(val playlistId: Long) : AbkRoute
    @Serializable data object Search : AbkRoute
    @Serializable data object Favorites : AbkRoute
    @Serializable data object History : AbkRoute
    @Serializable data object Settings : AbkRoute
    @Serializable data object About : AbkRoute
}
