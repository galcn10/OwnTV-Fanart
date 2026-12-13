## Beta

Versión de pruebas de OwnTV Fanart. Se instala al lado de la normal.

- 🏟️ Deportes: foto del estadio, pabellón o circuito de fondo en la ficha del partido y en la tarjeta destacada (Wikimedia Commons, con su autor)
- 📺 Deportes: «Dónde verlo» en Retransmisiones y en la cabecera del partido, según el país de la tele (España, México, Sudamérica, Centroamérica y Estados Unidos)
- 🔤 Deportes: estadísticas del partido en español
- 🧪 Inicio a prueba (solo beta): «Para ti» (mosaico: seguir viendo, directo, partido, novedades y esta noche, con tus filas debajo y el foco fijo). Ajustes › Diseño de Inicio
- 🧪 Barra viva (solo beta): con «Abrir secciones con OK» y la barra arriba, al pararte en una sección aparece debajo un adelanto (canales, películas, series, partidos)

- 🩹 La app ya no se cierra nada más abrirla cuando la caja la tenía en marcha en segundo plano (tras reiniciar la caja o al volver a abrirla): el emparejado de la guía se ejecutaba antes de tiempo dentro del arranque de la Guía.
- 🪟 Dock: los títulos largos se ven más pequeños y la sinopsis cede, para que el botón no pise las pestañas

