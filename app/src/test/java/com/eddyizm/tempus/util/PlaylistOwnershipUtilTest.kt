package com.eddyizm.tempus.util

import com.eddyizm.tempus.subsonic.models.Playlist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Date

class PlaylistOwnershipUtilTest {

    @Test
    fun parse_matchingTaggedOwner_isCaseInsensitiveMineWithCleanTitle() {
        val parsed = PlaylistOwnershipUtil.parse(
            playlistName = "Late Night Mix (@hubert17)",
            serverOwner = "admin",
            currentUser = "Hubert17",
        )

        assertEquals(OwnershipTier.MINE, parsed.tier)
        assertEquals("Late Night Mix", parsed.cleanTitle)
        assertEquals("hubert17", parsed.taggedOwner)
    }

    @Test
    fun parse_otherTaggedOwner_remainsOtherEvenWhenServerOwnerIsCurrentUser() {
        val parsed = PlaylistOwnershipUtil.parse(
            playlistName = "Chill Jazz (@alice)",
            serverOwner = "hubert17",
            currentUser = "hubert17",
        )

        assertEquals(OwnershipTier.OTHER, parsed.tier)
        assertEquals("Chill Jazz", parsed.cleanTitle)
        assertEquals("alice", parsed.taggedOwner)

        val playlist = Playlist("p-other", "Chill Jazz (@alice)", 120L, null).apply {
            owner = "hubert17"
        }
        assertEquals("@alice", PlaylistOwnershipUtil.otherOwnerTag(playlist, "hubert17"))
        assertEquals("Chill Jazz", PlaylistOwnershipUtil.displayTitle(playlist, "hubert17"))
    }

    @Test
    fun parse_untaggedOwnedByCurrentUser_isMine() {
        val parsed = PlaylistOwnershipUtil.parse(
            playlistName = "Roadtrip",
            serverOwner = "hubert17",
            currentUser = "@hubert17",
        )

        assertEquals(OwnershipTier.MINE, parsed.tier)
        assertEquals("Roadtrip", parsed.cleanTitle)
        assertNull(parsed.taggedOwner)
    }

    @Test
    fun parse_untaggedOwnedByDifferentUser_isSharedWithoutOwnerTag() {
        val playlist = Playlist("p-shared", "Community Vibes", 180L, null).apply {
            owner = "admin"
        }
        val parsed = PlaylistOwnershipUtil.parse(playlist.name, playlist.owner, "hubert17")

        assertEquals(OwnershipTier.SHARED, parsed.tier)
        assertEquals("Community Vibes", parsed.cleanTitle)
        assertNull(parsed.taggedOwner)
        assertNull(PlaylistOwnershipUtil.otherOwnerTag(playlist, "hubert17"))
    }

    @Test
    fun parse_nestedParens_stripsOnlyTrailingOwnerSuffix() {
        val parsed = PlaylistOwnershipUtil.parse(
            playlistName = "Test (@x) (@hubert17)",
            serverOwner = null,
            currentUser = "hubert17",
        )

        assertEquals(OwnershipTier.MINE, parsed.tier)
        assertEquals("Test (@x)", parsed.cleanTitle)
        assertEquals("hubert17", parsed.taggedOwner)
    }

    @Test
    fun sortForUser_ordersMineThenSharedThenOtherWithNewestFirst() {
        val otherOld = Playlist("1", "Alpha (@alice)", 60L, null).apply {
            owner = "hubert17"
            changed = Date(1_000L)
        }
        val shared = Playlist("2", "Beta", 60L, null).apply {
            owner = "admin"
            changed = Date(5_000L)
        }
        val mineOlder = Playlist("3", "Zebra (@hubert17)", 60L, null).apply {
            changed = Date(2_000L)
        }
        val mineNewer = Playlist("4", "Acoustic", 60L, null).apply {
            owner = "hubert17"
            changed = Date(9_000L)
        }

        val sorted = PlaylistOwnershipUtil.sortForUser(
            listOf(otherOld, shared, mineOlder, mineNewer),
            currentUser = "hubert17",
        )

        assertEquals(listOf("4", "3", "2", "1"), sorted.map { it.id })
    }

    @Test
    fun filterOwnedAndNonOwned_separatesAdminOwnedTaggedPlaylistsProperly() {
        val mineTagged = Playlist("1", "Late Night Mix (@hubert17)", 60L, null).apply { owner = "admin" }
        val mineUntagged = Playlist("2", "Roadtrip", 60L, null).apply { owner = "hubert17" }
        val shared = Playlist("3", "Community Vibes", 60L, null).apply { owner = "admin" }
        val otherTaggedAdminOwner = Playlist("4", "Chill Jazz (@alice)", 60L, null).apply { owner = "hubert17" }

        val all = listOf(mineTagged, mineUntagged, shared, otherTaggedAdminOwner)
        assertEquals(
            listOf("1", "2"),
            PlaylistOwnershipUtil.filterOwned(all, "hubert17").map { it.id },
        )
        assertEquals(
            listOf("3", "4"),
            PlaylistOwnershipUtil.filterNonOwned(all, "hubert17").map { it.id },
        )
    }
}
