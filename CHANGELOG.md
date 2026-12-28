# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Changed

- Updated dependencies: Compose BOM 2026.12.00, fragment 1.9.2, coreKtx 1.20.0 and kotlin 2.5.0.

## [0.6] - 2026-12-23

### Added

- The switch button shows which of the active players is shown, e.g. 2/3, in its top right corner.
- The order in which the switch button goes through the players can be changed by drag and drop on
  the players page. The player that played last is always number 1.
  Newly detected players are added at the end.
- Several players can be favorites. A playing favorite is shown first, otherwise the one that
  played last; "Nothing is playing" opens that one.
- Optional listening statistics on a new page: listening time per day, week, month or year as bar
  charts in the colors of the players, with the time per player and the most played artists and
  titles of the favorites. You can go back period by period to the first recorded day. Choose
  whether to record favorites only, turned-on players or all players, and how long to keep the
  data (1, 3 or 6 months, 1 or 2 years, or forever). Recording is off by default and only counts
  actual playback. The 10 most played artists and titles are shown at the bottom; "Show all" opens
  the full list with a search. Artists separated by ", " count individually. Whether the statistics
  are part of the Android backup can be chosen too; by
  default they never leave the device.

### Changed

- The widget preview in the widget picker shows the current look, with framed buttons and the
  switch button.
- The players page lists the players in the chosen order instead of by name.
- Previous and next now behave like play when nothing is playing: they skip the track, then start
  playback, keep asking the player to play at the chosen interval and open the player after the
  chosen delay if nothing plays. While play shows the open symbol, they open the player and start
  playback as well.

## [0.5] - 2026-11-29

### Added

- If a tap on play still has not started the player when the widget stops trying, the play button
  shows the open symbol. A tap on it opens the player and starts playback. The normal play button
  returns as soon as the player plays again.
- How long the widget keeps trying to start playback after a tap on play (10, 15, 20, 30, 45 or 60
  seconds, default 15) and how often it asks the player to play meanwhile (every 1 to 5 seconds,
  default 2) can be chosen in the settings.

### Changed

- The time until the player is opened when a tap on play does nothing can now be chosen in the
  settings (2, 4, 6, 8 or 10 seconds, default 4) instead of only turning it on or off. If it was
  settings (2, 4, 6, 8 or 10 seconds, default 4) instead of only turning it on or off. If it was
  turned off in 0.4, it stays off.
- The open symbol on the cover is gone; a turned-off player is only indicated by the open symbol on
  the play button.
- The settings for the play button and for the appearance (cover colors, playback progress) moved to
  their own pages; the main settings page only shows a short summary of them.

### Fixed

- On tall widgets (e.g. 2x3, 2x4, 4x4) the cover no longer pushes the controls out of view. It moves
  above the title, or gets smaller next to it, whichever leaves the bigger cover.

## [0.4] - 2026-11-28

### Added

- If the player still does not play after the second try, the play button opens it. This can be
  turned off in the settings.
- The widget background takes the main color of the album cover, with black or white text for
  contrast. This can be turned off in the settings to use the system colors again.
- Players that offer extra buttons in their media controls, e.g. "Add to Liked Songs" in Spotify,
  get selectable icons on the players page. Up to five selected icons are shown next to the title,
  as many as fit. A button at the bottom of the page opens a legend of what each icon does.
- Titles that are too long for the widget scroll continuously instead of being cut off.
- The app version is shown at the bottom of the settings.

### Changed

- Widgets that are only one cell wide (1x1, 1x2) show just play/pause, as the three controls don't
  fit there.
- Updated dependencies: Compose BOM 2026.11.01 and Lifecycle 2.11.1.

### Fixed

- The widget keeps the last title instead of showing "Unknown title" while the player briefly has no
  track information, e.g. when switching songs. If it is still missing at the second update, the
  title is faded; from the sixth update on, "Unknown title" is shown.
- The open symbol on the play button always opens the player and starts playback. Before, it only
  started playback without opening the player if the player still had a session.

## [0.3.1] - 2026-10-28

### Added

- The play button shows a spinner while the player is starting or buffering, for up to 15 seconds.

### Fixed

- The play buttons keep asking the player to play every 2 seconds until it does, instead of giving
  up when the player ignored the first request.

## [0.3] - 2026-10-25

### Added

