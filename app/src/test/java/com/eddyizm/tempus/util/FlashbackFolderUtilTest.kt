package com.eddyizm.tempus.util

import com.eddyizm.tempus.subsonic.models.Child
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FlashbackFolderUtilTest {

    @Test
    fun isYtmDeckRoot_matchesCaseInsensitivelyAndTrims() {
        assertTrue(FlashbackFolderUtil.isYtmDeckRoot("YTM-Deck"))
        assertTrue(FlashbackFolderUtil.isYtmDeckRoot(" ytm-deck "))
        assertFalse(FlashbackFolderUtil.isYtmDeckRoot("Music"))
        assertFalse(FlashbackFolderUtil.isYtmDeckRoot(null))
    }

    @Test
    fun matchesDecadeFolder_matchesDecadeAndYearFormsOnly() {
        assertTrue(FlashbackFolderUtil.matchesDecadeFolder("1970s", 1970))
        assertTrue(FlashbackFolderUtil.matchesDecadeFolder(" 1970S ", 1970))
        assertTrue(FlashbackFolderUtil.matchesDecadeFolder("1970", 1970))
        assertFalse(FlashbackFolderUtil.matchesDecadeFolder("1980s", 1970))
        assertFalse(FlashbackFolderUtil.matchesDecadeFolder("", 1970))
        assertFalse(FlashbackFolderUtil.matchesDecadeFolder(null, 1970))
    }

    @Test
    fun isSubcategoryContainer_matchesOpmCaseInsensitively() {
        assertTrue(FlashbackFolderUtil.isSubcategoryContainer("OPM"))
        assertTrue(FlashbackFolderUtil.isSubcategoryContainer(" opm "))
        assertFalse(FlashbackFolderUtil.isSubcategoryContainer("Japanese"))
        assertFalse(FlashbackFolderUtil.isSubcategoryContainer(null))
    }

    @Test
    fun mergeAndDeduplicate_combinesRandomAndFolderSongsSkipsDirsAndCaps() {
        val dirEntry = Child(id = "dir-1", isDir = true, title = "Gold_slow")
        val sharedFromFolder = Child(id = "s-1", isDir = false, title = "Dancing Queen")
        val sharedFromRandom = Child(id = "s-1", isDir = false, title = "Dancing Queen")
        val folderOnly = Child(id = "s-2", isDir = false, title = "Manila")
        val randomOnly = Child(id = "s-3", isDir = false, title = "Hotel California")

        val merged = FlashbackFolderUtil.mergeAndDeduplicate(
            randomSongs = listOf(sharedFromRandom, randomOnly),
            folderSongs = listOf(dirEntry, sharedFromFolder, folderOnly),
            maxCount = 500,
        )

        assertEquals(3, merged.size)
        assertEquals(setOf("s-1", "s-2", "s-3"), merged.map { it.id }.toSet())

        val capped = FlashbackFolderUtil.mergeAndDeduplicate(
            randomSongs = listOf(sharedFromRandom, randomOnly),
            folderSongs = listOf(dirEntry, sharedFromFolder, folderOnly),
            maxCount = 2,
        )
        assertEquals(2, capped.size)
    }
}
