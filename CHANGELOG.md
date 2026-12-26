# Changelog

All notable changes to this project are documented in this file.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses [Semantic Versioning](https://semver.org/).

## [Unreleased]

### Added
- Cover with another sound, in the song menu: rebuilds the melody of a song with a sound you pick.

### Changed
- Home opens at once with the last page it showed and updates in the background; the mascot loading screen no longer sits under the recently played songs.

### Fixed
- Views and likes disappeared when YouTube refused requests or the app was opened again: the last numbers are now kept on the phone.
- Cancelling the Jukebox while it was preparing a song did not stop the work, which could bring the progress back.

## [0.16.0] - 2026-12-25

### Added
- A new version opens a prompt with Download and install or Later.
- Japanese song names are shown in romaji, with the original under it in the player. There is a switch in the lyrics and romaji settings.

### Changed
- The mascot's eyes no longer have a glint.
- The app looks for a new version every time it comes to the screen (at most once every 5 minutes), instead of only on a cold start at most every 6 hours.
- A paused player can be swiped out of the notifications after a few seconds, instead of after 10 minutes.
- Discover, Lesser known: the list is built in seconds instead of 20 to 45, with one request per artist instead of one per song, and songs appear as each artist is checked.
- When YouTube refuses view requests as automated traffic, Kiri stops asking for five minutes.

### Fixed
- Discover, up to 100 thousand views: it found almost nothing. An artist now counts as small up to 1 million views, and songs also come from their albums and singles.
- The straight mini player floated above the bottom edge on screens without the navigation bar.
- The player cover could overlap the song title and the header, most visibly with the round shape.
- Lyrics disappeared when the same song was played again.
- Lyrics were not found for video titles with tags, quotes or the artist name in them.
- NetEase and KuGou could show the lyrics of another song with a similar length.

### Removed
- The temporary meme mode.

## [0.15.0] - 2026-12-24

### Added
- English and Spanish, chosen in Settings (or following the phone). Lyrics translation, YouTube Music pages and the widget follow it.
- Artist page: Play and Shuffle buttons.
- Player: four button styles and five progress line styles.
- A color of your own, picked with sliders or a hex code.
- A High contrast switch.
- The mascot is animated on loading, search, error, offline, empty and up-to-date screens.
- A temporary meme mode that swaps every cover for a photo of Manoel Gomes.
- A notice says why a song could not be played.
- Discover: pills set how little known the artists are (up to 100 thousand, 1, 5 or 20 million views per song), and a filters panel picks which favorite artists the list is based on.

### Fixed
- Text at the top of the player and on already sung lyric lines could be hard to read with some cover colors.
- Home, Explore, Library, artist and history screens: scrolled text passed under the status bar clock.
- New songs could all be skipped until the app was force stopped. It now renews its connection to YouTube by itself when a song fails.
- Playlists and Discover: scrolled text passed under the status bar clock.
- Discover, lesser-known artists: it brought popular songs. An artist now only enters if none of their top songs passes 5 million views.
- Discover, new artists and surprise: it used every artist found instead of the intended few, so the list was too long and tilted to them.

## [0.14.0] - 2026-12-24

### Added
- Queue: swipe a song to the right, or use "Adicionar ao fim da fila" in the song menu.
- App icon shortcuts: search and play liked songs.
- Player: the menu (three dots) turns the canvas on and off.
- Downloads: an option, off by default, downloads your liked songs by itself on Wi-Fi.

### Changed
- Explore: mood and genre cards are tinted with their color instead of having a colored strip on the left.
- Canvas starts off, also for who had it on in 0.13.0.

### Fixed
- Likes made without an account were lost when the app closed. They are now kept on the phone.
- Widget: one added while a song was loaded showed the app mascot instead of the cover.
- Settings pages and Statistics: scrolled text passed under the status bar clock.

## [0.13.0] - 2026-12-23

### Added
- Canvas: 7 seconds of the official video loop without sound behind the player, for songs that have a video. Can be turned off in Appearance. Not shown in the notification or on the lock screen, where Android only takes a still image.
- Player: the music video can be watched full screen, in landscape for wide videos, with play/pause and a seek bar on tap.
- Views and likes, as an eye and a heart with a short number, in search, playlists, library, history, statistics, Home cards and the queue.
- A notice confirms each like and unlike.
- Appearance: round cover shape.
- Widget: like button, and layouts for one row and for a small square.

### Changed
- Sleep timer: a ruler to drag from 1 minute to 3 hours, with the common times catching the thumb, instead of fixed buttons.
- Widget redrawn with colors taken from the cover.
- Player: the "Ver o clipe" (watch the video) button is gone. Tapping the cover flips it over and looks for the video.
- Equalizer: the switch is now labelled "Usar equalizador" (use equalizer) instead of just "Ligado" (on).

### Removed
- Updates: the field for a GitHub token. The repository is public. A token saved before is deleted.

### Fixed
- Retrospective: dark text on a dark background (and light on light) on the pages before the summary.
- Appearance: the square cover shape looked round.
- Lyrics: romaji from NetEase or KuGou split into syllables ("a i shi te ru") is joined into words.
- Player: flipping the cover right after reopening the app did nothing because the restored queue was not loaded yet.

## [0.12.0] - 2026-12-21

### Added
- Player: music video in place of the cover. Tap the cover or the "Ver o clipe" (watch the video) button to see the official video of the song and tap the video to go back. Kiri finds it on YouTube Music only when title, artist and length match, and says so when there is no video. The sound switches to the video's own so picture and sound stay together. 720p on Wi-Fi, 360p on mobile data. YouTube sometimes demands that the phone prove itself in the middle of the video: Kiri asks for a new video session up to 6 times, then goes back to the cover and keeps the music (it stopped the video in 3 of 7 emulator runs; the retry was never seen working). Not tested on a real phone, on mobile data, with screen rotation or in long sessions.
- Player: views and likes under the artist name, in small muted text, to tell at a glance how popular a song is. They come from the public YouTube page of the video, one anonymous request per song with only the video ID, and the line stays empty if the request fails or the format changes. Not shown for the Forever Jukebox.

### Fixed
- Forever Jukebox: jumps joined parts that did not belong together and came every 2 or 3 seconds. A jump now needs the 16 beats around it to match on both sides of the seam (it used to compare only the beat before and after), must be at least 16 beats long and as close as neighboring beats are, and at least 8 beats play between jumps (4 with Many jumps, 16 with Few). The song has a way back from its last good jump, instead of a blind return to the start, and the tail after it does not play. Jump destinations now favor closer matches. Measured on 8 songs on a computer, the match around the jumps went from 0.57 to 0.68 and the jumps from one every 2.5 seconds to one every 12. Not listened to, and not run on a phone.
- Stutter when the song changes: the app-wide color change recolored everything on screen on every frame for 600 ms, and ran twice because the theme first fell back to the fixed color. The theme now keeps the previous colors until the new ones are ready, the colors of the next two songs are worked out ahead, and the change happens in four steps. On the emulator, the time spent in slow frames per song change on the home screen dropped by about a third. Lyrics loading and history saving were measured and were not the cause. Not measured on a real phone.
- Player: the wavy progress bar redrew the whole window 60 times a second, even with the music paused. It now runs at 20 frames per second and only while the music plays. On the emulator the player went from about 200 slow frames per 8 seconds to none. The rotating cover of the pill mini player got the same treatment.
- Retrospective: the selected period button (Year, Month, All) had a label almost the same color as the button in the light theme. The label now takes the page color and the contrast is at least 4.5:1 in both themes.

### Changed
- The background shapes of the Retrospective turn in 20 steps per second instead of 60 frames per second (they move 9 degrees per second).

### Removed
- The Shazam "Listen to the music" mode of the microphone. Only the lyrics voice search stays. No service I could test recognizes a hummed melody without a paid key.

## [0.11.0] - 2026-12-21

### Added
- Forever Jukebox: the song menu plays a song without an end by jumping between beats that sound alike, with a circle of beat tiles that grow as they replay and take their color from the timbre. Tap a beat to go there; hold or drag to see where it can jump. Analysis runs on the phone.
- Home screen widget with the cover, title, artist and playback buttons, in light and dark.
- Android Auto and car controls: Kiri can be browsed by the car screen and the Assistant (Recently played, Liked songs, Playlists and Downloads) and plays from there.
- Remove one or several songs from a YouTube Music playlist you own, after a confirmation. Not tested against a real account.
- QR code to share a playlist, album or app playlist from its header. Kiri opens the shared link too.
- Crossfade between songs, from 2 to 12 seconds, off by default.
- Download on Wi-Fi only and Hide explicit songs in Settings, both off by default.
- Settings > Retrospective opens the recap at any time.
- Discover: a screen with modes (Surprise me, Similar songs, New artists, Lesser known, Rediscover), a random mood and a Sort and play button, all built from your history and likes.
- The artist name in the player and on the lyrics screen opens the artist's page. A song with several artists asks which one.
- Playlists can be created on YouTube Music as well as in the app, and your own YouTube Music playlists can take songs, be renamed and be deleted from Kiri. Not tested against a real account.
- Settings > Account and sync: what came from the account, a refresh button, where new playlists are created, and Sign out behind a confirmation.
- Swipe the mini player down to close it and clear the queue.

### Changed
- Discover is only in Explore, no longer a card on Home.
- The Retrospective card on Home shows only in the last 10 days of the month and during December.
- Recent searches show only when the search field is focused.
- The Kiri logo in the header and the app icon are 25% smaller.
- Song recognition listens up to 20 seconds, asks again at several points, resends refused requests, pauses the app's music while listening and explains why nothing was found.
- Settings > Playback and audio groups what happens when the queue ends in one place, and every switch has a short explanation. Pausing the history says what stops learning.

### Fixed
- Opening Settings > Accounts and sync no longer shows the sign-out prompt straight away.

## [0.10.0] - 2026-12-21

### Added
- Song recognition: the microphone in Explore can listen to the music playing nearby and name it through Shazam. Only an audio fingerprint is sent, never the recording. The fingerprint code is a Kotlin port of SongRec (GPL-3.0), and Shazam's endpoint is unofficial.
- Search closer to YouTube Music: a best result card, then songs, videos, albums, featured playlists, artists and community playlists with See all links, plus podcast and episode filters. Podcasts open as episode lists and episodes play.
- Swipe up on the mini player to open the player.
- Faithful color style, the new default: the cover's own color with backgrounds and cards in the same tone, and an accent taken from a second hue of the cover.
- Queue sections (playing now, already played, next, automatic) and a loading line while Kiri completes the queue.

### Changed
- Lyrics glide continuously to the current line instead of jumping. The lyrics screen has a Song | Lyrics switch and no mini player over it.
- The header icon is the cloud mascot alone, with a darker outline that works on light and dark themes.
- Dialogs rise and grow, notices slide in from the top, and list items move to their new place, all without fading.
- The color style choice is stored under a new key, so everyone starts on Faithful and can pick another style.
- The GitHub token in Settings > Updates is optional: it is only needed while the repository is private.

### Fixed
- Settings scrolls to the end, with nothing in front of the last item.
- Queue: the player is the single source of truth. Shuffle reorders what comes next for real and turning it off restores the order. Adding, removing, moving and mode changes no longer drop or repeat songs, and slow background fetches no longer change a queue that was replaced meanwhile.
- After repeated failures opening audio, Kiri starts a fresh extractor instead of skipping the rest of the queue. The failing state was seen once in testing and not reproduced on demand, so this fix is unconfirmed.
- Romaji reads 一人 as hitori and 二人 as futari.

## [0.9.0] - 2026-12-21

### Added
- In-app updates: Settings > Updates finds the latest GitHub release, downloads the APK and opens Android's installer. The APK is checked (size, SHA-256, package, signing key) before install. A private repository works through a read-only token kept encrypted on the device and left out of backups.
- Automatic check when the app opens, at most every 6 hours, with a dot on the Settings tab and a card in Settings when a version is waiting. It can be turned off.

### Removed
- Spotify playlist import and Spotify links. Kiri now focuses on YouTube Music. Playlists imported earlier stay in the app as app playlists.

## [0.8.0] - 2026-12-21

### Added
- Voice search: the microphone in Explore turns sung or spoken words into a search.
- Queue modes (default, discover, same artist, favorites), switchable from the queue and set as a default in Settings.
- Swipe up on the player to open the queue, following the finger; swipe down to close the player.
- Library shows songs as a grid of covers or a list, with a toggle.
- Settings is now in the navigation bar.
- Options sheet in the lyrics screen: large text choice, translation, text size, timing and source.
- Animations: sideways tab transitions, spring mini player and selection bar, cover and title sliding on song change, press feedback on cards, bouncing like button.

### Changed
- Library uses two columns on every phone.
- Lyrics: the sung line is highlighted as a whole, with no per-word coloring. Romaji and original text choices appear only for Japanese lyrics, and Chinese lyrics no longer get Japanese readings.
- Transitions between screens no longer fade.
- A fresh install starts empty, with no sample playlists, songs or likes.
- Playback buttons shrink on narrow screens to fit.

### Fixed
- Text in Home cards no longer gets cut by the rounded corners.
- Lyrics of a restored queue are requested when the app opens.
- The debug build installs next to the release one, with its own data.

## [0.7.0] - 2026-12-19

### Added
- Retrospective for any year or month that has history, compared with the previous period.
- Month-by-month and day-by-day charts, and the new artists you discovered.
- Retrospective pages advance like stories: tap the sides, hold to pause, with animated text, counting numbers and growing bars.
- Graphic equalizer: drag the points of the curve, with the dB shown while dragging.
- Share up to four lyric lines as an image card in three colors.

### Fixed
- The retrospective card on Home no longer leaves empty space.

## [0.6.0] - 2026-12-19

### Added
- Search filters: everything, songs, videos, artists, albums and playlists, with more results as you scroll.
- Search suggestions from YouTube Music while you type.
- Real moods and genres from YouTube Music in Explore, each with its own page.
- Four mini player styles (card, bar, pill and expressive) with live previews in Appearance.
- Retrospective: minutes, top artists and songs, listening time and profile, and a summary card to share as an image.
- Compare with friends using a code: match score, shared artists and songs, and a mix of both.

### Changed
- Long song titles scroll in the player and the mini player instead of being cut.
- More space between the equalizer presets and the speed options.
- Shorter texts across settings, with help text removed where it was not needed.

## [0.5.0] - 2026-12-19

### Added
- Songs you play are kept on the phone, so playing them again uses no data and full songs play offline. The limit is set in Storage.
- Endless radio and skipping songs that fail to load.
- Equalizer with presets, bands and bass boost; playback speed and pitch.
- Queue: drag to reorder, swipe to remove and save as a playlist.
- Sleep timer at the end of the song, more durations and a fade out in the last minute.
- Listening history by day and statistics with top songs, artists, time and hour.
- Backup and restore to a file.
- Storage and History and privacy screens.
- YouTube, YouTube Music and Spotify links open in Kiri, also when shared.
- Like button in the notification.
- Search and sort inside playlists.
- Swipe the mini player to change song.
- Option to stop playback when the app is closed from recents.

### Changed
- Song titles in the queue, history and lists wrap instead of being cut.

## [0.4.0] - 2026-12-19

### Added
- Select several songs and add them to a playlist, play them next, download or remove them together.
- Add songs screen for app playlists, with search and your recent, liked, downloaded and local songs.
- Rename app playlists.
- Remove songs from the queue and clear the songs after the current one.
- Playback and audio settings: quality, even volume, skip silence and resume where you stopped.
- The queue and position come back when the app reopens.
- Recently played row on Home and recent searches in Explore.
- Lyrics are kept on the phone and open offline.
- Song menu: open the artist and share the song link.

### Changed
- Home header shows the Kiri logo and name, with smaller search and account buttons, and no greeting.
- List covers load at their shown size, and startup does less work.

### Fixed
- Interrupted downloads no longer leave empty files that fail to play; they are removed on start.

## [0.3.1] - 2026-12-12

### Fixed
- Signing in to YouTube Music now finishes: the account request failed because the HTTP client had no JSON converter.
- YouTube Music titles and sections come in Portuguese, matching the app.
- Empty Albums and Artists tabs explain what to do when an account is connected.

## [0.3.0] - 2026-12-12

### Added
- Lyrics from NetEase Cloud Music and KuGou, searched together with LrcLib and YouTube Music, with a source switcher on the lyrics screen.
- Automatic romaji for Japanese lyrics with Kuromoji, borrowing the source's own romaji when the reading is unsure.
- Translation of lyrics into Portuguese.
- Lyrics and romaji settings: preferred source, romaji origin and translation.
- Home with YouTube Music sections and mood chips.
- Album, artist and playlist screens, and song radio from search results.
- Saved albums and followed artists in the Library; likes sync with YouTube Music.
- Downloads for songs, playlists and albums, played offline, with a Downloads tab.
- On this device tab that plays the phone's music files.
- Playlists made in the app, and import of public Spotify playlists and albums.
- Song menu on long press and in the player: play next, radio, add to playlist, download.

### Changed
- Release builds are signed with the project's own key. A 0.2.0 install, signed with the debug key, has to be uninstalled before installing 0.3.0.

## [0.2.0] - 2026-12-12

### Added
- YouTube Music sign-in with Google's page inside the app; the session cookie is stored encrypted.
- Library shows liked songs and saved playlists from YouTube Music, with a playlist screen that plays in order or shuffled.
- Real playback with Media3: background audio, media notification and lock screen controls.
- Explore searches YouTube Music.
- Synced lyrics from LrcLib, with YouTube Music as a fallback.
- Account card and sign-out in Settings.

### Changed
- Japanese lyrics wrap by phrase instead of by character.

## [0.1.0] - 2026-12-12

### Added
- Material 3 Expressive theme with colors taken from the playing song's cover, or a fixed color (blue by default).
- Appearance settings: adaptive color, fixed color, intensity, theme, pure black and cover shape.
- Home, Explore and Library screens with sample songs, mixes, radios and playlists.
- Mini player above the navigation bar, and a side rail on wide screens.
- Player with shaped cover, wavy progress bar, like, shuffle, repeat, queue and sleep timer.
- Synced lyrics with romaji, kana and translation, tap to seek, text size and timing offset.
- App icon with the Kiri mascot.
