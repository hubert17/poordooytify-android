package com.eddyizm.tempus.database.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.eddyizm.tempus.subsonic.models.Playlist;

import java.util.List;

@Dao
public interface PlaylistDao {

    @Query("SELECT * FROM playlist")
    LiveData<List<Playlist>> getAll();

    @Query("SELECT * FROM playlist")
    List<Playlist> getAllSync();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(Playlist playlist);

    // Insert only if the row is absent. REPLACE would delete-then-reinsert an existing
    // playlist, which fails the playlist_song foreign key when its songs already exist
    // (and can race when several callers cache the same playlist at once). Used to make
    // sure a deep-linked playlist's row exists before caching its songs. See issue #729.
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insertIfAbsent(Playlist playlist);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<Playlist> playlists);

    @Delete
    void delete(Playlist playlist);

    @Query("DELETE FROM playlist WHERE id = :playlistId")
    void deleteById(String playlistId);

    @Query("DELETE FROM playlist")
    void deleteAll();

    @Query("SELECT coverArt FROM playlist WHERE id = :playlistId")
    String getPlaylistCoverArtId(String playlistId);

    /**
     * The visibility the server last reported for this playlist, or null when there is no cached
     * value for it. The
     * full playlist list refreshes this row on every load, so it is the newest value the app has
     * without asking the server again.
     */
    @Query("SELECT isUniversal FROM playlist WHERE id = :playlistId")
    Boolean isPlaylistPublic(String playlistId);

    @Query("UPDATE playlist SET name = :newName WHERE id = :playlistId")
    void updateName(String playlistId, String newName);

    @Query("UPDATE playlist SET lastPlayed = :timestamp WHERE id = :playlistId")
    void updateLastPlayed(String playlistId, long timestamp);

    @Query("UPDATE playlist SET isUniversal = :isUniversal WHERE id = :playlistId")
    void updateVisibility(String playlistId, Boolean isUniversal);

    /**
     * Full list query used by PlaylistCatalogueFragment and PlaylistChooserDialog.
     */
    @Query("SELECT p.*, (pp.playlistId IS NOT NULL) AS isPinned " +
       "FROM playlist p " +
       "LEFT JOIN pinned_playlist pp ON p.id = pp.playlistId " +
       "ORDER BY " +
       "CASE WHEN :sortMethod = 'ORDER_BY_PINNED' THEN pp.playlistId IS NOT NULL END DESC, " +
       "CASE " +
       "  WHEN (:currentUser != '' AND LOWER(TRIM(p.name)) LIKE '% (@' || LOWER(:currentUser) || ')') THEN 0 " +
       "  WHEN TRIM(p.name) LIKE '% (@%)' THEN 2 " +
       "  WHEN (:currentUser != '' AND LOWER(IFNULL(p.owner, '')) = LOWER(:currentUser)) THEN 0 " +
       "  ELSE 1 " +
       "END ASC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_RANDOM' THEN RANDOM() END ASC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_NAME' THEN LOWER(p.name) END ASC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_DATE' THEN p.created END DESC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_SONGS' THEN p.songCount END DESC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_LAST_PLAYED' THEN p.lastPlayed END DESC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_LAST_UPDATED' THEN p.changed END DESC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_BOTH' THEN MAX(p.lastPlayed, IFNULL(p.changed, 0)) END DESC")
    LiveData<List<Playlist>> getSortedPlaylists(String sortMethod, String currentUser);

    /**
     * Preview query used by HomeViewModel and LibraryViewModel.
     * Includes a LIMIT clause to only return a subset (e.g., 10 or 20 items).
     */
    @Query("SELECT p.*, (pp.playlistId IS NOT NULL) AS isPinned " +
       "FROM playlist p " +
       "LEFT JOIN pinned_playlist pp ON p.id = pp.playlistId " +
       "ORDER BY " +
       "CASE WHEN :sortMethod = 'ORDER_BY_PINNED' THEN pp.playlistId IS NOT NULL END DESC, " +
       "CASE " +
       "  WHEN (:currentUser != '' AND LOWER(TRIM(p.name)) LIKE '% (@' || LOWER(:currentUser) || ')') THEN 0 " +
       "  WHEN TRIM(p.name) LIKE '% (@%)' THEN 2 " +
       "  WHEN (:currentUser != '' AND LOWER(IFNULL(p.owner, '')) = LOWER(:currentUser)) THEN 0 " +
       "  ELSE 1 " +
       "END ASC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_RANDOM' THEN RANDOM() END ASC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_NAME' THEN LOWER(p.name) END ASC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_DATE' THEN p.created END DESC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_SONGS' THEN p.songCount END DESC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_LAST_PLAYED' THEN p.lastPlayed END DESC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_LAST_UPDATED' THEN p.changed END DESC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_BOTH' THEN MAX(p.lastPlayed, IFNULL(p.changed, 0)) END DESC " +
       "LIMIT :limit")
    LiveData<List<Playlist>> getSortedPlaylistsPreview(String sortMethod, String currentUser, int limit);

    /**
     * Owned-only full list query used by the "My Playlists" catalogue screen.
     */
    @Query("SELECT p.*, (pp.playlistId IS NOT NULL) AS isPinned " +
       "FROM playlist p " +
       "LEFT JOIN pinned_playlist pp ON p.id = pp.playlistId " +
       "WHERE (:currentUser != '' AND (" +
       "  LOWER(TRIM(p.name)) LIKE '% (@' || LOWER(:currentUser) || ')' " +
       "  OR (TRIM(p.name) NOT LIKE '% (@%)' AND LOWER(IFNULL(p.owner, '')) = LOWER(:currentUser))" +
       ")) " +
       "ORDER BY " +
       "CASE WHEN :sortMethod = 'ORDER_BY_PINNED' THEN pp.playlistId IS NOT NULL END DESC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_RANDOM' THEN RANDOM() END ASC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_NAME' THEN LOWER(p.name) END ASC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_DATE' THEN p.created END DESC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_SONGS' THEN p.songCount END DESC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_LAST_PLAYED' THEN p.lastPlayed END DESC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_LAST_UPDATED' THEN p.changed END DESC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_BOTH' THEN MAX(p.lastPlayed, IFNULL(p.changed, 0)) END DESC")
    LiveData<List<Playlist>> getOwnedSortedPlaylists(String sortMethod, String currentUser);

    /**
     * Owned-only preview query used by the top "My Playlists" section in LibraryFragment.
     */
    @Query("SELECT p.*, (pp.playlistId IS NOT NULL) AS isPinned " +
       "FROM playlist p " +
       "LEFT JOIN pinned_playlist pp ON p.id = pp.playlistId " +
       "WHERE (:currentUser != '' AND (" +
       "  LOWER(TRIM(p.name)) LIKE '% (@' || LOWER(:currentUser) || ')' " +
       "  OR (TRIM(p.name) NOT LIKE '% (@%)' AND LOWER(IFNULL(p.owner, '')) = LOWER(:currentUser))" +
       ")) " +
       "ORDER BY " +
       "CASE WHEN :sortMethod = 'ORDER_BY_PINNED' THEN pp.playlistId IS NOT NULL END DESC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_RANDOM' THEN RANDOM() END ASC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_NAME' THEN LOWER(p.name) END ASC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_DATE' THEN p.created END DESC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_SONGS' THEN p.songCount END DESC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_LAST_PLAYED' THEN p.lastPlayed END DESC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_LAST_UPDATED' THEN p.changed END DESC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_BOTH' THEN MAX(p.lastPlayed, IFNULL(p.changed, 0)) END DESC " +
       "LIMIT :limit")
    LiveData<List<Playlist>> getOwnedPlaylistsPreview(String sortMethod, String currentUser, int limit);

    /**
     * Non-owned preview query (Shared and Others only) used by the bottom "Playlists" section
     * in LibraryFragment so owned playlists are not duplicated on the same screen.
     */
    @Query("SELECT p.*, (pp.playlistId IS NOT NULL) AS isPinned " +
       "FROM playlist p " +
       "LEFT JOIN pinned_playlist pp ON p.id = pp.playlistId " +
       "WHERE NOT (:currentUser != '' AND (" +
       "  LOWER(TRIM(p.name)) LIKE '% (@' || LOWER(:currentUser) || ')' " +
       "  OR (TRIM(p.name) NOT LIKE '% (@%)' AND LOWER(IFNULL(p.owner, '')) = LOWER(:currentUser))" +
       ")) " +
       "ORDER BY " +
       "CASE WHEN :sortMethod = 'ORDER_BY_PINNED' THEN pp.playlistId IS NOT NULL END DESC, " +
       "CASE WHEN TRIM(p.name) LIKE '% (@%)' THEN 2 ELSE 1 END ASC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_RANDOM' THEN RANDOM() END ASC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_NAME' THEN LOWER(p.name) END ASC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_DATE' THEN p.created END DESC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_SONGS' THEN p.songCount END DESC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_LAST_PLAYED' THEN p.lastPlayed END DESC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_LAST_UPDATED' THEN p.changed END DESC, " +
       "CASE WHEN :sortMethod = 'ORDER_BY_BOTH' THEN MAX(p.lastPlayed, IFNULL(p.changed, 0)) END DESC " +
       "LIMIT :limit")
    LiveData<List<Playlist>> getNonOwnedPlaylistsPreview(String sortMethod, String currentUser, int limit);

}