package com.github.adriianh.data.repository

import com.github.adriianh.core.domain.model.PlaylistAccent
import com.github.adriianh.core.domain.model.PlaylistCoverMode
import com.github.adriianh.core.domain.model.PlaylistIcon
import com.github.adriianh.core.domain.model.PlaylistIdentity
import kotlinx.serialization.json.Json

internal data class EncodedPlaylistIdentity(
    val description: String,
    val tagsJson: String,
    val coverMode: String,
    val coverUri: String?,
    val accentMode: String,
    val accentValue: String?,
    val iconType: String?,
    val iconValue: String?,
    val pinned: Long,
    val pinOrder: Long,
)

internal object PlaylistIdentityMapper {
    private val json = Json { ignoreUnknownKeys = true }

    fun encode(identity: PlaylistIdentity): EncodedPlaylistIdentity {
        val (accentMode, accentValue) =
            when (val accent = identity.accent) {
                PlaylistAccent.Auto -> "AUTO" to null
                is PlaylistAccent.Preset -> "PRESET" to accent.id
                is PlaylistAccent.Custom -> "CUSTOM" to accent.argb.toString()
            }
        val (iconType, iconValue) =
            when (val icon = identity.icon) {
                null -> null to null
                is PlaylistIcon.Vector -> "VECTOR" to icon.id
                is PlaylistIcon.Emoji -> "EMOJI" to icon.value
            }
        return EncodedPlaylistIdentity(
            description = identity.description,
            tagsJson = json.encodeToString(identity.tags),
            coverMode = identity.coverMode.name,
            coverUri = identity.coverUri,
            accentMode = accentMode,
            accentValue = accentValue,
            iconType = iconType,
            iconValue = iconValue,
            pinned = if (identity.pinned) 1L else 0L,
            pinOrder = identity.pinOrder.toLong(),
        )
    }

    @Suppress("LongParameterList")
    fun decode(
        description: String,
        tagsJson: String,
        coverMode: String,
        coverUri: String?,
        accentMode: String,
        accentValue: String?,
        iconType: String?,
        iconValue: String?,
        pinned: Long,
        pinOrder: Long,
    ): PlaylistIdentity {
        val tags =
            runCatching { json.decodeFromString<List<String>>(tagsJson) }
                .getOrDefault(emptyList())
        val parsedCoverMode =
            runCatching { PlaylistCoverMode.valueOf(coverMode) }
                .getOrDefault(PlaylistCoverMode.AUTO)
        val parsedAccent =
            when (accentMode) {
                "PRESET" -> accentValue?.let { PlaylistAccent.Preset(it) } ?: PlaylistAccent.Auto
                "CUSTOM" -> accentValue?.toLongOrNull()?.let { PlaylistAccent.Custom(it) } ?: PlaylistAccent.Auto
                else -> PlaylistAccent.Auto
            }
        val parsedIcon =
            when (iconType) {
                "VECTOR" -> iconValue?.let { PlaylistIcon.Vector(it) }
                "EMOJI" -> iconValue?.let { PlaylistIcon.Emoji(it) }
                else -> null
            }
        return PlaylistIdentity(
            description = description,
            tags = tags,
            coverMode = parsedCoverMode,
            coverUri = coverUri,
            accent = parsedAccent,
            icon = parsedIcon,
            pinned = pinned != 0L,
            pinOrder = pinOrder.toInt(),
        )
    }
}