- Every player that shows up is remembered and listed on a separate players page in the settings.
  Players that are turned off there are ignored by the widget.
- A favorite player can be chosen on the players page. It replaces the fixed preference for
  Spotify, which stays the default favorite.
- Players can be forgotten by swiping them away on the players page. Uninstalled players and their
  covers are removed automatically. The page shows the app icon of each player.
- If several players are active, a switch button next to the title shows the next one. The picked
  player stays in the widget as long as it has a media session.
- If a turned-off player is connected, the widget shows an open symbol on the cover and the play
  button. Play then opens the shown player and starts playback, because Android would otherwise
  send it to the turned-off player.

### Changed

- "Detected session" in the settings shows the app name of the player, with the package name below.

### Fixed

- The cover no longer disappears when a player briefly sends its track info without a cover. The
  last cover of each player is kept until the player sends a new one, also for the remembered
  track.

## [0.2] - 2026-10-19

### Added

- Settings show the artist of the detected session and mark a remembered track as such.
- Settings explain how to allow restricted settings when Android blocks notification access, and
  that the access can be revoked at any time.
- Battery optimization section in the settings with a button that opens the app info.
- Screenshot, supported sizes, troubleshooting, known limitations and building sections in the
  README.
- Narrow widgets that are tall enough show title and artist above the buttons.
- The widget can be resized down to a single cell, showing only the three buttons. Missing access
  and "nothing playing" are shown there as a lock and a question mark icon.
- Playback progress as a subtle fill behind the widget, updated while the screen is on and unlocked.
  The update interval (1, 2, 3, 5 or 10 seconds, default 5) or turning it off can be chosen in the
  settings, which show the measured extra CPU load for the selected interval.

### Changed

- The widget keeps showing the last track when the player has released its media session (long
  pause, player killed, reboot) instead of "Nothing is playing". The buttons then send media keys,
  so the system restarts the last active player.
- Clearer widget messages for missing access and "nothing playing", shown on up to two lines.
  Tapping the missing access message now opens the app instead of failing silently.
- The "Adding the widget" section in the settings is hidden once a widget has been placed, and the
  "Detected session" section is hidden while notification access is missing.
- Settings have a tinted background, a music note next to the title, and buttons in the widget
  color with an arrow.
- Shorter README focused on users.
- The remembered track and its cover are excluded from Android backups, so a restored device does
  not show an old track. The settings are still backed up.

### Fixed

- The widget no longer stops updating when Android disconnects the notification listener: the app
  requests a rebind right away, on every widget update and every 30 minutes.
- The widget no longer stops reacting to play, pause and progress when no session was found at the
  moment the notification listener connected, e.g. right after an app update.

## [0.1] - 2026-10-19

First public release.

### Added

- 4x1 home screen widget (Jetpack Glance) showing cover, title and artist of the current media session.
- Previous, play/pause and next buttons that control the active player via `MediaController`.
- Session selection: Spotify first, then any playing session, then the most recently active one.
- Layout that uses the whole widget area: cover on the left at full height, title and artist on the
  right with the buttons below them. The buttons grow with the widget.
- Adapts to the widget size: title and artist share one line on flat widgets, buttons move next to
  the text on very flat widgets, and only the buttons are shown on narrow widgets.
- Colors follow the system color settings (Material You) on Android 12+, with Spotify green as
  fallback on older versions; the button area is slightly darker than the background.
- Tapping cover or text opens the player app.
- Special states for missing notification access and for "nothing playing".
- Settings screen showing the notification access status and the detected session.
- GitHub Actions workflows for CI builds and signed tag releases.

[Unreleased]: https://github.com/Andrew4224/android-media-widget/compare/v0.6...HEAD

[0.6]: https://github.com/Andrew4224/android-media-widget/compare/v0.5...v0.6
[0.5]: https://github.com/Andrew4224/android-media-widget/compare/v0.4...v0.5
[0.4]: https://github.com/Andrew4224/android-media-widget/compare/v0.3.1...v0.4
[0.3.1]: https://github.com/Andrew4224/android-media-widget/compare/v0.3...v0.3.1
[0.3]: https://github.com/Andrew4224/android-media-widget/compare/v0.2...v0.3
[0.2]: https://github.com/Andrew4224/android-media-widget/compare/v0.1...v0.2
[0.1]: https://github.com/Andrew4224/android-media-widget/releases/tag/v0.1
