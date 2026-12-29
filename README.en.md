# exTile

[简体中文](README.md) | **English**

Let the Android Control Center find the magic of "balance" between simplicity and efficiency.

**NO ROOT NEEDED.**

![exTile banner](readme_assets/banner.webp)

---

exTile lets you keep your everyday Quick Settings tiles visible and tuck the rest away. Tap the exTile tile to show the extra tiles, then tap it again to hide them.

Built with **Jetpack Compose + MIUIX**, exTile lets you edit both layouts on one screen and switch between them with a tap.

## Screenshots

<p align="center">
  <img src="readme_assets/1.jpg" width="19%" alt="exTile screenshot 1" />
  <img src="readme_assets/2.jpg" width="19%" alt="exTile screenshot 2" />
  <img src="readme_assets/3.jpg" width="19%" alt="exTile screenshot 3" />
  <img src="readme_assets/4.jpg" width="19%" alt="exTile screenshot 4" />
  <img src="readme_assets/5.jpg" width="19%" alt="exTile screenshot 5" />
</p>

## Features

- **One-tap switching** — Tap exTile in Quick Settings to switch between the expanded and collapsed layouts. `ExTileService` handles the switch.
- **Tile editor** — Add system or custom tiles and drag them into place in a four-column grid. The exTile tile acts as a divider. Tiles before it stay visible in both layouts. Tiles after it appear only when expanded.
- **Backup and restore** — Export your configuration as JSON, restore it from a JSON backup, or import your current system layout.
- **Xiaomi support** — exTile detects MIUI and HyperOS and shows the fixed cards and the Edit tile in the editor.
- **Device-specific tiles** — The editor filters tiles based on your Android version, system properties, hardware, and whether your device runs Xiaomi or AOSP software.
- **Custom long-press action** — Long-press exTile to open the app, system settings, or another app of your choice.
- **Usage statistics** — See your total tap count and a heatmap for the last 10 days. The count combines taps to expand and collapse and excludes automatic collapses.

## Permissions

exTile switches layouts by reading and writing the `sysui_qs_tiles` system setting. You can grant `WRITE_SECURE_SETTINGS` through Shizuku or copy the adb command from the Home screen and run it manually.

If your system restricts direct access to this setting, the permission alone may be insufficient. In that case, keep Shizuku running and authorize exTile in Shizuku. On rooted devices, you can also grant exTile root access.

## Architecture

<details>
<summary>View the architecture diagram</summary>

```text
MainActivity
├── Listens for Shizuku permission changes
├── HorizontalPager with swipe navigation
│   ├── NavigationBar with background blur on compact screens
│   ├── NavigationRail on wide screens
│   └── HomeScreen / TileConfigScreen / SettingsScreen
└── NavDisplay
    ├── AppRoute : NavKey + miuix-nav NavController
    ├── NavTransitions.MiuixDefault with predictive back gestures
    ├── DocsScreen         Privacy policy, terms of service, and licenses
    └── DebugToolsScreen   Status, debugging tools, and tile setup

Tile configuration and system access
├── ConfigRepository       Stores layouts in DataStore Preferences
└── SecureSettingsHelper   Reads and writes sysui_qs_tiles
    ├── Android settings API
    ├── Shizuku
    │   ├── Shizuku.newProcess()
    │   └── CommandService (Shizuku UserService via AIDL)
    │       └── Runtime.exec() runs shell commands
    └── RootHelper

TileLongClickActivity
└── Receives ACTION_QS_TILE_PREFERENCES from Android
    └── Launches the selected long-press action and calls finish()
```

`MainActivity` hosts the entire UI. Secondary screens open on top of the main screen, which stays at the bottom of the back stack. Android needs a separate activity to handle long presses on the Quick Settings tile, so `TileLongClickActivity` must remain in the app.

</details>

## Project structure

<details>
<summary>Browse the project tree</summary>

