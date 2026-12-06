## What's new — Urgent fix: the app opens again

- 🩹 **The app no longer closes as soon as it opens** when the box kept it running in the background (after restarting the box, or when opening it again a while later). The guide matching started too early, inside the Guide's own start-up. If it happened to you, update and it is gone

### 🙏 Thank you
Thank you to Diego for the report that pinpointed it.

---

## Also in this version — Trending is back, and sections that open with OK

- 🔥 **Home: Trending and the recently added films and series show again on playlists with many hidden groups** (a worldwide list filtered to one country). They picked copies from the hidden groups and the rows came out empty. They fill in after the playlist's next sync
- ⏎ **Settings › Layout › Open sections with OK:** moving through the menu only moves the focus, and Live TV, Guide, Sports and the rest open when you press OK, as in the original app. Off by default: sections still open when you rest on them
- 🆕 The "New" badges in Settings point at this month's additions: Open sections with OK, Accent colour (gradient) and Playlists (a logo for each list)

### 🙏 Thank you
Thank you to Tete for the report that led to the Trending fix, and to everyone on Telegram and Discord who tests and shares ideas.

---

## Also in this version (6 Dec) — New windows, sharper SD channels and a smarter player

### 🪟 Look
- 🪟 **New windows across the whole app:** dialogs, side sheets, long-press menus and cards share the same rounded corners; option lists and the player's menus slide in from the right with what is behind still in view
- 📌 **Long-press menus open beside the item in focus**, with remove and delete actions last, in the warning colour
- 🎞️ **A new "Next episode" window:** the episode's picture with the countdown filling below it, season, episode, title and two clear buttons
- 📺 **Programme info:** the channel window takes a third of the screen on any TV, and the picture shrinks into it with a smooth animation
- ✨ **Live TV cards** get Home's focus effect: the picture zooms, a glint crosses it and a shine runs along the edge
- 🎨 **Accent colour › Gradient:** the theme's own second colour, no gradient, or one of your own
- 🖼️ **Appearance** previews each theme on the app itself as you move through the list
- 🖼️ **Your own logo for each playlist** (Settings › Playlists › Logo), from its channels or any image; Emby, Jellyfin and Plex lists show their service's logo
- 🏷️ Channel logos keep their real colours on the light theme; logos with white get a small dark plate so they can be read

### 🔍 Picture and player
- 🔍 **Sharper SD channels:** deinterlacing at 50 frames a second, noise and block clean-up on the graphics chip, RAVU-Lite upscaling, gentle sharpening and, on 4K TVs, drawing at 4K. Each box gets only what it can handle and steps down by itself if it drops frames; the ✨ button in the player compares with the original picture
- 🧭 **Films and series pick their player from the file's technical sheet**, not its name: ExoPlayer for Dolby Vision, 4K, HDR and Atmos / TrueHD / DTS-HD when your sound system takes it; mpv for what ExoPlayer cannot read
- 🎞️ Videos the TV cannot decode in hardware (AV1 on the SHIELD) go straight to mpv instead of playing sound over a black screen
- ▶️ Resuming in mpv no longer jumps to ExoPlayer after 30 seconds, and a finished film or episode starts from the beginning
- ⏭️ Skip intro no longer shows for intros under 10 seconds
- ✅ VLC and other external players: a title watched to the end is marked as watched
- 🏷️ 720×576 channels are labelled 576p

### 🎬 Films and Series
- 🎬 **Director (films) and creator (series)** above the cast on title pages
- 📺 Keep watching: a series comes back first after finishing an episode, and the focus returns to its card

### ⚡ Smoothness
- ⚡ **Faster start:** Home's rows load while the app opens, and the heavy work waits for a quiet moment
- ⚡ **Smoother menus on modest boxes**, and Settings opens a group without freezing
- ⚡ **Big playlists no longer bog the box down at start**

### 🗂️ Backups
- 🗂️ Backups carry the date and time in their name, plus an optional **automatic weekly backup** (the last 5 are kept)

### 🧰 More
- 🔄 **Updating from the app reopens it by itself** (on Fire TV it stayed on the system menu)
- ⚽ Sports: a long name no longer pushes the away crest off the live card, and no empty "Minute by minute" tab
- 🖼️ "Sync now" on a playlist downloads its channel logos again
- 🧾 Playback report: the device's decoders and sound formats, each file's technical sheet and how the app ended

### 🔄 From the original OwnTV
- Merged OwnTV 5.2.3 and core 1.0.73 (libmpv 2026.12.0): watch history per profile and per section, the Now / Next card follows the clock, catch-up opens directly, pause and rewind on encrypted HLS channels, Stalker and surround-sound fixes. Thank you, ahXN00.

### 🙏 Thank you
Thank you to everyone on Telegram and Discord who tests, reports and shares ideas — almost everything in this version comes from your messages.
