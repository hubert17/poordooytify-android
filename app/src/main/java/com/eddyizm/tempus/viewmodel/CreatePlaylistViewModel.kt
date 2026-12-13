package com.eddyizm.tempus.viewmodel

import android.annotation.SuppressLint
import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.MutableContextWrapper
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.annotation.Keep
import androidx.annotation.OptIn
import androidx.lifecycle.AndroidViewModel
import androidx.media3.common.util.UnstableApi
import com.eddyizm.tempus.R
import com.eddyizm.tempus.repository.PlaylistRepository
import com.eddyizm.tempus.util.PlaylistOwnershipUtil
import com.eddyizm.tempus.util.Preferences
import org.json.JSONObject

@OptIn(UnstableApi::class)
class CreatePlaylistViewModel(application: Application) : AndroidViewModel(application) {

    private val webContextWrapper = MutableContextWrapper(application)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val playlistRepository = PlaylistRepository()

    var webView: WebView? = null
        private set

    var lastLoadSignature: String? = null
    var lastThemeMode: String? = null
    var lastErrorMessage: String? = null
    var onPlaylistSyncedUi: ((String?) -> Unit)? = null

    @Keep
    private val hostBridge = PoordooytifyHostBridge(this)

    @SuppressLint("JavascriptInterface")
    fun obtainWebView(hostContext: Context, configure: (WebView) -> Unit): WebView {
        webContextWrapper.baseContext = hostContext
        val existing = webView
        if (existing != null) {
            (existing.parent as? ViewGroup)?.removeView(existing)
            return existing
        }
        return WebView(webContextWrapper).also { created ->
            created.addJavascriptInterface(hostBridge, "PoordooytifyHost")
            configure(created)
            webView = created
        }
    }

    fun detachFromHostContext() {
        onPlaylistSyncedUi = null
        webView?.let { wv ->
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.webViewClient = WebViewClient()
            wv.webChromeClient = null
        }
        webContextWrapper.baseContext = getApplication()
    }

    fun refreshPlaylists() {
        playlistRepository.refreshAllPlaylists()
    }

    fun resetWebView() {
        onPlaylistSyncedUi = null
        webView?.let { wv ->
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.webViewClient = WebViewClient()
            wv.webChromeClient = null
            wv.stopLoading()
            wv.loadUrl("about:blank")
            wv.clearHistory()
            wv.destroy()
        }
        webView = null
        lastLoadSignature = null
        lastThemeMode = null
        lastErrorMessage = null
    }

    override fun onCleared() {
        resetWebView()
        super.onCleared()
    }

    @Keep
    private class PoordooytifyHostBridge(
        private val viewModel: CreatePlaylistViewModel,
    ) {
        @JavascriptInterface
        fun copyText(text: String?): Boolean {
            val value = text ?: return false
            val app = viewModel.getApplication<Application>()
            val clipboard = app.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return false
            clipboard.setPrimaryClip(ClipData.newPlainText("Poordooytify Prompt", value))
            viewModel.mainHandler.post {
                Toast.makeText(app, R.string.create_playlist_prompt_copied, Toast.LENGTH_SHORT).show()
            }
            return true
        }

        @JavascriptInterface
        fun onPlaylistSynced(payloadJson: String?) {
            val rawName = parsePlaylistName(payloadJson)
            val cleanTitle = rawName?.let {
                PlaylistOwnershipUtil.parse(it, null, Preferences.getUser()).cleanTitle.takeIf { title ->
                    title.isNotBlank()
                }
            }
            viewModel.mainHandler.post {
                viewModel.refreshPlaylists()
                viewModel.onPlaylistSyncedUi?.invoke(cleanTitle)
            }
        }

        private fun parsePlaylistName(payloadJson: String?): String? {
            if (payloadJson.isNullOrBlank()) return null
            return try {
                JSONObject(payloadJson).optString("playlistName").takeIf { it.isNotBlank() }
            } catch (_: Exception) {
                payloadJson.trim().takeIf { it.isNotBlank() }
            }
        }
    }
}
