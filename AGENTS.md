# AGENTS.md - Tempus (Android Subsonic Client)

## Project Overview
**Tempus** is an open-source Android music client for Subsonic servers. Two product flavors:
- **tempus** (`com.eddyizm.tempus`) - GitHub release with Android Auto & Chromecast
- **degoogled** (`com.eddyizm.degoogled.tempus`) - IzzyOnDroid/F-Droid release, no Google services

## Build & Development

### Toolchain
- **Gradle**: 9.4.1 (wrapper)
- **AGP**: 9.2.1
- **Kotlin**: 2.2.10
- **Java**: 21 (via Foojay toolchain resolver in `settings.gradle`)
- **compileSdk/targetSdk**: 36
- **minSdk**: 24

### Key Commands
```bash
# Build both release APKs (as in CI)
./gradlew assembleTempusRelease
./gradlew assembleDegoogledRelease

# Build debug APKs (for testing)
./gradlew assembleTempusDebug
./gradlew assembleDegoogledDebug

# Run unit tests (per flavor)
./gradlew testTempusDebugUnitTest
./gradlew testDegoogledDebugUnitTest

# Run lint (per flavor/variant)
./gradlew lintTempusDebug
./gradlew lintTempusRelease
./gradlew lintDegoogledDebug
./gradlew lintDegoogledRelease

# Run all lint
./gradlew lint

# Run instrumented tests (requires device/emulator)
./gradlew connectedTempusDebugAndroidTest
./gradlew connectedDegoogledDebugAndroidTest

# Clean
./gradlew clean
```

### Build Notes
- Uses **version catalog** (`gradle/libs.versions.toml`) for dependency management
- **ProGuard/R8** enabled for release builds (`minifyEnabled`, `shrinkResources`)
- **Foojay resolver** downloads JDK 21 automatically (no system Java needed)
- Generates **universal APKs** (all ABIs in one APK) via `splits.abi`
- Room schema export to `app/schemas/`
- Mapping files generated for release builds (used for crash deobfuscation)

## Architecture
- **Language**: Kotlin (primary), some Java
- **Architecture**: MVVM-ish with Media3/ExoPlayer for playback
- **Key libs**: Room (DB), Retrofit/OkHttp (network), Media3/ExoPlayer (media), Glide (images), Material3
- **Flavors**: `tempus` (Media3 Cast) vs `degoogled` (no Cast)
- **Main package**: `com.eddyizm.tempus` (namespace), app IDs differ by flavor

## Testing
- **Unit tests**: JUnit 4 + Mockito + MockK (run via `test*UnitTest` tasks)
- **Instrumented tests**: AndroidX Test + Espresso (run via `connected*AndroidTest`)
- **No CI test execution** currently - tests run locally only
- Test configs in `app/build.gradle`: `testOptions.unitTests.returnDefaultValues = true`

## CI / Release Process
- **Prerelease** (`.github/workflows/github_prerelease.yml`): Triggered on `v*-dev*` tags, builds debug APKs, signs with release keystore
- **Release** (`.github/workflows/github_release.yml`): Triggered on `v*` tags (non-dev), builds both release flavors, signs, creates GitHub release with APKs + ProGuard mapping files (gzipped)
- **Signing**: Uses `r0adkll/sign-android-release` action with keystore from secrets
- **Java**: Zulu JDK 21 in CI

## Key Files
- `app/build.gradle` - Main build config, flavors, dependencies
- `gradle/libs.versions.toml` - Version catalog (all versions here)
- `settings.gradle` - Plugin management, Foojay resolver
- `app/proguard-rules.pro` - ProGuard rules (Retrofit, exceptions, line numbers)
- `bin/build.sh` - FFmpeg AAR build script (for custom decoder)

## Contributing Notes (from CONTRIBUTING.md)
- PRs against `development` branch
- Include before/after screenshots for UI changes
- Tests exist, but CI does not execute them; run the flavor-specific unit-test tasks locally.
- Update docs (`USAGE.md`) with changes
- Crash logs are obfuscated in release; deobfuscate with mapping.txt:
  ```bash
  $ANDROID_HOME/cmdline-tools/latest/bin/retrace app/build/outputs/mapping/tempusRelease/mapping.txt stack_error_transcript.txt
  ```

## Common Tasks

| Task | Command |
|------|---------|
| Build debug APK (tempus) | `./gradlew assembleTempusDebug` |
| Build release APK (both) | `./gradlew assembleTempusRelease assembleDegoogledRelease` |
| Run unit tests (tempus) | `./gradlew testTempusDebugUnitTest` |
| Run lint (all) | `./gradlew lint` |
| Clean build | `./gradlew clean` |
| Generate lint baseline | `./gradlew updateLintBaseline` |

