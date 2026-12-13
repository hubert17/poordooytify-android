package com.eddyizm.tempus.ui.fragment

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.media3.common.util.UnstableApi
import com.eddyizm.tempus.R
import com.eddyizm.tempus.databinding.FragmentCreatePlaylistBinding
import com.eddyizm.tempus.helper.ThemeHelper
import com.eddyizm.tempus.navigation.NavigationController
import com.eddyizm.tempus.ui.activity.MainActivity
import com.eddyizm.tempus.util.CreatePluginUrlBuilder
import com.eddyizm.tempus.util.Preferences
import com.eddyizm.tempus.viewmodel.CreatePlaylistViewModel
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.snackbar.Snackbar
import java.util.Locale

@OptIn(UnstableApi::class)
class CreatePlaylistFragment : Fragment() {

    private var _binding: FragmentCreatePlaylistBinding? = null
    private val bind: FragmentCreatePlaylistBinding
        get() = _binding!!

    private lateinit var viewModel: CreatePlaylistViewModel
    private var mainActivity: MainActivity? = null
    private var navigationController: NavigationController? = null
    private var expectedHost: String? = null

    private val backPressedCallback = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            val wv = viewModel.webView
            if (wv != null && wv.canGoBack()) {
                wv.goBack()
            } else {
                isEnabled = false
                requireActivity().onBackPressedDispatcher.onBackPressed()
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        mainActivity = activity as? MainActivity
        navigationController = mainActivity?.navigationController
        _binding = FragmentCreatePlaylistBinding.inflate(inflater, container, false)
        viewModel = ViewModelProvider(requireActivity())[CreatePlaylistViewModel::class.java]
        return bind.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initAppBar()
        setupWindowInsets()
        setupBackNavigation()
        setupWebView()
    }

    override fun onStart() {
        super.onStart()
        mainActivity?.toggleBottomNavigationBarVisibilityOnOrientationChange()
        mainActivity?.setBottomSheetVisibility(true)
    }

    override fun onPause() {
        try {
            CookieManager.getInstance().flush()
        } catch (_: Exception) {
        }
        if (viewModel.lastLoadSignature != null) {
            viewModel.refreshPlaylists()
        }
        super.onPause()
    }

    override fun onDestroyView() {
        viewModel.detachFromHostContext()
        _binding = null
        super.onDestroyView()
    }

    private fun initAppBar() {
        val hostActivity = mainActivity ?: return
        val toolbar = bind.root.findViewById<MaterialToolbar>(R.id.toolbar) ?: return
        hostActivity.setSupportActionBar(toolbar)
        navigationController?.setHamburgerMenuForLandscape(hostActivity, toolbar)
        toolbar.overflowIcon?.setTint(ContextCompat.getColor(requireContext(), R.color.titleTextColor))
    }

    private fun setupWindowInsets() {
        val defaultBottomPadding = resources.getDimensionPixelSize(R.dimen.global_padding_bottom)
        ViewCompat.setOnApplyWindowInsetsListener(bind.createContentRoot) { target, insets ->
            val imeBottom = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
            val bottomPadding = if (imeBottom > 0) imeBottom else defaultBottomPadding
            target.setPadding(
                target.paddingLeft,
                target.paddingTop,
                target.paddingRight,
                bottomPadding,
            )
            insets
        }
        ViewCompat.requestApplyInsets(bind.createContentRoot)
    }

    private fun setupBackNavigation() {
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, backPressedCallback)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        val baseUrl = Preferences.getYtmDeckUrl()
        val username = Preferences.getUser()
        val token = Preferences.getYtmDeckPluginToken()
        val themeMode = ThemeHelper.resolveEffectiveThemeMode(requireContext())
        val accentHex = ThemeHelper.resolveEffectiveAccentHex(requireContext())
        expectedHost = CreatePluginUrlBuilder.extractHost(baseUrl)

        val surfaceColor = resolveSurfaceColor()

