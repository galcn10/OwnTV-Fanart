## What's new — "For you", sports with photos, scores and a remote for live TV

### 🏠 Home and look
- 🏠 **A new Home layout: "For you"** — a mosaic with what you are watching large, a live channel, the next match, what is new in your lists and tonight's programmes, with your rows below and a fixed focus. Settings › Home layout (offered once to whoever already had the app)
- 🕘 **Keep watching** takes the latest title you watched, film or series, and OK carries on with the very episode the card names
- 🎞️ **The channel strip over the picture** (▼ while watching) keeps the focus at the left while the cards slide under it
- 🕒 **Top right:** clock, date and weather on one line in a see-through glass chip
- 🏷️ Quality badges (4K, Dolby Vision, 5.1…) are smaller and tidier
- 🌍 Style and theme names follow the app's language
- 🪟 Dock: long titles are smaller so the button no longer covers the tabs
- 📋 The playlist pill with several lists reads "Movistar +1" instead of every name

### ⚽ Sports
- 🏟️ **The ground's photo** (stadium, arena or circuit, from Wikimedia Commons with its author) on the match page and the featured card; tennis shows a drawn court in the colour of its surface
- 📺 **Where to watch it**, by the country of your TV, and the channel from your own lists where it is on
- 🟢 **Line-ups on a pitch**, match stats in Spanish with thicker bars
- 🏆 **League tables** with a coloured bar per zone and a line that explains each one
- 🏅 One line drawing per sport, competition logos on the cards and live minute, score and crests
- 📸 Photos for riders, snooker and tennis players
- ⭐ Home's next-match tile prefers your followed teams

### ⭐ Scores and details
- ⭐ **Scores from IMDb, Rotten Tomatoes, Metacritic and Letterboxd** on film and series pages and in the programme info, through MDBList with your own free key (Settings › Metadata; stored encrypted). Look: name, mark or logos
- 🔗 **Scores on the web:** a QR code to the title on each service
- 📅 Programme details list the days up to a week ahead
- 🎞️ Films named "Title · Original title" in the guide are found again, with their year and rating
- 📅 Film and series cards no longer repeat the year in the title

### 🎮 Remote and recording
- 🎮 **A remote for live TV:** give ▲ ▼ ◀ ▶ and OK a job while a channel plays full screen, pressed or held, from a picture of the remote (Settings › Live TV)
- 📡 **Record on a receiver** (VU+, Dreambox…): address and OpenWebif user in Settings › Watching & recording, test the connection and choose "Record to: this device / receiver"; an "On the receiver" group lists what it will record and its free space, and plays or deletes it
- 🗂️ **Downloads with covers:** posters (recordings look theirs up), tabs with counts, sorting, and a cover of their own for sports captures
- 🔕 Programme reminders wait while you watch a film or series

### 🖼️ Playlists and channels
- 🖼️ **Your own logo for each channel** (Settings › Customise categories and items › Live TV)
- ↕️ Move a playlist up or down; changing a playlist's address or user removes the old channels instead of doubling them

### 🔄 From the original OwnTV (up to 13 Dec)
- Files section with WebDAV and SMB servers for downloads and recordings, the music player with covers and details, Jellyfin, channel numbers you can hide, profile resets, optional certificate checks for mpv and XZ guides. The newest mpv engine hardening waits for its library to be published

### 🧰 Fixes
- 🔎 The report warns again when the app freezes and keeps the threads of the last two freezes
- 🔧 A long OK that opens a title page no longer plays it when you let go

### 🙏 Thank you
Thank you to everyone on Telegram and Discord who tests, reports and shares ideas — almost everything in this version comes from your messages.

---

## Also in this version (8 Dec) — Urgent fix: the app opens again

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
