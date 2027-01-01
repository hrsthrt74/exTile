# Changelog

<!--
Maintenance notes (never rendered in the app, never included in any version section):
This file is packaged with the app (copied into assets/CHANGELOG.en.md at build time) and is
shown offline in Settings → Version → Check for updates when the app language is not Chinese.

When releasing, add a new section at the TOP of this file:
- Level-2 heading `## <version> (YYYY-MM-DD)`; the version must match `versionName` in
  app/build.gradle.kts (a `v` prefix is allowed), and the date is the release day;
- Keep the same section order as CHANGELOG.md (zh) so both languages stay in sync;
- `###` headings inside a section are sub-headings and do not split sections.
-->

## 1.1.2 (2027-01-02)

In standard mode, you can now choose how long exTile waits before collapsing tiles. A longer delay in landscape can help keep tiles expanded while you scroll.

### ✨ New features

- **Custom collapse delay**
  - Turn on Auto-collapse in Settings → General, then drag the slider or enter a value from 100 to 5000 ms. The default is 600 ms.
  - Both orientations use the same delay by default. Turn on “Separate delay in landscape” to set a different delay for landscape. It starts at 3000 ms.
- Tap the info button next to Auto-collapse to learn when the timer starts and why tiles may collapse early or late. You can also check the battery optimization status and open system settings if needed.

### 🐛 Bug fixes

- Fixed the horizontal alignment of the JumpNext up and down arrow icons.

## 1.1.1 (2026-12-27)

The exTile tile icon can now change as the layout expands or collapses. Creative mode also supports a separate icon for each layer. This update refines glass effects across several screens and fixes issues with root access.

### ✨ New features

- **Linked tile icons**
  - Three new icon pairs automatically reverse the arrow direction when the layout expands or collapses.
  - Choose a pair in Settings → General → Icon.
- **Custom icons for each layer in Creative mode**
  - Turn on “Customize icons for each layer” in Settings → General, then choose an icon for each layer on the Edit screen.
  - Standard mode and Creative mode save their icon settings separately.
  - You can back up and restore per-layer icons. Older backups still work.
- Refreshed the default exTile tile icon.
- Added a Contributors page under Settings → About. Thank you to everyone who has contributed to exTile!

### 🛠 Improvements

- Refined glass effects and scrolling behavior in the Add tiles panel and the Creative mode layer switcher.
- The app no longer requests root access on startup or when the layout automatically collapses in the background.
- Improved how the app retries permission requests and reads and writes the system tile configuration.

### 🐛 Bug fixes

