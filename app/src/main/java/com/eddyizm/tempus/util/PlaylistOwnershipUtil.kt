package com.eddyizm.tempus.util

import android.content.Context
import com.eddyizm.tempus.R
import com.eddyizm.tempus.subsonic.models.Playlist
import java.util.Locale

enum class OwnershipTier(val rank: Int) {
    MINE(0),
    SHARED(1),
    OTHER(2),
}

data class ParsedPlaylistOwnership(
    val cleanTitle: String,
    val taggedOwner: String?,
    val tier: OwnershipTier,
)

object PlaylistOwnershipUtil {

    // Mirrors ytm-deck/src/utils/pluginParams.ts formatOwnerPlaylistTitle / stripOwnerSuffix
    private val SUFFIX_REGEX = Regex("^(.*?)\\s*\\(@([^()\\s]+)\\)$")

    @JvmStatic
    fun parse(playlistName: String?, serverOwner: String?, currentUser: String?): ParsedPlaylistOwnership {
        val raw = playlistName?.trim().orEmpty()
        val match = SUFFIX_REGEX.matchEntire(raw)
        val normalizedCurrent = normalizeUser(currentUser)

        if (match != null) {
            val base = match.groupValues[1].trim().ifEmpty { raw }
            val taggedOwner = match.groupValues[2].trim()
            val tier = if (normalizedCurrent != null && taggedOwner.equals(normalizedCurrent, ignoreCase = true)) {
                OwnershipTier.MINE
            } else {
                OwnershipTier.OTHER
            }
            return ParsedPlaylistOwnership(cleanTitle = base, taggedOwner = taggedOwner, tier = tier)
        }

        val normalizedServerOwner = normalizeUser(serverOwner)
        val tier = if (
            normalizedCurrent != null &&
            normalizedServerOwner != null &&
            normalizedServerOwner.equals(normalizedCurrent, ignoreCase = true)
        ) {
            OwnershipTier.MINE
        } else {
            OwnershipTier.SHARED
        }
        return ParsedPlaylistOwnership(cleanTitle = raw, taggedOwner = null, tier = tier)
    }

    @JvmStatic
    fun displayTitle(playlist: Playlist?, currentUser: String?): String {
        if (playlist == null) return ""
        return parse(playlist.name, playlist.owner, currentUser).cleanTitle
    }

    @JvmStatic
    fun otherOwnerTag(playlist: Playlist?, currentUser: String?): String? {
        if (playlist == null) return null
        val parsed = parse(playlist.name, playlist.owner, currentUser)
        return if (parsed.tier == OwnershipTier.OTHER && !parsed.taggedOwner.isNullOrBlank()) {
            "@${parsed.taggedOwner}"
        } else {
            null
        }
    }

    @JvmStatic
    fun formatSubtitle(context: Context, playlist: Playlist, currentUser: String?): String {
        val base = context.getString(
            R.string.playlist_counted_tracks,
            playlist.songCount,
            MusicUtil.getReadableDurationString(playlist.duration, false),
        )
        val ownerTag = otherOwnerTag(playlist, currentUser)
        return if (ownerTag != null) "$base • $ownerTag" else base
    }

    @JvmStatic
    fun sortForUser(playlists: List<Playlist>, currentUser: String?): List<Playlist> {
        return playlists.sortedWith(
            compareBy<Playlist>(
                { parse(it.name, it.owner, currentUser).tier.rank },
                { -(it.changed?.time ?: it.created?.time ?: 0L) },
                { parse(it.name, it.owner, currentUser).cleanTitle.lowercase(Locale.US) },
            )
        )
    }

    @JvmStatic
    fun filterOwned(playlists: List<Playlist>, currentUser: String?): List<Playlist> {
        return playlists.filter { parse(it.name, it.owner, currentUser).tier == OwnershipTier.MINE }
    }

    @JvmStatic
    fun filterNonOwned(playlists: List<Playlist>, currentUser: String?): List<Playlist> {
        return playlists.filter { parse(it.name, it.owner, currentUser).tier != OwnershipTier.MINE }
    }

    private fun normalizeUser(raw: String?): String? {
        var s = raw?.trim().orEmpty()
        while (s.startsWith("@")) {
            s = s.substring(1).trim()
        }
        return s.ifEmpty { null }
    }
}