        val webView = viewModel.obtainWebView(requireContext()) { created ->
            created.settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                loadsImagesAutomatically = true
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                setSupportMultipleWindows(false)
            }
            val cookieManager = CookieManager.getInstance()
            cookieManager.setAcceptCookie(true)
            cookieManager.setAcceptThirdPartyCookies(created, true)
        }

        webView.setBackgroundColor(surfaceColor)
        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                val binding = _binding ?: return
                if (newProgress in 1..99) {
                    binding.createProgressBar.visibility = View.VISIBLE
                    binding.createProgressBar.progress = newProgress
                } else {
                    binding.createProgressBar.visibility = View.GONE
                }
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?,
            ): Boolean {
                val uri = request?.url ?: return false
                val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
                if (scheme == "about") return false
                val host = uri.host?.lowercase(Locale.US)
                if (expectedHost != null && host == expectedHost) {
                    return false
                }
                if (scheme == "http" || scheme == "https") {
                    try {
                        startActivity(Intent(Intent.ACTION_VIEW, uri))
                    } catch (_: ActivityNotFoundException) {
                    }
                    return true
                }
                return false
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                viewModel.lastErrorMessage = null
                _binding?.let {
                    it.createErrorOverlay.visibility = View.GONE
                    it.createProgressBar.visibility = View.VISIBLE
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                _binding?.createProgressBar?.visibility = View.GONE
                backPressedCallback.isEnabled = view?.canGoBack() == true
                view?.evaluateJavascript(CLIPBOARD_POLYFILL_JS, null)
            }

            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                super.doUpdateVisitedHistory(view, url, isReload)
                backPressedCallback.isEnabled = view?.canGoBack() == true
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?,
            ) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame == true) {
                    viewModel.lastErrorMessage = error?.description?.toString()
                    showErrorOverlay()
                }
            }

            override fun onReceivedHttpError(
                view: WebView?,
                request: WebResourceRequest?,
                errorResponse: WebResourceResponse?,
            ) {
                super.onReceivedHttpError(view, request, errorResponse)
                if (request?.isForMainFrame == true && (errorResponse?.statusCode ?: 0) >= 500) {
                    viewModel.lastErrorMessage = "HTTP ${errorResponse?.statusCode}"
                    showErrorOverlay()
                }
            }
        }

        bind.createWebviewContainer.removeAllViews()
        bind.createWebviewContainer.addView(
            webView,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
        backPressedCallback.isEnabled = webView.canGoBack()

        viewModel.onPlaylistSyncedUi = { cleanTitle ->
            showPlaylistReadySnackbar(cleanTitle)
        }

        bind.createRetryButton.setOnClickListener {
            val freshBaseUrl = Preferences.getYtmDeckUrl()
            val freshUser = Preferences.getUser()
            val freshToken = Preferences.getYtmDeckPluginToken()
            val freshTheme = ThemeHelper.resolveEffectiveThemeMode(requireContext())
            val freshAccent = ThemeHelper.resolveEffectiveAccentHex(requireContext())
            expectedHost = CreatePluginUrlBuilder.extractHost(freshBaseUrl)
            viewModel.lastLoadSignature = CreatePluginUrlBuilder.buildLoadSignature(
                freshBaseUrl,
                freshUser,
                freshAccent,
                freshToken,
            )
            viewModel.lastThemeMode = freshTheme
            viewModel.lastErrorMessage = null
            bind.createErrorOverlay.visibility = View.GONE
            webView.loadUrl(
                CreatePluginUrlBuilder.buildPluginUrl(
                    freshBaseUrl,
                    freshUser,
                    freshTheme,
                    freshAccent,
                    freshToken,
                )
            )
        }

        val loadSignature = CreatePluginUrlBuilder.buildLoadSignature(
            baseUrl,
            username,
            accentHex,
            token,
        )
        val currentUrl = webView.url
        if (viewModel.lastLoadSignature != loadSignature || currentUrl.isNullOrBlank() || currentUrl == "about:blank") {
            viewModel.lastLoadSignature = loadSignature
            viewModel.lastThemeMode = themeMode
            viewModel.lastErrorMessage = null
            bind.createErrorOverlay.visibility = View.GONE
            webView.loadUrl(
                CreatePluginUrlBuilder.buildPluginUrl(
                    baseUrl,
                    username,
                    themeMode,
                    accentHex,
                    token,
                )
            )
        } else {
            if (viewModel.lastThemeMode != themeMode) {
                viewModel.lastThemeMode = themeMode
                webView.evaluateJavascript(
                    "window.__poordooytifySetTheme && window.__poordooytifySetTheme('$themeMode');",
                    null,
                )
            }
            if (viewModel.lastErrorMessage != null) {
                showErrorOverlay()
            } else {
                bind.createErrorOverlay.visibility = View.GONE
            }
        }
    }

    private fun showErrorOverlay() {
        val binding = _binding ?: return
        binding.createProgressBar.visibility = View.GONE
        binding.createErrorOverlay.visibility = View.VISIBLE
    }

    private fun showPlaylistReadySnackbar(cleanTitle: String?) {
        val binding = _binding ?: return
        if (!isAdded) return
        val message = if (!cleanTitle.isNullOrBlank()) {
            getString(R.string.create_playlist_ready_named, cleanTitle)
        } else {
            getString(R.string.create_playlist_ready_generic)
        }
        val snackbar = Snackbar.make(binding.createContentRoot, message, Snackbar.LENGTH_LONG)
            .setAction(R.string.create_playlist_ready_action) {
                mainActivity?.navController?.navigate(R.id.libraryFragment)
            }
        val bottomNav = mainActivity?.findViewById<View>(R.id.bottom_navigation)
        if (bottomNav != null && bottomNav.visibility == View.VISIBLE) {
            snackbar.setAnchorView(bottomNav)
        }
        snackbar.show()
    }

    private fun resolveSurfaceColor(): Int {
        val typedValue = TypedValue()
        return if (requireContext().theme.resolveAttribute(
                com.google.android.material.R.attr.colorSurface,
                typedValue,
                true,
            )
        ) {
            typedValue.data
        } else {
            Color.BLACK
        }
    }

    companion object {
        private const val CLIPBOARD_POLYFILL_JS = """
            (function() {
              if (!window.PoordooytifyHost || window.__poordooytifyClipboardPatched) return;
              window.__poordooytifyClipboardPatched = true;
              var nativeCopy = function(text) {
                var ok = window.PoordooytifyHost.copyText(String(text || ''));
                return ok ? Promise.resolve() : Promise.reject(new Error('Clipboard copy failed'));
              };
              try {
                if (!navigator.clipboard) {
                  Object.defineProperty(navigator, 'clipboard', {
                    value: { writeText: nativeCopy },
                    configurable: true
                  });
                } else {
                  navigator.clipboard.writeText = nativeCopy;
                }
              } catch (e) {}
            })();
        """
    }
}