- Fixed an issue where the “Permission required” dialog could appear even after root access had been granted. ([#2](https://github.com/hrsthrt74/exTile/pull/2), thanks to [@ChenXiaoming233](https://github.com/ChenXiaoming233))
- Fixed an issue where a retry could continue after the permission dialog was dismissed.
- Fixed incorrect backgrounds on some glass controls in the Add tiles panel.

## 1.1.0 (2026-12-18)

This is a major update. The entire app now uses the OS4 glass style, with improvements to many everyday interactions. The redesigned usage stats show a clearer total and a heatmap. The new Creative mode lets you fully customize two tile layouts and switch between them.

### ✨ New features

- **Creative mode** (experimental)
  - Turn it on in Settings → Advanced
  - Choose and arrange the tiles on each of two layers, then tap the exTile tile to switch between them
  - Choose whether to show tile names and Xiaomi Smart Hub on each layer
  - Pick a layer to switch to automatically when you close the control center
  - Creative mode saves its layouts separately and supports backup and restore. You can switch back to your original expanded and collapsed layouts at any time
- **OS4 glass style** brings a new look to the top bar, navigation bar, dialogs, menus, and more. You can switch back to the classic style in Settings
- **Redesigned usage stats** combine your previous expand and collapse counts into a single lifetime total and show a heatmap for the last 10 days
- **Keep adding** lets you add several tiles in a row without reopening the tile picker
- **Batch delete tiles** lets you tap the badge on each tile you want to remove
- You can now choose “Add exTile tile” from the tile editor
- Tap the new “Did you know?” card on the home screen to browse tips
- A new “What's new in exTile” tour highlights the main changes after you update
- Local log management lets you keep crash reports, enable debug logging, and export logs
- On Xiaomi tablets, you can choose “WLAN + Bluetooth” or “WLAN + Mobile data” as your fixed tiles
- Added VoWiFi 1 and VoWiFi 2 tiles for Xiaomi devices running international firmware

### 🛠 Improvements

- Redesigned the home screen, tile editor, settings, and onboarding screens
- Combined system and third-party tiles in one picker with separate tabs and search
- Refined tile menus, press effects, haptic feedback, and screen transitions
- Redesigned the permissions card and made it easier to grant missing permissions
- Combined backup and restore in one place and simplified managing and restoring backups
- You can now refresh the system tile configuration manually and copy it with one tap
- Release notes are now bundled with the app and available offline
- Improved when and how quickly the tile layout collapses automatically
- Updated the app icon to support Android adaptive icons
- Made feedback easier to find and added Alipay as a donation option

### 🐛 Bug fixes

- Fixed an issue where swiping within the control center could accidentally collapse the tile layout
- Fixed an issue that prevented the Wireless debugging tile from being added
- Fixed incorrect positioning of the tile action menu
- Fixed the splash screen icon being cropped on some devices
- Fixed the Xiaomi Smart Hub sync option appearing on non-Xiaomi devices

## 1.0.2 (2026-10-10)

This release adds Root mode, polishes the onboarding flow and release note display, and fixes an onboarding hang.

### ✨ New features

- **Root mode**: rooted devices can complete the permission grant during onboarding without installing Shizuku
- **Control panel opens after adding the tile in OOBE**: exTile now tries to pull up the control center once the tile is added, so you can tap "Edit" right away

### 🛠 Improvements

- Release notes in the update dialog are now rendered as Markdown
- "Progressive blur" now appears only when "Blur effects" is enabled, and its summary was removed
- Skip countdown shortened from 5 s to 3 s; donation and about page copy updated
- Debug tools now report "Root available" and the active privilege channel

### 🐛 Bug fixes

- Fixed importing tiles from system hanging during onboarding on some devices

## 1.0.1 (2026-10-04)

A maintenance release that fixes several onboarding issues and improves the tile catalog.

### ✨ New features

- **Import tiles from system**: new entry in the editor's three-dot menu
- **Cleaner add-tile sheet**: tiles without icons are hidden automatically
- **Smarter device gating**: the Workstation tile shows on Xiaomi-family tablets only; the cooling fan tile is gated by device codename
- **Smoother OOBE**: the skip button is now always visible, countdown shortened to 3 s

### 🐛 Bug fixes

- Disabled exTile tile actions until OOBE completes
- The OOBE import preview no longer shows or counts `edit` tiles
- Fixed the excessive top margin on the home screen and the debug tools entry icon

## 1.0.0 (2026-10-01)

The first stable release of exTile: the magic that balances simplicity and efficiency for your Android control center.

- **One-tap layout switch**: tap the exTile tile to instantly toggle between the collapsed and expanded layouts
- **One-page tile editor**: drag-and-drop in a 4-column grid, with undo
- **Rich tile collection**: built-in system catalog plus custom and third-party tiles, all searchable
- **Xiaomi / HyperOS extras**: automatic MIUI / HyperOS detection, with sync for "Wordless mode" and the fused device hub
- **Backup & restore**: JSON export / import / clipboard, multiple backup slots, one-tap import from the system
- **Usage stats**: expand / collapse counters shown on the home screen
- **Polished UI**: HyperOS-inspired design with dynamic color and dark mode; adaptive for phones, tablets and landscape
