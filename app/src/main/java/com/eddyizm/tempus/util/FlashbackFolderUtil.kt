package com.eddyizm.tempus.util

import com.eddyizm.tempus.subsonic.models.Child
import java.util.Collections

object FlashbackFolderUtil {

    @JvmStatic
    fun isYtmDeckRoot(name: String?): Boolean {
        return name?.trim().equals("YTM-Deck", ignoreCase = true)
    }

    @JvmStatic
    fun matchesDecadeFolder(name: String?, decadeStartYear: Int): Boolean {
        val clean = name?.trim().orEmpty()
        if (clean.isEmpty()) return false
        return clean.equals("${decadeStartYear}s", ignoreCase = true) ||
            clean.equals(decadeStartYear.toString(), ignoreCase = true)
    }

    @JvmStatic
    fun isSubcategoryContainer(name: String?): Boolean {
        return name?.trim().equals("OPM", ignoreCase = true)
    }

    @JvmStatic
    fun mergeAndDeduplicate(
        randomSongs: List<Child>,
        folderSongs: List<Child>,
        maxCount: Int,
    ): List<Child> {
        val seen = LinkedHashMap<String, Child>()
        for (song in folderSongs) {
            val key = songKey(song) ?: continue
            seen.putIfAbsent(key, song)
        }
        for (song in randomSongs) {
            val key = songKey(song) ?: continue
            seen.putIfAbsent(key, song)
        }
        val merged = ArrayList(seen.values)
        Collections.shuffle(merged)
        return if (maxCount > 0 && merged.size > maxCount) {
            ArrayList(merged.subList(0, maxCount))
        } else {
            merged
        }
    }

    private fun songKey(song: Child?): String? {
        if (song == null || song.isDir) return null
        val id = song.id
        if (!id.isNullOrBlank()) return "id:$id"
        val path = song.path
        if (!path.isNullOrBlank()) return "path:$path"
        return null
    }
}