## Gotchas
- **Two app IDs**: `com.eddyizm.tempus` vs `com.eddyizm.degoogled.tempus` - debug adds `.debug` suffix
- **Media3 Cast** only in `tempus` flavor (`tempusImplementation libs.media3.cast`)
- **FFmpeg decoder** is a local AAR (`libs/lib-decoder-ffmpeg-release.aar`), built separately via `bin/build.sh`
- **Room schemas** committed to `app/schemas/` - update on schema changes
- **No tests in CI** - run locally before PR
- **Java 21 required** (managed by Foojay in Gradle)

## Proguard mapping for Release

To deobfuscate crash logs:
```bash
$ANDROID_HOME/cmdline-tools/tools/bin/retrace app/build/outputs/mapping/tempusRelease/mapping.txt stack_error_transcript.txt
```

### Development Guidelines

1. **Testing**: Manual testing on physical devices is required - avoid VM testing for network/foreground service features
2. **Database Integrity**: `isDownloaded()` must stay authoritative (Media3 index + Room DB row); external deletes must purge the Media3 index via `DownloaderManager.remove(...)`.
3. **Notification UX**: Single notification with correct actions, tap opens app to queue fragment
4. **Cross-Flavour**: Test on both `tempus` and `degoogled` flavors as they have different capabilities

Skills provide specialized instructions and workflows for specific tasks.
Use the skill tool to load a skill when a task matches its description.
<available_skills>
  <skill>
    <name>customize-opencode</name>
    <description>Use ONLY when the user is editing or creating opencode's own configuration: opencode.json, opencode.jsonc, files under .opencode/, or files under ~/.config/opencode/. Also use when creating or fixing opencode agents, subagents, skills, plugins, MCP servers, or permission rules. Do not use for the user's own application code, or for any project that is not configuring opencode itself.</description>
    <location>&lt;built-in&gt;</location>
  </skill>
</available_skills>

## graphify

This project has a knowledge graph at graphify-out/ with god nodes, community structure, and cross-file relationships.

When the user types `/graphify`, use the installed graphify skill or instructions before doing anything else.

Rules:
- For codebase questions, first run `graphify query "<question>"` when graphify-out/graph.json exists. Use `graphify path "<A>" "<B>"` for relationships and `graphify explain "<concept>"` for focused concepts. These return a scoped subgraph, usually much smaller than GRAPH_REPORT.md or raw grep output.
- Dirty graphify-out/ files are expected after hooks or incremental updates; dirty graph files are not a reason to skip graphify. Only skip graphify if the task is about stale or incorrect graph output, or the user explicitly says not to use it.
- If graphify-out/wiki/index.md exists, use it for broad navigation instead of raw source browsing.
- Read graphify-out/GRAPH_REPORT.md only for broad architecture review or when query/path/explain do not surface enough context.
- After modifying code, run `graphify update .` to keep the graph current (AST-only, no API cost).

## Fork Sync & Branding Rules (Poordooytify)

This repository (`hubert17/poordooytify-android`) is a fork of `eddyizm/tempus` (`upstream`). All fork customizations live across **81 unique files** (`71` modified + `10` new) organized in **10 logical layers** below (`Layers 1–6` = `44` base branding/login files; `Layers 7–10` = `37` net-new feature files + shared touchpoints).

### Upstream Sync & Rebase Playbook
1. **Branch from the upstream tag** (never merge-commit upstream onto an older fork branch unless explicitly requested):
   ```bash
   git fetch upstream --tags
   git checkout -b poordooytify-<version> <tag>
   ```
