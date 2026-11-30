@file:Suppress("ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.playlist.suggestions

import androidx.compose.runtime.Composable
import com.github.adriianh.core.domain.model.PlaylistTag
import com.github.adriianh.core.domain.model.Suggestion
import com.github.adriianh.core.domain.model.SuggestionReason
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.playlist_suggestions_online_suffix
import com.github.adriianh.melo.resources.playlist_suggestions_reason_artist
import com.github.adriianh.melo.resources.playlist_suggestions_reason_genre
import com.github.adriianh.melo.resources.playlist_suggestions_reason_likes
import com.github.adriianh.melo.resources.playlist_suggestions_reason_often
import com.github.adriianh.melo.resources.playlist_suggestions_reason_often_artist
import com.github.adriianh.melo.resources.playlist_suggestions_reason_similar
import com.github.adriianh.melo.resources.playlist_suggestions_reason_tag
import com.github.adriianh.melo.ui.playlist.editor.labelRes
import org.jetbrains.compose.resources.stringResource

@Composable
fun formatSuggestionReason(suggestion: Suggestion): String {
    val base =
        when (val reason = suggestion.reason) {
            is SuggestionReason.SimilarTo ->
                stringResource(Res.string.playlist_suggestions_reason_similar, reason.referenceTitle)

            is SuggestionReason.TagMatch -> {
                val tag = PlaylistTag.fromId(reason.tagId)
                val label = tag?.let { stringResource(it.labelRes()) } ?: reason.tagId
                stringResource(Res.string.playlist_suggestions_reason_tag, label)
            }

            is SuggestionReason.SameGenre ->
                stringResource(Res.string.playlist_suggestions_reason_genre, reason.genre)

            is SuggestionReason.MoreFromArtist ->
                stringResource(Res.string.playlist_suggestions_reason_artist, reason.artist)

            SuggestionReason.FromLikes ->
                stringResource(Res.string.playlist_suggestions_reason_likes)

            is SuggestionReason.OftenPlayedArtist ->
                stringResource(Res.string.playlist_suggestions_reason_often_artist)

            SuggestionReason.OftenPlayed ->
                stringResource(Res.string.playlist_suggestions_reason_often)
        }
    return if (suggestion.isOnline) {
        "$base · ${stringResource(Res.string.playlist_suggestions_online_suffix)}"
    } else {
        base
    }
}
