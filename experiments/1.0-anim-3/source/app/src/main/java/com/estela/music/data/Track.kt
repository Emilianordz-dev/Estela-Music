package com.estela.music.data

import android.net.Uri

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val uri: Uri,
    val albumId: String,
    val folder: String,
    val size: Long,
    val dateAdded: Long = 0L,
    val year: Int = 0,
    val path: String = ""
)