2. **Replay Poordooytify layers in order** (`Layers 1 → 10`).
3. **Resolve `app/build.gradle` strictly monotonically**: keep `applicationId = 'com.hubert17.poordooytify'`, bump `versionCode` strictly higher than the previous shipped Poordooytify `versionCode` (and upstream's), and set `versionName '<upstream>-poordooytify.<n>'`.
4. **Known upstream conflict hotspots** (inspect carefully on every rebase):
   - `app/build.gradle` (`versionCode`, `versionName`, `BuildConfig` fields)
   - `app/src/main/java/com/eddyizm/tempus/service/BaseMediaService.kt` (`User-Agent: Poordooytify/1.0`)
   - `app/src/main/res/values/strings.xml` and `app/src/main/res/values-*/strings.xml`
   - `app/src/main/java/com/eddyizm/tempus/ui/activity/MainActivity.java` (`resetUserSession()`)
   - `app/src/main/java/com/eddyizm/tempus/repository/SongRepository.java` & `app/src/main/java/com/eddyizm/tempus/viewmodel/SongListPageViewModel.java` (`MEDIA_BY_YEAR`)
   - `app/src/main/java/com/eddyizm/tempus/database/dao/PlaylistDao.java` & `app/src/main/java/com/eddyizm/tempus/repository/PlaylistRepository.java`
5. **Audit diff parity** against this manifest before committing/building:
   ```bash
   git diff --name-only <tag>..HEAD | sort
   git diff --name-only <tag>..HEAD | wc -l
   ```

---

### Complete Customization Manifest (81 Unique Files Across 10 Layers)

1. **Layer 1 — Tracking & Repo (2 files)**
   - `AGENTS.md` `[MOD]` — Fork sync playbook, 10-layer customization manifest, and release tag workflow.
   - `.gitignore` `[MOD]` — Ignore `*.jks` and `*.keystore` signing files.

2. **Layer 2 — Build, App ID & Tempus-Only CI (3 files)**
   - `app/build.gradle` `[MOD]` — `tempus` flavor `applicationId = 'com.hubert17.poordooytify'` (installs side-by-side with official Tempus), fork `versionCode` / `versionName` (`<upstream>-poordooytify.<n>`), and `BuildConfig` injection (`YTM_DECK_URL`, `YTM_DECK_PLUGIN_TOKEN`) from env vars / `local.properties`.
   - `.github/workflows/github_release.yml` `[MOD]` — Tempus-only release build (`assembleTempusRelease`), `workflow_dispatch`, `secrets.YTM_DECK_PLUGIN_TOKEN` env injection, outputs `poordooytify-release.apk` and `mapping_Poordooytify.txt.gz`, `draft: false`.
   - `.github/workflows/github_prerelease.yml` `[MOD]` — Tempus-only debug prerelease build (`assembleTempusDebug`) with `secrets.YTM_DECK_PLUGIN_TOKEN` env injection; no `degoogled` or `play` workflow steps.

3. **Layer 3 — Custom Icons & Drawables (6 files)**
   - `app/src/main/res/drawable/ic_launcher_background.xml` `[MOD]`
   - `app/src/main/res/drawable/ic_launcher_foreground.xml` `[MOD]`
   - `app/src/main/res/drawable/ic_launcher_monochrome.xml` `[MOD]`
   - `app/src/main/res/drawable/ic_splash_logo.xml` `[MOD]`
   - `app/src/main/res/drawable/ic_toolbar_tempo.xml` `[MOD]`
   - `app/src/main/res/drawable/logo.xml` `[MOD]`

4. **Layer 4 — Strings, Copy & Client Branding (28 files)**
   - `app/src/main/res/values/strings.xml` `[MOD]` — `app_name` (`Poordooytify`), `default_server_url` (`https://music.bernardgabon.com`), fixed-server login strings (`login_missing_credentials`, `login_sign_in_button`, `login_signing_in`), `settings_github_link` (`https://github.com/hubert17/poordooytify-android`), `settings_support_discussion_link` (`https://github.com/hubert17/poordooytify-android/issues`), `la_backups_section_storage_placeholder` (`/storage/emulated/0/Poordooytify/Backups`), Poordooytify UI/widget/crash/about copy, plus Create tab, YTM-Deck Settings, and My Playlists strings.
   - Localized `app_name` (`Poordooytify`) across all 18 locale files `[MOD]`:
     - `app/src/main/res/values-az/strings.xml`
     - `app/src/main/res/values-b+es+419/strings.xml`
     - `app/src/main/res/values-ca/strings.xml`
     - `app/src/main/res/values-de/strings.xml`
     - `app/src/main/res/values-es-rES/strings.xml`
     - `app/src/main/res/values-eu/strings.xml`
     - `app/src/main/res/values-fr/strings.xml`
     - `app/src/main/res/values-it/strings.xml`
     - `app/src/main/res/values-ja/strings.xml`
     - `app/src/main/res/values-ko/strings.xml`
     - `app/src/main/res/values-pl/strings.xml`
     - `app/src/main/res/values-pt/strings.xml`
     - `app/src/main/res/values-ro/strings.xml`
     - `app/src/main/res/values-ru/strings.xml`
     - `app/src/main/res/values-sv/strings.xml`
     - `app/src/main/res/values-tr/strings.xml`
     - `app/src/main/res/values-zh-rTW/strings.xml`
     - `app/src/main/res/values-zh/strings.xml`
   - `app/src/main/res/values/lan_strings.xml` `[MOD]` — 3 Poordooytify LAN remote strings (`lan_update_both`, `lan_available`, `lan_tls_error`).
   - `app/src/main/java/com/eddyizm/tempus/ui/login/LoginBackupFragment.kt` `[MOD]` — Default export filename `"poordooytify_settings_$date.json"`.
   - `app/src/main/java/com/eddyizm/tempus/github/Github.java` `[MOD]` — `OWNER = "hubert17"`, `REPO = "poordooytify-android"`.
   - `app/src/main/java/com/eddyizm/tempus/ui/dialog/GithubTempoUpdateDialog.java` `[MOD]` — Neutral support/donation button removed.
   - `app/src/main/java/com/eddyizm/tempus/subsonic/SubsonicPreferences.java` `[MOD]` — `clientName = "Poordooytify"`.
   - `app/src/main/java/com/eddyizm/tempus/service/BaseMediaService.kt` `[MOD]` & `app/src/main/java/com/eddyizm/tempus/util/DownloadUtil.java` `[MOD]` — `User-Agent: Poordooytify/1.0`.
   - `app/src/tempus/java/com/eddyizm/tempus/repository/AutomotiveRepository.java` `[MOD]` & `app/src/tempus/java/com/eddyizm/tempus/service/MediaBrowserTree.kt` `[MOD]` — `"By Poordooytify"` Android Auto mix artist labels.

5. **Layer 5 — UI Defaults, Preferences & Toolbar (3 files)**
   - `app/src/main/java/com/eddyizm/tempus/util/Preferences.kt` `[MOD]` — `podcast_section_visibility`, `radio_section_visibility`, and `music_directory_section_visibility` default to `false` (Home starts Music-only; Library hides Music folders by default); `DYNAMIC_COLOR_ACCENT` defaults to `false`; `COLOR_ACCENT` defaults to `"HEX:#22C57E"`; adds `getYtmDeckUrl()` and `getYtmDeckPluginToken()`.
   - `app/src/main/res/xml/global_preferences.xml` `[MOD]` — Sets `android:defaultValue="false"` on `podcast_section_visibility`, `radio_section_visibility`, and `music_directory_section_visibility`; adds `settings_ytm_deck_category` (`ytm_deck_url`, `ytm_deck_plugin_token`).
   - `app/src/main/java/com/eddyizm/tempus/ui/fragment/ToolbarFragment.java` `[MOD]` — Shows logged-in username subtitle instead of server name when no multi-library selector is active.

6. **Layer 6 — Minimalist Fixed-Server Login (2 files)**
   - `app/src/main/res/layout/fragment_login.xml` `[MOD]` & `app/src/main/java/com/eddyizm/tempus/ui/fragment/LoginFragment.java` `[MOD]` — Username + password only against `default_server_url` (`DEFAULT_SERVER_ID = "poordooytify_default_server"`), no server list / multi-server UI, and no `LoginActivity` launcher shortcut.

7. **Layer 7 — YTM-Deck Plugin Integration: "Create" Tab & Retained WebView (14 net-new files; +6 shared with Layers 2, 4 & 5)**
   - *Shared*: `app/build.gradle`, `.github/workflows/github_release.yml`, `.github/workflows/github_prerelease.yml`, `app/src/main/java/com/eddyizm/tempus/util/Preferences.kt`, `app/src/main/res/xml/global_preferences.xml`, `app/src/main/res/values/strings.xml`.
   - `app/proguard-rules.pro` `[MOD]` — Keep `@android.webkit.JavascriptInterface` methods in R8 release builds.
   - `app/src/main/java/com/eddyizm/tempus/helper/ThemeHelper.kt` `[MOD]` — `resolveEffectiveThemeMode(Context)` (`"dark"`/`"light"`) & `resolveEffectiveAccentHex(Context)` (`#rrggbb`).
   - `app/src/main/res/drawable/ic_create_playlist.xml` `[NEW]` — 24dp sparkle vector icon for the **Create** tab.
   - `app/src/main/res/menu/bottom_nav_menu.xml` `[MOD]` & `app/src/main/res/menu/nav_drawer.xml` `[MOD]` — Insert `createPlaylistFragment` between `libraryFragment` and `downloadFragment`.
   - `app/src/main/res/layout/activity_main.xml` `[MOD]` — Reduce `bottom_navigation` horizontal padding (`24dp` → `12dp`) for 4-tab spacing.
   - `app/src/main/res/navigation/nav_graph.xml` `[MOD]` — Register `createPlaylistFragment`.
   - `app/src/main/java/com/eddyizm/tempus/navigation/NavigationHelper.java` `[MOD]` — Collapse expanded mini-player sheet on `R.id.createPlaylistFragment`.
   - `app/src/main/java/com/eddyizm/tempus/util/CreatePluginUrlBuilder.kt` `[NEW]` — Pure-JVM YTM-Deck plugin URL builder (`client=poordooytify`, `theme`, `accent`, `username`, optional `token`), theme-excluded load signature, and `extractHost`.
   - `app/src/main/java/com/eddyizm/tempus/viewmodel/CreatePlaylistViewModel.kt` `[NEW]` — Activity-scoped `MutableContextWrapper` WebView retainer hosting `@Keep PoordooytifyHostBridge` (`copyText`, `onPlaylistSynced`).
   - `app/src/main/res/layout/fragment_create_playlist.xml` `[NEW]` — Hosts `ToolbarFragment`, progress bar, WebView container, and offline/5xx Retry overlay.
   - `app/src/main/java/com/eddyizm/tempus/ui/fragment/CreatePlaylistFragment.kt` `[NEW]` — Retained WebView host with `navigator.clipboard.writeText` polyfill, live `window.__poordooytifySetTheme`, `CookieManager`, external browser links, IME-aware bottom padding, Back handling, and post-sync `Snackbar`.
   - `app/src/main/java/com/eddyizm/tempus/ui/activity/MainActivity.java` `[MOD]` — Clear `CookieManager` cookies (and Flashback folder cache) in `resetUserSession()`.
   - `app/src/test/java/com/eddyizm/tempus/util/CreatePluginUrlBuilderTest.kt` `[NEW]` — JUnit 4 tests for URL encoding, token omission, live-theme signature stability, and host parsing.

8. **Layer 8 — 3-Tier `(@username)` Playlist Ownership & Top "My Playlists" Section (17 net-new files; +3 shared with Layers 4 & 5)**
   - *Shared*: `app/src/main/java/com/eddyizm/tempus/util/Preferences.kt`, `app/src/main/res/xml/global_preferences.xml`, `app/src/main/res/values/strings.xml`.
   - `app/src/main/java/com/eddyizm/tempus/util/Constants.kt` `[MOD]` — Add `PLAYLIST_MINE = "MINE"`.
   - `app/src/main/java/com/eddyizm/tempus/util/PlaylistOwnershipUtil.kt` `[NEW]` — Parse trailing `(@username)` suffix, classify `OwnershipTier` (`MINE(0)` → `SHARED(1)` → `OTHER(2)`), strip suffix for display, format `• @other` subtitles, and filter owned/non-owned playlists.
   - `app/src/main/java/com/eddyizm/tempus/database/dao/PlaylistDao.java` `[MOD]` — Admin-safe 3-tier Room queries plus `getOwnedSortedPlaylists`, `getOwnedPlaylistsPreview`, and `getNonOwnedPlaylistsPreview` (zero schema migration).
   - `app/src/main/java/com/eddyizm/tempus/repository/PlaylistRepository.java` `[MOD]` — Inject `normalizedCurrentUser()` into sorted and ownership-filtered Room queries.
   - `app/src/main/java/com/eddyizm/tempus/viewmodel/LibraryViewModel.java` `[MOD]` — Top `getMyPlaylistSample` (owned, limit 5, last updated) and non-duplicate bottom `getPlaylistSample` (non-owned Shared/Others, limit 10).
   - `app/src/main/res/layout/fragment_library.xml` `[MOD]` & `app/src/main/java/com/eddyizm/tempus/ui/fragment/LibraryFragment.java` `[MOD]` — Add `library_my_playlist_sector` at top of Library with `"See all"` (`PLAYLIST_MINE`), long-press refresh, and empty-state `"Create your first playlist"` CTA jumping to Create tab.
   - `app/src/main/java/com/eddyizm/tempus/viewmodel/PlaylistCatalogueViewModel.java` `[MOD]` — `MediatorLiveData` switching between `PLAYLIST_MINE` (`getOwnedSortedPlaylists`) and `PLAYLIST_ALL` (`getSortedPlaylists`).
   - `app/src/main/res/layout/fragment_playlist_catalogue.xml` `[MOD]` & `app/src/main/java/com/eddyizm/tempus/ui/fragment/PlaylistCatalogueFragment.java` `[MOD]` — Support `PLAYLIST_MINE` title/filtering and clean header title ID.
   - `app/src/main/java/com/eddyizm/tempus/ui/adapter/PlaylistHorizontalAdapter.java` `[MOD]` & `app/src/main/java/com/eddyizm/tempus/ui/adapter/PlaylistDialogHorizontalAdapter.java` `[MOD]` — Clean titles, `• @other` subtitles, `@owner`-searchable filtering, and tier-aware name sorting.
   - `app/src/main/java/com/eddyizm/tempus/ui/fragment/PlaylistPageFragment.java` `[MOD]`, `app/src/main/java/com/eddyizm/tempus/ui/fragment/bottomsheetdialog/PlaylistBottomSheetDialog.java` `[MOD]`, & `app/src/main/java/com/eddyizm/tempus/ui/fragment/bottomsheetdialog/PlaylistRowBottomSheetDialog.java` `[MOD]` — Clean titles, `• @other` subtitles, and rename/delete display consistency.
   - `app/src/main/java/com/eddyizm/tempus/ui/dialog/PlaylistEditorDialog.java` `[MOD]` — Edit clean title and re-append ` (@<taggedOwner>)` on save for owned YTM-Deck playlists.
   - `app/src/test/java/com/eddyizm/tempus/util/PlaylistOwnershipUtilTest.kt` `[NEW]` — JUnit 4 tests for ownership tiers, admin-owner precedence, nested parens, sorting, and owned/non-owned filters.

9. **Layer 9 — Compact Catalogue & Song List Headers (2 net-new files; +2 shared with Layer 8)**
   - *Shared*: `app/src/main/res/layout/fragment_playlist_catalogue.xml`, `app/src/main/java/com/eddyizm/tempus/ui/fragment/PlaylistCatalogueFragment.java`.
   - `app/src/main/res/layout/fragment_song_list_page.xml` `[MOD]` & `app/src/main/java/com/eddyizm/tempus/ui/fragment/SongListPageFragment.java` `[MOD]` — Replace `172dp` `album_info_sector` spacer with `wrap_content` compact padding and `Math.abs(verticalOffset) >= headerHeight * 0.7f` toolbar-title threshold (shared with `fragment_playlist_catalogue.xml` & `PlaylistCatalogueFragment.java`).

10. **Layer 10 — Flashback `/YTM-Deck/` Decade Folders (4 net-new files; +1 shared with Layer 7)**
    - *Shared*: `app/src/main/java/com/eddyizm/tempus/ui/activity/MainActivity.java`.
    - `app/src/main/java/com/eddyizm/tempus/util/FlashbackFolderUtil.kt` `[NEW]` — Pure-JVM matching for `YTM-Deck`, decade folders (`<year>s` / `<year>`), `OPM` subcategory container, and track deduplication/shuffling.
    - `app/src/main/java/com/eddyizm/tempus/repository/SongRepository.java` `[MOD]` — `fetchFlashbackDecadeSongs` concurrently merging `getRandomSongs(year, year + 9)` with a 4-thread BFS over `/YTM-Deck/<year>s/` and `/YTM-Deck/OPM/<year>s/` (with cached root folder ID).
    - `app/src/main/java/com/eddyizm/tempus/viewmodel/SongListPageViewModel.java` `[MOD]` — Route `Constants.MEDIA_BY_YEAR` to `fetchFlashbackDecadeSongs(...)`.
    - `app/src/test/java/com/eddyizm/tempus/util/FlashbackFolderUtilTest.kt` `[NEW]` — JUnit 4 tests for YTM-Deck/decade/OPM matching and deduplicating merge.

### Flag & Ask on Conflicts/Overwrites
- Never silently overwrite any of the 81 fork customization files listed above.
- If an `upstream` sync introduces a merge conflict or upstream change affecting any of these files (or `app/build.gradle` / `strings.xml`), **stop, flag the affected lines, and ask the user** how to proceed before finalizing the sync.

## Git Push & Release Tag Workflow (Poordooytify)

- **`"git push"`**: Push commits to `origin main` only (`git push origin main`). Do **not** create or push any `v*` release tags.
- **`"git push tag release"`**: Push `main` to `origin` **and** create/push a `v*` release tag (e.g., `v4.32.0` or the next version tag, matching `versionName` in `app/build.gradle`) to `origin` so `.github/workflows/github_release.yml` runs and publishes `app-tempus-release.apk`.
