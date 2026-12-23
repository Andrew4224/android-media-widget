<div align="center">

# Media Widget

**A single-row (4x1) media widget for Android.**

[![Release](https://img.shields.io/github/v/release/Andrew4224/android-media-widget?include_prereleases)](https://github.com/Andrew4224/android-media-widget/releases)
[![License](https://img.shields.io/github/license/Andrew4224/android-media-widget)](LICENSE)
![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)

<img src="docs/screenshot.jpeg" alt="Media Widget showing cover art, title, artist and playback controls" width="840">

</div>

## About

Many media widgets take up at least two rows on the home screen. Media Widget needs only one – and works with any player that supports Android's media controls.

## Features

- Cover art, title, artist and playback controls in a single row
- Long titles scroll so you can read them completely
- Adapts its layout to the widget size, from 4x1 down to 1x1
- Opens the player with a tap on the cover or title
- Picks the active player automatically, preferring your favorites (Spotify by default)
- Players you don't want can be turned off in the settings and are then ignored
- Switch between several active players with a button next to the title; it shows which of them
  is shown, e.g. 2/3. The player that played last is always number 1, the order of the others can
  be changed by drag and drop in the settings
- Shows up to five extra buttons of the player next to the title, e.g. "Add to Liked Songs" in
  Spotify, chosen per player in the settings
- Keeps showing the last track after the player has closed – tap play to resume
- Shows a spinner on the play button while the player is starting
- Previous and next start playback too when nothing is playing, with the same retries as play
- Opens the player if playback still hasn't started a few seconds after a tap on play, previous or
  next (2–10 seconds or off, adjustable in the settings)
- Keeps the last title while the player briefly sends no track information, e.g. when switching
  songs
- Shows the playback progress as a subtle fill behind the widget, with an adjustable update
  interval (1–10 seconds or off)
- Takes its background color from the album cover, or follows your system colors (Material You)
- Optional listening statistics per day, week, month and year as bar charts in the colors of the
  players, with the most played artists and titles of your favorites. Off by default, kept for as
  long as you choose (1 month to forever) and only on your device, unless you include them in the
  Android backup
- No network access, no tracking – nothing leaves your device

## Sizes

The widget can be resized freely and picks the layout that fits:

| Size                | Layout                                         |
|---------------------|------------------------------------------------|
| 4x1 (default), 4x2  | Cover, title, artist and controls              |
| 2x3, 3x3 and larger | Cover on top, below it title, artist, controls |
| 2x2                 | Title, artist and controls                     |
| 1x2                 | Title, artist and play/pause                   |
| 2x1                 | Controls only                                  |
| 1x1                 | Play/pause only                                |

The exact switch points depend on the cell size of your launcher.

## Installation

1. Download the latest APK from [Releases](https://github.com/Andrew4224/android-media-widget/releases) and install it.
2. Open **Media Widget** and grant notification access. Android only shares which media is playing with apps that have it – notifications themselves are never read, stored or sent anywhere.
3. Add the widget to your home screen.

> [!NOTE]
> On Android 13 and later, the access may be blocked as a "restricted setting" because the app was
> not installed from an app store. In that case, open the app info of **Media Widget**, tap the
> three-dot menu in the top right corner, choose **Allow restricted settings** and grant
> notification access again.

## Troubleshooting

**The widget sometimes stops updating.** Android may be restricting the app in the background. Open
the app info of **Media Widget**, go to **App battery usage** and choose **Unrestricted**. The exact
names can differ depending on your device.

## Known limitations

- Some launchers don't allow widgets to be resized to a single row.
- No seeking. The progress fill moves in steps at the chosen interval while the screen is on and
  unlocked, not continuously.
- Short intervals cost battery: each refresh takes about 0.15 s of CPU time, which adds about 16 %
  load on one CPU core at 1 s and about 3 % at 5 s (measured on a test device).
- If one of your favorite players has a media session, it is always shown, even if another player
  is active, unless you pick another one with the switch button.
- Android sends play to the player that was active last. If that is a turned-off player, the
  widget shows an open symbol instead, and play (or previous and next while nothing plays) opens
  the shown player before playback starts.
- When the player has closed, play resumes the last active player on the device, which may not be
  the one shown.
- Depending on your device and launcher, Android may block opening the player when playback
  doesn't start, because the app is in the background by then.
- Statistics only count while the app has notification access. If Android stops the app in the
  background, the rest of the song playing at that moment can be missing.
- If the player sends no title for longer, the last title is first faded and then replaced by
  "Unknown title". Content that never has a title, such as some ads or radio streams, briefly
  shows the previous title.

## Building

Requires JDK 17 or newer and the Android SDK.

```sh
./gradlew assembleDebug
```

## License

[Apache License 2.0](LICENSE)