- 🔎 Informe: vuelve el aviso «main thread stalled» cuando la app se queda congelada, y el informe trae los hilos de los dos últimos cuelgues aunque después se cerrara la app a mano. Las líneas de memoria vuelven a decir bien si la app estaba en pantalla. Al despertar la caja ya no se vuelve a abrir la app si ya estaba abierta.
- 🔕 Los recordatorios de programas esperan mientras ves una película o serie; si el programa sigue en emisión al parar, aparece entonces
- 🖼️ Logo propio para cada canal: Ajustes › Personalizar categorías y elementos › TV en directo › una categoría › un canal › Logo (de la lista, una dirección de imagen o el de otro canal)
- ⏱️ Beta: the performance trace (adb logcat -s OwnTVPerf) is on, to measure list and guide loading on the SHIELD.
- ↕️ Playlists: move a playlist up or down (More options) — the order is kept in the playlist pickers and menus.
- 🧹 Playlists: changing a playlist's address or user now removes the old playlist's channels instead of keeping both (no more doubled channels).
- 🎯 "For you": the focus ring shows over the big tiles, rows keep their ring inside the screen, and ▲ from the top tiles goes to the menu.
- 🕘 Home: the big "Keep watching" panel takes the latest one watched, film or series (a film no longer comes first just for being a film). "For you": live sports cards show the teams' crests.
- 🧩 "For you": no card is shown twice (the large tile's item is left out of the row below) and "New in your lists" picks the latest with a picture.
- 🏠 "For you" polish: the large panel names the series and episode (1x02), the live tile is dark with the channel logo when it has no picture, the mosaic sits lower so it clears the top controls, "Tonight" lists five, and the match shown is the one on your channels.
- 🟢 Line-ups now show each side's eleven on a pitch (goalkeeper at the foot, lines from the formation); falls back to the list when positions don't add up.
- 🏷️ Match page: the "Retransmisiones" tab is now "Emisión" so it fits.
- 📋 Playlist selector no longer lists switched-off lists (they vanished when picked).
- 🕘 "Recent channels" on For you keeps the latest channel in its row.
- 🎯 Recently watched list now lights its row exactly like the channel deck (solid bar; glass only when Glass is on).
- 🏠 "For you": the "New in your playlists" tile no longer repeats the title shown large (falls back to a recommendation, labelled so), "No matches today" becomes the next match to come, the large tile's label is readable, and Tonight shows each programme once with its channel.
- 🏟️ "For you": sports cards show the ground's photo, the state (red minute / kick-off with its day) and the score; Tonight lines are each selectable — OK opens the channel if on air, else sets or clears the reminder; "New in your lists" falls back to a recommendation and never shows an empty label.
- ⭐ "For you": the next-match tile prefers a match of your followed teams (within a day of the soonest) over any other.
- 🎞️ The channel strip over the picture (▼ while watching) now keeps the focus at the left and the cards pass under it, as Home's rows do.
- 🟩 Line-ups pitch is wider than tall so both pitches fit whole on the match page (keeper to attack).
- ⏮️ "For you": a row whose first card changes (the channel just watched) returns to its start, so the new one is in view.
- ⬇️ "For you": ▼ from the large tile goes to the first card of the row below.
- 🔔 "For you": hold OK on the Next match tile and the sports cards opens the follow / remind menu.
- ↔️ TV strip (▼ while watching): the focused card now stays at the left and the cards slide under it.
- 🔄 Upstream (ahXN00) merged: Live TV fixes (All channels rule, Multiview tune), Files section with local/WebDAV/Jellyfin, music player, XZ guides, LAN sync with VPN.
- 📺 "For you": the page now moves only when needed — a row already whole on screen stays still (only the focus moves).
- 🔲 Sports hub: the wide first card (with the ground photo) now shows its focus ring.
- ⚽ Sports cards (hub, Home) show the sport's ball or bike before the competition's name.
- ⬇️ Home "Para ti": ▼ from any top tile (big one, live, next match, new) lands on the first card of the row below.
- 🎨 Sports cards: sport ball only where there is no competition logo; shorter LIVE label on small cards; darker top and bottom over the ground photo; venue without country; "Sport on your channels now" uses the sport icon.
- 📋 Match page: the minute-by-minute and stats rows are now D-pad stops, so ▼ scrolls the whole list.
- 🏆 Home: sports cards show the competition logo (the ball only where there is none); the wide Sports card keeps its rounded corners.
- 🧩 Home "Para ti": the match tile shows the ground, crests, score, sides and competition logo; with nothing new, the live tile fills the column (no empty tile); ▼ always lands on the first card of the row below, even after the row was moved.
- 🏷️ Quality badges (4K, Dolby Vision, 5.1…) are smaller and tidier next to their text and on posters.
- 📺 Sports: each card says the channel from your lists where it is on (guide read once for the cards on show); the match page shows "In your list: …" under the rights line. Standings table: roomier rows, bigger text, inner margins.
- 🕒 Top right: clock, date and weather on one line at the height of the pills, in a see-through glass chip (the picture behind shows), and a weather symbol that reads on the light theme.
- 🎾 Tennis cards and headers: when there is no photo of the tournament ground, a drawn court in the colour of its surface (hard, clay, grass, indoor) is used instead of a stadium from somewhere else. Next Gen ATP Finals now in Reggio Calabria.
- 🎾 WTA Finals 2026 now show Indian Wells and an outdoor hard court (no longer Riyadh, indoor).
- 📸 Photos for riders (cycling, Dakar, WRC), snooker players and tennis players outside the rankings (Next Gen, qualifying), found on Wikimedia Commons through Wikidata; no photo keeps the initials.
- 📐 League table: the page now ends above the screen edge, so the focused table frame no longer runs off the bottom. Ranked tennis players with accents or other-language names (Jódar, Shelton) now find their photo; La Rosaleda has its photo.
- ▶️ Keep watching: OK carries on with the very episode the card names, on Home's large tile and on the row; a long OK still opens the title's page.
- 🧾 The playlist pill with several lists chosen now reads "Movistar +1" instead of every name one after another.
- 🕐 Top right: the date steps aside when the top bar leaves no room for it (after "Last channel"), and the Guide keeps the hour alone.
- 🏅 Sports: one line drawing per sport in place of the emoji, in the colour of the words beside it, on the cards and on the hub's filter chips.
- 🚴 Sports drawings for the rest: cycling, baseball, cricket, rugby (also league and Aussie rules), volleyball, snooker and lacrosse, so no sport falls back to the generic one.
- 📅 Programme details: the day list now runs up to a week ahead, as far as the channel's guide has programmes (it stopped at tomorrow).
- 📡 Record on a receiver: in Settings › Watching & recording you can now enter the address of an Enigma2 receiver (VU+, Dreambox…) with its OpenWebif user and password, test the connection, and choose "Record to: this device / receiver". Recordings scheduled from the guide or with "Schedule recording…" are then sent to the receiver's disk. Off until an address is saved; the password is stored encrypted.