```text
exTile/
├── AGENTS.md                    # Instructions for AI assistants
├── debug.ps1                    # Build, install, and launch the app
├── CONTEXT.md                   # Project context for AI assistants
├── TODO.md                      # Task list
├── settings.gradle.kts          # Project settings and JitPack repository
├── build.gradle.kts             # Top-level build script
├── gradle.properties            # Gradle configuration
├── local.properties             # Local Android SDK path
├── gradlew / gradlew.bat        # Gradle Wrapper
├── gradle/
│   └── libs.versions.toml       # Version catalog
└── app/
    ├── build.gradle.kts         # App module build script
    └── src/
        └── main/
            ├── AndroidManifest.xml
            ├── aidl/
            │   └── .../ICommandService.aidl
            ├── java/com/hrsthrt74/qstile/
            │   ├── MainActivity.kt           # Main UI, swipe navigation, and blur
            │   ├── TileLongClickActivity.kt  # Required activity for tile long presses
            │   ├── tile/
            │   │   └── ExTileService.kt      # Quick Settings tile service
            │   ├── data/
            │   │   ├── TileConfig.kt         # Tile configuration models
            │   │   ├── TileCatalog.kt        # TileInfo definitions and lookups
            │   │   ├── TileRequirement.kt    # Capability flags and system property checks
            │   │   ├── DeviceProfile.kt      # Device capabilities used to filter tiles
            │   │   ├── TileCapabilityFlags.kt # In-memory overrides for debugging
            │   │   ├── CustomTileUtils.kt    # Third-party tile discovery, parsing, and icons
            │   │   ├── ConfigRepository.kt   # Layout storage in DataStore
            │   │   ├── StatsRepository.kt    # Usage statistics in DataStore
            │   │   └── ThemeSettings.kt      # Theme preferences
            │   ├── shizuku/
            │   │   ├── ShizukuHelper.kt        # Shizuku status and permissions
            │   │   ├── SecureSettingsHelper.kt # Reads and writes secure settings
            │   │   └── CommandService.kt       # Shizuku UserService (AIDL)
            │   └── ui/
            │       ├── components/
            │       │   ├── AppBottomSheet.kt # Shared bottom sheet
            │       │   └── AppDialog.kt      # Shared dialog
            │       ├── theme/
            │       │   ├── Color.kt          # Predefined colors
            │       │   └── Theme.kt          # Dynamic theme controller
            │       ├── navigation/
            │       │   └── MainPagerState.kt # Swipe navigation state
            │       └── screens/
            │           ├── HomeScreen.kt       # Home
            │           ├── TileConfigScreen.kt # Drag-and-drop tile editor
            │           ├── SettingsScreen.kt   # Settings
            │           ├── LicensesScreen.kt   # Open-source licenses
            │           └── DebugToolsScreen.kt # Debugging tools
            └── res/
                └── drawable/                # Tile icons (tile_*.xml)
```

</details>

## Tech stack

<details>
<summary>View dependencies and versions</summary>

| Dependency | Version |
|------|------|
| Android Gradle Plugin | 9.4.1 |
| Kotlin Compose Plugin | 2.4.20 |
| Compose BOM | 2026.09.00 |
| Navigation Compose | 2.10.1 |
| NavigationEvent Compose | 1.1.2 |
| Activity Compose | 1.13.0 |
| Lifecycle (Runtime / ViewModel Compose) | 2.11.0 |
| DataStore Preferences | 1.2.1 |
| Core KTX / SplashScreen | 1.19.0 / 1.2.0 |
| Material Icons Extended | 1.7.8 |
| Shizuku API / Provider | 13.1.5 |
| MIUIX UI / Icons / Preference / Blur / Glass / Material / Nav | 0.9.5-rc06 |
| Calvin-LL/Reorderable | 3.1.0 |
| DeviceCompat | 2.6 |
| Microsoft Clarity Compose | 3.+ |
| Markwon | 4.6.2 |
| AboutLibraries | 15.2.0 |

- Language — Kotlin 2.4.20
- Package name — `com.hrsthrt74.qstile`

</details>

## License

exTile is licensed under the [GNU General Public License v3.0 (GPL-3.0)](LICENSE).

To view third-party licenses, go to **Settings → About → Privacy policy, terms of service & open-source licenses** and select the **Licenses** tab (`DocsTab.LICENSES` in `DocsScreen`).
