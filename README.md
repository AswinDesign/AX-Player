# AX Player

A fast, privacy-friendly Android video player built on libmpv, with one thing most
players still make you use a browser for: **online subtitle search inside the player**.

Made by [AswinDesign](https://github.com/AswinDesign).

## Features

- Hardware and software video decoding through libmpv, with decoders, zoom, aspect
  ratios, frame navigation and playback speed controls
- **Online subtitle search**: while a video plays, search for a title, pick the movie
  or episode, filter by language and download a subtitle without leaving the player
- Automatic subtitle matching by file name, plus ASS/SSA styling, delay and font options
- **Subtitle timing fit**: when a subtitle file is written for a different frame rate
  than the video, the timing is corrected on load so the text does not drift behind
  the picture (drift is what makes subtitles look out of sync at 2x speed)
- Gesture controls, custom control layouts, PiP, sleep timer, playlists
- Network streaming (HTTP, SMB and more), folder library, playback history
- **Continue watching** and **Telegram downloads** in the home screen's + menu
- **Intro/outro skip**: mark a segment once per file and playback jumps over it
- **Per-folder playback memory**: speed and subtitle delay remembered per folder
- **Storage & cleanup**: sizes and one-tap clearing for subtitle downloads, caches,
  folder memory and watch history
- **Subtitle customization in Settings**: font, size, scale, alignment, bold/italic,
  text/border/background colors, border style, shadow, position and ASS override, with a
  live preview - no need to start a video first
- Subtitle preferences: preferred languages, hearing-impaired filter, provider info

## Online subtitles

Titles are looked up through Stremio's Cinemeta catalog and subtitle releases are
listed and downloaded from the public OpenSubtitles v3 addon. Both are key-less
HTTPS/JSON endpoints, so the feature needs no account, API key or browser.

Settings > Online subtitles lets you:

- turn online search on or off
- choose the preferred languages offered first in the player sheet
- include or hide hearing-impaired (SDH/HI) releases

## Building

Requirements: JDK 17, Android SDK with platform 37, and the Gradle wrapper.

    ./gradlew :app:assemblePlaystoreRelease

Sign the resulting APK with your own key before installing.

## License

Apache License 2.0 - see [LICENSE](LICENSE).

AX Player is a rebranded fork of the open source mpvEx player
(https://github.com/marlboro-advance/mpvEx), which in turn builds on mpv-android and
libmpv. The upstream license and the licenses of all bundled libraries apply, and the
in-app library list credits them.
