<p align="center"><img src="docs/logo.png" width="128" alt="Kiri Music logo: a smiling cloud wearing headphones"></p>

<h1 align="center">Kiri Music</h1>

<p align="center">A Material 3 Expressive music player for Android, made for listening to Japanese music with romaji lyrics.</p>

> **Status: preview.** Plays YouTube Music, downloaded songs and files on the phone, with synced lyrics, automatic romaji and translation. The interface is in Portuguese, English and Spanish (Settings > Language).

## Screenshots

| Home | Player | Lyrics |
| --- | --- | --- |
| <img src="docs/capturas/inicio.png" width="240"> | <img src="docs/capturas/player.png" width="240"> | <img src="docs/capturas/letras.png" width="240"> |

| Library | Explore | Queue |
| --- | --- | --- |
| <img src="docs/capturas/biblioteca.png" width="240"> | <img src="docs/capturas/explorar.png" width="240"> | <img src="docs/capturas/fila.png" width="240"> |

| Appearance | Song menu | Settings |
| --- | --- | --- |
| <img src="docs/capturas/aparencia.png" width="240"> | <img src="docs/capturas/menu.png" width="240"> | <img src="docs/capturas/ajustes.png" width="240"> |

| Forever Jukebox | Playlist QR code | Widget |
| --- | --- | --- |
| <img src="docs/capturas/jukebox.png" width="240"> | <img src="docs/capturas/qr.png" width="240"> | <img src="docs/capturas/widget.png" width="240"> |

## Features

