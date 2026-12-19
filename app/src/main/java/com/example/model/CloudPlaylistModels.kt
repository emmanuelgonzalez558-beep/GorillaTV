package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudPlaylistDoc(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val sourceType: String = "URL",
    val sourceUri: String = "",
    val epgUrl: String = "",
    val xtreamServer: String = "",
    val xtreamUser: String = "",
    val xtreamPass: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ShareCodeEntry(
    val name: String = "",
    val sourceType: String = "URL",
    val sourceUri: String = "",
    val epgUrl: String = "",
    val xtreamServer: String = "",
    val xtreamUser: String = "",
    val xtreamPass: String = "",
)

@Keep
@IgnoreExtraProperties
data class ShareCodeDoc(
    @DocumentId val codeId: String = "",
    val ownerUid: String = "",
    val title: String = "",
    val itemCount: Long = 0L,
    val entries: List<ShareCodeEntry> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class CloudUserSummary(
    val uid: String,
    val displayName: String,
    val email: String,
)

@Keep
@IgnoreExtraProperties
data class CloudFavoriteDoc(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val streamUrl: String = "",
    val name: String = "",
    val groupTitle: String = "",
    val kind: String = "LIVE",
    val logoUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudProgressDoc(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val streamUrl: String = "",
    val title: String = "",
    val groupTitle: String = "",
    val kind: String = "MOVIE",
    val logoUrl: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

