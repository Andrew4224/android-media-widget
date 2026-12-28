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

### Widget

- Cover art, title, artist and playback controls in a single row
- Long titles scroll so you can read them completely
- Adapts its layout to the widget size, from 4x1 down to 1x1
- Opens the player with a tap on the cover or title
- Picks the active player automatically, preferring your favorites (Spotify by default)
- Switch between several active players with a button next to the title; it shows which of them
  is shown, e.g. 2/3
- Shows up to five extra buttons of the player next to the title, e.g. "Add to Liked Songs" in
  Spotify
- Keeps showing the last track after the player has closed – tap play to resume
- Shows a spinner on the play button while the player is starting; previous and next start
  playback too when nothing is playing
- Opens the player if playback still hasn't started a few seconds after a tap (2–10 seconds or off)
- Keeps the last title while the player briefly sends no track information, e.g. when switching
  songs
- Shows the playback progress as a subtle fill behind the widget (every 1–10 seconds or off)
- Takes its background color from the album cover, your system colors (Material You) or a color
  of your choice, with adjustable opacity, corner radius and text size – a live preview in the app
  shows the result right away

### App

- **Home:** what's playing right now with a large cover in its colors and playback controls,
  today's listening time in a ring compared to your usual day, this week at a glance, your streak
  of days with music, the hour you listen most, recently played titles (a tap copies them) and
  your players for a quick start. If the widget isn't on your home screen yet, it can be added
  from here on most launchers
- **Players:** turn players off, pick favorites, order them by drag and drop for the switch
  button, choose their extra buttons and forget players you no longer use
- **Statistics:** listening time per day, week, month and year with the trend against the period
  before, averages, active days and a bar chart in the colors of the players; tap a bar for its
  details. Also when you listen during the day and the week, and the most played and new artists
  and titles, with full lists including a podium and a search
- **Settings:** appearance of the widget, timing of the play button, notification access and
  battery optimization

### Privacy

- Statistics are off by default. Titles and artists are only kept for your favorites, for as long
  as you choose (1 month to forever)
- They can be exported as CSV or JSON to a file of your choice and imported again, e.g. on a new
  phone, and are only part of the Android backup if you turn that on
- No network access, no tracking – nothing leaves your device

## Sizes

The widget can be resized freely and picks the layout that fits:

| Size                     | Layout                                                 |
|--------------------------|--------------------------------------------------------|
| 4x1 (default), 3x1, 4x2  | Cover, title, artist and controls                      |
| Very flat 3x1 or 4x1     | Cover, title and controls in one row                   |
| 2x2, 2x3, 3x3 and larger | Cover on top, below it title, artist and controls      |
| 2x1                      | Title, artist and controls, or only controls when flat |
| 1x2                      | Title, artist and play/pause                           |
| 1x1                      | Play/pause only                                        |

The exact switch points depend on the cell size of your launcher.

## Installation

1. Download the latest APK from [Releases](https://github.com/Andrew4224/android-media-widget/releases) and install it.
2. Open **Media Widget** and grant notification access. Android only shares which media is playing with apps that have it – notifications themselves are never read, stored or sent anywhere.
3. Add the widget to your home screen, either with **Add to home screen** on the Home tab or from
   your launcher's widget list.

> [!NOTE]
> On Android 13 and later, the access may be blocked as a "restricted setting" because the app was
> not installed from an app store. In that case, open the app info of **Media Widget**, tap the
> three-dot menu in the top right corner, choose **Allow restricted settings** and grant
> notification access again.

## Troubleshooting

**The widget sometimes stops updating.** Android may be restricting the app in the background. In
**Media Widget**, open **Settings** → **Battery optimization**, go to **App battery usage** and
choose
**Unrestricted**. The exact names can differ depending on your device.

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