### YouTube Music
- Sign in with your Google account on Google's own page inside the app. Kiri never sees your password; it keeps only the session cookie, encrypted with a key from the Android Keystore.
- Home has the Kiri logo and name at the top, with small search and account buttons. It shows YouTube Music's own sections and mood chips, with the first album row as a carousel, and a Recently played row.
- Explore searches YouTube Music the way its own app does. All opens with a best result card (an artist, album or song) and a few of its songs, then songs, videos, albums, featured playlists, artists and community playlists, each with a See all link. Filters narrow it to one kind, podcasts and episodes included, and each filtered list loads more results as you scroll. Suggestions appear while you type, and the last ten searches show up only when you tap the search field, to repeat or delete.
- Podcasts open as a list of episodes, and an episode plays like a song.
- Without a search, Explore shows YouTube Music's moods and genres, each opening a page with its playlists, songs and artists.
- Albums, artists and playlists open in their own screens. An artist page has Play and Shuffle buttons for their song list.
- Tapping a search result starts that song's radio, so the queue keeps going with similar songs.
- Library shows your liked songs, playlists, saved albums and followed artists. Liking a song in Kiri also likes it on YouTube Music, and a short notice confirms each like and unlike. Without an account, likes are kept on the phone (and in the backup) and show in Library > Liked.
- Settings > Account and sync is its own screen: who is signed in, how many liked songs, playlists, albums and artists came from the account, a button to refresh them, where new playlists are created, and Sign out last, behind a confirmation. Signed out, it explains what signing in brings.
- Songs stream through [InnerTubeX](https://github.com/MetrolistGroup/innertubex), the same InnerTube client used by Muzza and Metrolist.

### Downloads and local files
- Download a song, or a whole playlist or album, to listen without internet. Downloads keep their cover and show in Library > Downloads with the space they use.
- Liked songs can download by themselves (Settings > Storage, off by default): one at a time, only on a network without data charges and while Kiri is running, whether the likes come from your account or only from the phone. A download you delete is not fetched again. Unliking a song keeps its download. Tested on the emulator with a stand-in list, not with a real account.
- A download is saved only after its size is checked, and broken or leftover files are cleaned when the app starts.
- Library > On this device plays the music files already on the phone, after you allow access.

### Playlists
- Add to the queue by swiping a song row to the right, or with Add to end of queue in the song menu: it goes after the songs you picked and before the ones Kiri adds on its own. Play next stays for the very next spot.
- Hold the app icon for two shortcuts: Search and Play liked songs.
- Create playlists inside the app and add any song to them: YouTube Music, downloaded or local.
- Signed in, the new playlist dialog asks where to create it: only in the app, or on YouTube Music as well. The choice you make becomes the default for next time and can also be set in Settings > Account and sync. Playlists created on YouTube Music take songs from the song menu, can be renamed and deleted from Kiri, and show up on the YouTube Music site. Not tested against a real account: only the dialog and the app-only path were run.
- Songs can be removed from a YouTube Music playlist you own, one at a time from the song menu or several at once from the selection bar. A confirmation says that the playlist changes on YouTube Music, on all your devices, while the songs stay on YouTube Music. Only the confirmation and the failure message (no account, so YouTube Music refused) were run; a successful removal on a real account was not.
- Share a playlist as a QR code: the QR button in a playlist's header opens a code with a short explanation and the playlist's name. A YouTube Music playlist or an album uses its YouTube Music link. An app playlist uses a YouTube link with its first 40 songs (more would not fit in a code), without songs that only exist on the phone, and Kiri opens that link too, as a shared playlist. Read back with a QR reader on a computer; not read with another phone's camera.
- Search inside a playlist and sort it by title, artist or length.
- Hold a song anywhere, or use the menu in the player, to play it next, start its radio, add it to a playlist, open its artist, share its link, download it or remove it.
- Select several songs at once: choose Select from the song menu or the playlist header, then add them to a playlist, play them next, download them or remove them together. Select all is one tap.
- App playlists have an Add songs screen that searches YouTube Music and lists your recently played, liked, downloaded and local songs, hiding the ones already in the playlist.
- Rename app playlists.

### Playback
- Plays in the background with Media3, with a media notification and lock screen, headset and Bluetooth controls. A few seconds after you pause, the service leaves the foreground, so the notification can be swiped away (checked on the Android 13 and 15 emulators, not on a phone).
- Audio is fetched in bounded byte ranges so streams do not stall.
- Settings > Playback and audio: high quality or data saver, even volume between songs (from YouTube's loudness data), skip silence, and resume where you stopped.
- The queue and position are saved, so reopening the app brings back the same song at the same second.
- Endless radio: when a queue is about to end, similar songs are added so the music does not stop. When a song fails to load, the app renews its connection to YouTube and tries again; if it still fails, the song is skipped with a notice that says why.
- Songs you play are kept on the phone (up to a limit you choose, 1 GB by default). Playing them again uses no data, and a fully kept song plays offline.
- Playback speed (0.5x to 2x) and pitch in semitones.
- Equalizer with presets (flat, bass, treble, vocal, pop, rock, electronic, acoustic, night) and bass boost, applied only to Kiri. The bands are a curve with a point per band: drag a point up or down, and a label shows the dB. Points snap to zero, the curve animates between presets, and a fine-tune list with sliders is one tap away. The system equalizer can also be opened.
- The notification has a like button next to the playback controls.
- Optional: stop playback when Kiri is swiped away from recent apps.
- Crossfade, off until you turn it on in Settings > Playback and audio: the next song fades in while the current one ends, from 2 to 12 seconds (5 by default). It uses two players: speed and pitch carry over to the new one, but the equalizer only applies to it once the fade is over. Skipping, seeking or editing the queue before the fade cancels it. Tested on the emulator by log and screen only: the sound itself and real audio focus were not listened to.
- Download on Wi-Fi only, off until you turn it on: on mobile data or a metered network a download does not start, and Kiri says why. Tested with mobile data on the emulator; a download that does go through on Wi-Fi with the switch on was not run.
- Hide explicit songs, off until you turn it on in Settings > Playback and audio. It hides them from YouTube Music search, Home, radios, albums and playlists. What you already saved, downloaded or queued stays. Tested on search only.

### Open with Kiri
- YouTube Music and YouTube links (songs, playlists, albums and channels) open in Kiri, also when shared from another app. A song link starts its radio.

### Adaptive color
- The whole app takes its colors from the cover of the song that is playing, and changes in a few quick steps when the song changes. The main color and an accent of another hue come from the cover itself; backgrounds, cards and buttons share its tone. The colors of the next two songs in the queue are worked out ahead, and the app keeps the current colors until the new ones are ready.
- Turn it off to use a fixed color instead: blue (default), peach, green or amber, or any color you pick with hue, saturation and brightness sliders or a hex code.
- A High contrast switch makes text and buttons stand out more. The top of the player never tints so strongly that its text drops below 4.5:1, and a unit test checks text and background pairs across many colors.
- Four styles: Faithful (the cover's own color with matching backgrounds, the default), Soft, Vibrant and Expressive. Light, dark or system theme, and a pure black mode.

### Lyrics
- Synced lyrics from four sources, searched at the same time: [LrcLib](https://lrclib.net), NetEase Cloud Music, KuGou and YouTube Music. Kiri picks one automatically, and you can switch source from the lyrics screen or set a preferred one in Settings. If the preferred source has nothing, another one is used.
- Video titles are cleaned before searching (tags such as "Official Video", "Artist - Song" and Japanese 「quotes」), and if no source finds anything Kiri tries other readings of the title. A result is only accepted when its title or artist matches, not just its length.
- Automatic romaji for Japanese lyrics, made on the phone with the Kuromoji dictionary (Hepburn, with particles read as wa, e and o). NetEase and KuGou often ship their own romaji; Kiri uses it when its own reading is unsure, or always if you choose so. When that romaji comes one syllable at a time ("a i shi te ru"), Kiri joins the syllables back into words using its own reading of the line.
- Optional translation under each line, into the app language (Portuguese, English or Spanish).
- Romaji and the original text appear only for Japanese lyrics (detected from the kana in the lines; lyrics with only kanji are treated as Chinese and get no romaji). Other songs show just the lyrics.
- Japanese song names are written in romaji too: in lists, the player (with the original underneath), the mini player and Android's media controls. A name that already carries its reading ("熱帯ロマンス - Nettai Romance") or its English form ("ファンキースパイス - FUNKY SPICE") keeps only that, and artist names stay as they are. Names with only kanji are converted unless they use characters found only in Chinese, so a Chinese name in traditional characters may get a Japanese reading, and unusual readings in titles can come out wrong. It is a switch in Settings > Lyrics and romaji, on by default.
- Large romaji with the kana above it, or large original text with romaji below. Japanese lines wrap by phrase, so words are not split.
- The line being sung grows and brightens, and the list glides to it continuously instead of jumping. Scrolling by hand pauses the glide for a few seconds. There is no per-word coloring, because the timing is per line.
- A Song | Lyrics switch on top goes back to the player in one tap, and the mini player stays out of the way of the lyrics.
- Tap a line to jump to it. One options sheet (the sliders icon) holds the large text choice, translation, text size, timing in 0.1 s steps and the lyrics source.
- Hold a line to pick up to four lines and share them as an image card with the cover, the lyrics (with romaji or kana) and a choice of three colors.
- Lyrics found once are kept on the phone (up to 400 songs), so they open at once and work offline. Settings shows the space used and clears it.

### Player
- Cover in the shape you pick (cookie, arch, square or circle), a progress line you can drag (wave, straight, thin, thick or bars), like button, shuffle and repeat. The play buttons come in four styles (joined, circles, simple and large), picked in Appearance with a live preview.
- Swipe up anywhere on the player and the queue slides up following your finger (it also opens from the Queue button). Swipe down to close the player, which follows the finger too.
- The five playback buttons shrink together on narrow screens, so shuffle and repeat never leave the screen.
- Cover and title slide to the side when the song changes (next from the right, previous from the left); play and pause swap with a spring, and the like button bounces.
- Lyrics, sleep timer and sound settings in bottom sheets.
- Queue: drag a song by its handle to reorder, swipe left to remove, clear everything after the current song, or save the whole queue as a playlist. It shows what is playing, what already played, what is next and the songs Kiri added on its own, marked as automatic. Shuffle reorders what comes next for real, and turning it off brings the original order back.
- Queue modes, as chips on top of the queue: Default (YouTube Music radio), Discover (songs not in your history or likes), Same artist, and Favorites (your likes, shuffled). The mode applies to what Kiri adds on its own; switching replaces only those songs, never the ones you picked. A default mode is also set in Settings > Playback and audio.
- Sleep timer: drag along a ruler to pick from 1 minute to 3 hours, with the common times (1, 5, 15, 30, 45, 60, 90, 120 and 180 minutes) marked and catching the thumb, and see the clock time it will stop at. Or stop at the end of the current song. The volume fades out over the last minute.
- Swipe the mini player sideways to change song, up to open the player, or down to close it: playback stops and the queue is cleared. Long titles scroll slowly in the player and the mini player.
- Views and likes appear as an eye and a heart with a short number ("12 mil") in the player, the queue, search results, playlists, the library, history, statistics and the Home cards. They come from YouTube (an anonymous request with only the video ID, about 330 bytes downloaded, once a day per song, for the songs that show on screen). The last numbers are kept on the phone, so they stay on screen offline or when YouTube refuses; a song never read shows an empty space. If YouTube refuses them as automated traffic, Kiri stops asking for five minutes.
- Music video: tap the cover and it flips over to show the official video, tap the video to flip it back. A button on the video opens it full screen (landscape for wide videos, with play/pause and a seek bar on tap; back leaves). Kiri searches YouTube Music for a video of the same title, artist and length, and refuses live, cover, remix, lyric and audio-only uploads; if there is none it says so. While the video is on, the sound comes from the video too, so picture and sound match (it can have an intro or cut that the album version does not). The video is 720p on Wi-Fi and 360p on mobile data, comes without ads or sign-in, and uses the experimental SABR stream of InnerTubeX, so it may stop working if YouTube changes it. YouTube sometimes asks the phone to prove itself (attestation) in the middle of the video, which Kiri cannot do: it then asks for a new video session up to 6 times and, if that fails, goes back to the cover with a notice and keeps the music. This stopped the video in 3 of 7 runs on the emulator, always in a row within about 10 minutes, and the same video later played for over 2 minutes with no error; the new-session retry was never seen working. It is only for the current song: it closes when the song changes, the player closes or the screen goes off. Tested on the emulator only; not tested on a real phone, on mobile data, with hardware decoding, with a physical screen rotation or in long sessions. Known issue on the emulator: opening the video again for the same song can leave the picture black, for a few seconds or for the whole video, while the sound keeps playing; the cause was not found.
- Canvas: when the song has an official video, 7 seconds of it loop without sound behind the player in place of the cover, with a dark shade under the controls and a slow sideways drift. Songs without a video keep the cover. It is cut from the official video, not Spotify's Canvas. It is off by default and is turned on or off from the player menu (the three dots) or in Appearance. It downloads at 720p (480p on a metered network) and keeps the last 30 clips on the phone (the three checked took 40 to 240 KB each; clips with more movement will take more). The notification and the lock screen keep the still cover: Android's media controls only take an image there. Seen on the emulator only.
- The artist name in the player and on the lyrics screen opens that artist's page with their songs. A song with several artists asks which one; the song menu has the same choice under Open artist.
- The mini player comes in four styles, picked in Appearance with a live preview: card (floating, with a progress ring), bar (edge to edge above the navigation, with a thin progress line), pill (round spinning cover) and expressive (song color, cookie play button and a wavy progress line).

- Home opens with what it showed last time (kept on the phone, per language) and swaps in the new page when it arrives, with a thin bar meanwhile. The mascot loading screen only shows when there is nothing to show. Signing out deletes the saved page.

### Discover
- A Discover screen, opened from the card in Explore, builds a mix from what you listen to. Taste comes from your history (recent plays weigh more, halving every 90 days) and your liked songs, and it needs at least five plays.
- Modes: Surprise me (a blend of the others), Similar songs (radios of the songs you play most, without what you already heard), New artists and Lesser known (artists that fans of your favorites also like, skipping ones you already play; Lesser known only takes small artists and songs under a view limit), and Rediscover (songs you loved and stopped playing). A random mood opens one of YouTube Music's moods or genres, and Sort and play starts a mix at once.
- Filters: on Lesser known, chips set the limit (up to 100 thousand, 1, 5 or 20 million views per song; 5 million to start, remembered). An artist counts as small when no top song passes the limit, or 1 million views if the limit is lower; the songs then come from the top ones and from the rest of their songs, and pages that gather uploads by other people are skipped. The view counts of an artist come from the list with all their songs, in one request per artist (about 80 KB); if that fails, Kiri uses the play counts on the artist page, which add up every version and so make the filter stricter. Songs show up as each artist is checked, with a thin bar under the list while the search goes on. On Lesser known and New artists, the filters panel picks which of your favorite artists the list is based on, until the app closes.
- Tested on the emulator with a made-up history for Surprise me, New artists, Lesser known and Sort and play. Similar songs, Rediscover and the random mood were not run on their own. Only the songs highlighted on the artist page decide whether the artist is small, so the filter is approximate. On the emulator, a 100 thousand search showed its first songs after 3 s and finished 24 songs in 6 s (one run; not timed on a real phone).

### Forever Jukebox
- The song menu has Infinite Jukebox for songs from YouTube Music, downloads and files on the phone. Kiri listens to the whole song on the phone, finds its beats and describes each one by its timbre, loudness and notes. A jump from the end of beat A to the start of beat B is allowed only when the 16 beats before A sound like the 16 before B and the 16 after A sound like the 16 after B (nearer beats count more), so the music still makes sense on both sides of the seam; B must also sit in the same place of the bar and at least 16 beats away, and the match must be as close as two neighboring beats are to each other (80% of their typical distance). Nothing is sent anywhere, and no analysis service is used.
- Then the song plays without an end: after a jump, at least 8 beats play in a row (4 with Many jumps, 16 with Few), then each beat with a jump available has a chance of taking it, which grows while it does not jump. Destinations that sound closer and that played less win more often, and the jump is joined with a 20 ms crossfade. The song has a way back: it plays up to the last beat that can jump back to an earlier part, so the tail of the song (usually the ending) does not play. Songs with little repetition get few jumps; one with none gets only that way back.
- The approach follows the Infinite Jukebox by Paul Lamere and [Forever Jukebox](https://github.com/creightonlinza/forever-jukebox) (MIT): the graph of beats that sound alike, a minimum jump length, a forced way back near the end and a jump chance that grows. No code was copied.
- The screen draws the beats as a circle. Each beat is a tile that grows every time it plays, so you can see which parts played most, and its color comes from how that beat sounds. Faint curves inside the circle are all the possible jumps. Tap a beat to go there after the current one ends; hold or drag a finger over the circle to see where a beat can jump, without jumping. Play, a Jump now button, and Few, Normal or Many jumps sit below the circle, with the tempo, the jumps heard, the jumps possible and the time playing.
- The jukebox keeps playing in the mini player and the player when you leave the screen, with no progress bar or total time, and its menu reopens the screen. A song is limited to 9 minutes. If the song has no clear rhythm or no similar parts, Kiri says so instead of playing.
- Measured on a computer with 8 songs (7 full songs of several genres, cut at 4 minutes, and 75 seconds of game music), playing 5 minutes of each with 3 random seeds and comparing the audio the jukebox renders with the original, with other windows and bands than the analysis uses. Against the previous version: the 2 seconds before and after a jump resemble the original around the matching beat 0.68 and 0.70 (1 is identical, 0 is as different as two random places) against 0.57 and 0.58, and the worst tenth of the jumps went from 0.39 to 0.52; there were about 25 jumps in 5 minutes instead of 120 (one every 12 seconds instead of every 2.5). The sound at the seam (timbre step in the 100 ms around it, double attacks) is as smooth as the beats that are not jumps, and beats were off the rhythm grid by more than 25 ms in about 4% of the jumps. This needs local songs, so the check (`AvaliacaoJukeboxTest`) skips itself without them.
- Tested on the emulator with a real song (715 beats at 117 BPM, 981 possible jumps, about 7 jumps in the first minute with Normal), a jump by tap, by Jump now and with Few jumps. The sound was not listened to (the emulator has no sound path I could hear), so how the jumps sound is only known from the numbers above. Not run on a phone or with songs close to 9 minutes, whose memory use is the main risk (the beat comparison keeps a table of every pair of beats). The tempo can come out as half or double of the felt tempo.

### Cover with another sound
- The song menu has Cover with another sound, a joke mode: pick any short sound (a meow, a knock, a fart) and Kiri rebuilds the song's melody by playing it on every note, at the note's pitch and for as long as it lasts. With Keep the music on, the bass and the stereo sides of the original play underneath, which drops most of the vocals. Kiri remembers the last sound picked. Everything runs on the phone.
- The sound is trimmed of silence, cut at 2 seconds and its pitch is measured, so notes are shifted by whole octaves to stay close to it. Long notes repeat the middle of the sound. A sound with a clear pitch gives a clearer tune; noise gives mostly the rhythm.
- The melody is the strongest pitch at each instant, favouring what is in the center of the stereo mix, where voices usually are. It is approximate: instrumental parts can be picked up instead of the voice, and dense songs work worse.
- The cover is a temporary file: only the last one is kept, and it does not enter the history, the statistics or the saved queue. It can not be shared yet.
- Tested on the emulator with one song. The notes found in its chorus follow the tune, but the result was not judged by ear there, and it was not tried on a phone or with long songs.

### Home screen widget
- The widget takes its colors from the cover and changes shape with its size: a single row (cover, title, play or pause, and next when it is wide enough), a small square with the cover as background, and the 4x2 player with cover, title, artist, previous, play or pause, next and like. The like button shows while Kiri is running. Tapping the widget opens the app, and it says there is nothing playing until a song starts.
- Tested on the emulator's launcher (adding and resizing it, play, pause, next and like). Not tested on a physical phone or other launchers.

### Android Auto and car controls
- Kiri is a media browser: a car screen or the Google Assistant sees Recently played, Liked songs (with an account), Playlists (the app's and your YouTube Music ones) and Downloads, and plays from them with the whole list queued, starting at the chosen song.
- Only Kiri itself, Android Auto, Google's Assistant and search app, Bluetooth and the system may browse it. Other apps are refused.
- Tested on the emulator with the framework's own media browser client: the root and folders, 24 recent songs, a playlist, and starting a song from a playlist. Not tested in a car or in the Desktop Head Unit, nor by voice, over Bluetooth, nor with the Liked songs folder (it needs an account).

### History and statistics
- Every song heard for at least 30 seconds goes into the history, grouped by day with the time listened. History can be paused or cleared.
- Statistics for 7 days, 30 days, 12 months or all time: listening time, top songs, top artists and the hour you listen most.

### Retrospective
- A story-style recap for any year, any month or all time, picked from the periods that have listening history.
- Pages: minutes listened (compared with the previous month or year), a month-by-month or day-by-day chart, top artists, top songs, new artists discovered, the time and day you listen most, and a listening profile.
- Pages advance on their own like stories. Tap the sides to go back or forward, and hold to pause. Text rises in one item at a time, numbers count up, chart bars grow and background shapes turn slowly.
- The last page is a summary card that can be shared as an image.
- Invite friends with a short code. When a friend shares their code with Kiri, or pastes it in the retrospective, Kiri shows how much your taste matches, the artists and songs you share, and plays a mix of both.
- The card on Home shows only in the last 10 days of each month and during all of December, once there is enough history. It can be opened at any time from Statistics and from Settings > Retrospective.

### Backup, storage and updates
- Back up app playlists, history, likes kept on the phone, recent searches and all settings to a JSON file, and restore it on another phone.
- Storage screen with the space used by kept songs, lyrics and downloads, and buttons to clear them.
- Settings > Updates looks for a newer GitHub release, on demand and every time the app comes to the screen (at most once every 5 minutes). A new version opens a prompt with Update and Later, and keeps a dot on the Settings tab. Kiri downloads the release APK, checks its size, SHA-256, package name and signing key, and hands it to Android's installer. Android asks once to let Kiri install apps, and asks to confirm each update.

### Performance
- Covers in lists are requested at the size they are shown, not full size.
- Only the playing song's colors are computed at start, and the Japanese dictionary loads in the background a few seconds after launch.
- Changing songs used to stutter. I measured it on the emulator by switching off one suspect at a time: the app-wide color change was the cost (with it off, the time spent in slow frames per song change dropped by about 85%), while loading lyrics, saving the history and the queue made no difference. The color change recolored everything on screen on every frame for 600 ms, and ran twice because the theme first fell back to the fixed color. Now it keeps the previous colors until the new ones are ready and changes in four steps, which cut that time by about a third in the same build.
- Anything that animates redraws the whole window on every frame, so the player's wavy progress bar and the rotating cover of the pill mini player were a constant load, even with the music paused. They now run at 20 frames per second and only while the music plays: the player went from about 60 frames per second to 22 while playing and none paused, and from about 200 slow frames per 8 seconds to none on the emulator.
- The emulator draws with software rendering, so absolute times are worse than on a phone; only the comparisons are meaningful. Not measured on a real phone.

### Mascot
- The cloud mascot moves to show what is going on: listening while something loads, searching with a magnifying glass, sad under a rain cloud after an error, holding an unplugged cable without internet, asleep on empty screens, puzzled when nothing is found and jumping when all is well. It is drawn in layers in Compose, with no animation library, and stays still when Android animations are off.

### Voice search
- The microphone in Explore's search field turns a few sung or spoken words into a search, using Android's own speech recognition. Pick the language (automatic, Portuguese, English, Japanese or Spanish). The audio goes to the phone's speech recognizer (Google's, on most phones); Kiri itself stores no audio. The app's own music pauses while listening and comes back afterwards.
- A hummed melody without words is not recognized. I tried a 28 second recording of a hummed song: speech recognition found no words in it, AudD's public endpoint found nothing, and the humming methods of AudD and ACRCloud need an account and a key, which an open source app cannot ship. A Shazam-based "listen to the music" mode that Kiri had in 0.10.0 and 0.11.0 was removed, because it only works with recorded music and was taken for a humming search.
- Tested on the emulator only as far as the sheet opens, listens and ends with "no words heard" (the emulator microphone is silent). Not tested with a real voice on a phone.

### Library
- Two columns on every phone, for playlists, albums, artists, downloads and files on the device. Songs can be shown as a grid of covers or as a list, with a toggle.

### Navigation
- Home, Explore, Library and Settings in the navigation bar, with a mini player above it that slides in and out.
- Tabs slide sideways in the direction of the tab you pick; detail pages enter from the right while the page behind steps back a little. No fades.
- Cards sink slightly when pressed, and lists animate when items move. Dialogs rise and grow instead of fading, and notices slide in from the top.
- On tablets and wide screens the bar becomes a side rail.
- A fresh install is empty: no sample playlists or songs. Without an account, Home shows YouTube Music's public sections and a card to connect.

## Roadmap

1. ~~Project, Expressive theme, adaptive navigation and screens~~
2. ~~Playback with Media3, YouTube Music sign-in and library~~
3. ~~Lyrics sources, automatic romaji and translation~~
4. ~~YouTube Music home, albums, artists, radio and two-way likes~~
5. ~~Downloads, local files and app playlists~~
6. ~~Multi-select, queue editing, audio quality, even volume and resume~~
7. ~~Equalizer, speed, history, statistics, backup and link opening~~
8. ~~Search filters, moods and genres, mini player styles and retrospective~~
9. ~~Yearly and monthly retrospective, graphic equalizer and lyric cards~~
10. ~~Voice search, queue modes, two-column Library and new animations~~
11. ~~YouTube Music only, and in-app updates~~
12. ~~Song recognition, YouTube Music style search, steadier queue and cover colors~~
13. ~~Discover and artist pages, playlists on YouTube Music, crossfade, widget, Android Auto, QR codes and the Forever Jukebox~~
14. Melody (humming) search

## Build

Requirements: Android SDK with platform 37, JDK 17 or newer.

```sh
./gradlew :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/`. Minimum Android version is 9 (API 28).

Release builds are signed with a key kept outside the repository, read from `~/.config/kiri-assinatura/assinatura.properties` (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`). Without that file, `assembleRelease` falls back to the debug key.

A release is a GitHub Release tagged `vX.Y.Z` with the signed APK attached. The in-app updater compares that tag with the installed `versionName`, and Android only accepts an APK signed with the same key as the installed app. Debug builds install next to the final app as `com.isaacconst.kiri.debug`.

## Tech stack

- Kotlin and Jetpack Compose with Material 3 Expressive
- [MaterialKolor](https://github.com/jordond/MaterialKolor) for dynamic color from covers
- [InnerTubeX](https://github.com/MetrolistGroup/innertubex) for YouTube Music, Media3 for playback, Coil for covers
- [Kuromoji](https://github.com/atilika/kuromoji) (IPADIC) for Japanese readings
- Navigation Compose and DataStore for settings

## License

Kiri Music is licensed under the [GNU General Public License v3.0](LICENSE). It builds on InnerTubeX, which is GPL-3.0.

Kiri Music is not affiliated with YouTube or Google.
