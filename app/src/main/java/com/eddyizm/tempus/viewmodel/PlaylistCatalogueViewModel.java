package com.eddyizm.tempus.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;
import androidx.media3.common.util.UnstableApi;

import com.eddyizm.tempus.repository.PlaylistRepository;
import com.eddyizm.tempus.subsonic.models.Playlist;
import com.eddyizm.tempus.util.Constants;
import com.eddyizm.tempus.util.Preferences;

import java.util.List;

@UnstableApi
public class PlaylistCatalogueViewModel extends AndroidViewModel {
    private PlaylistRepository playlistRepository = new PlaylistRepository();

    private final MutableLiveData<String> playlistType = new MutableLiveData<>(Constants.PLAYLIST_ALL);
    private final MutableLiveData<String> sortOrder = new MutableLiveData<>(Constants.PLAYLIST_ORDER_BY_NAME);
    private final MediatorLiveData<String> queryTrigger = new MediatorLiveData<>();

    private final MutableLiveData<List<Playlist>> playlistList = new MutableLiveData<>(null);

    public PlaylistCatalogueViewModel(@NonNull Application application) {
        super(application);
        String currentPref = Preferences.getHomeSortPlaylists();
        sortOrder.setValue(currentPref);
        playlistRepository = new PlaylistRepository();

        queryTrigger.addSource(playlistType, type -> updateQueryTrigger());
        queryTrigger.addSource(sortOrder, order -> updateQueryTrigger());
        updateQueryTrigger();
    }

    private void updateQueryTrigger() {
        String currentType = playlistType.getValue() != null ? playlistType.getValue() : Constants.PLAYLIST_ALL;
        String currentOrder = sortOrder.getValue() != null ? sortOrder.getValue() : Constants.PLAYLIST_ORDER_BY_NAME;
        queryTrigger.setValue(currentType + "|" + currentOrder);
    }

    private final LiveData<List<Playlist>> sortedPlaylistList = Transformations.switchMap(queryTrigger, key -> {
        String currentType = playlistType.getValue();
        String order = sortOrder.getValue() != null ? sortOrder.getValue() : Constants.PLAYLIST_ORDER_BY_NAME;
        if (Constants.PLAYLIST_MINE.equals(currentType)) {
            return playlistRepository.getOwnedSortedPlaylists(order);
        }
        return playlistRepository.getSortedPlaylists(order);
    });

    public LiveData<List<Playlist>> getPlaylistList(LifecycleOwner owner) {
        if (playlistList.getValue() == null) {
            playlistRepository.getPlaylists(false, -1).observe(owner, playlistList::postValue);
        }

        return playlistList;
    }

    public void setSortOrder(String order) {
        android.util.Log.d("TempusLog", "ViewModel setSortOrder called with: " + order);
        Preferences.setHomeSortPlaylists(order);
        sortOrder.setValue(order);
    }

    public LiveData<List<Playlist>> getSortedPlaylistList() {
        return sortedPlaylistList;
    }

    public void setType(String type) {
        playlistType.setValue(type != null ? type : Constants.PLAYLIST_ALL);
    }

    public String getType() {
        return playlistType.getValue();
    }
}
