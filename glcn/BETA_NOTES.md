## Beta

Versión de pruebas de OwnTV Fanart. Se instala al lado de la normal.

- 🖼️ **For you: the card on air keeps the shape of its picture.** With nothing under it the card stretched to the mosaic's whole height and its still lost over half its width to the crop. The second card now takes another title from a row already in use (a Home of two rows had no spare one), so the card on air keeps its 16:9 — and a title used by both cards is left out of the row below, instead of showing twice
- 🎛️ **Remote in live TV: a held key no longer opens two things.** With the live keys on, ▲ ▼ ◀ ▶ now belong to them alone while a live channel plays. Before, a held key that opened something (the programme in full) ended the conditions of the new handling, and the rest of that same press fell through to the player's older one, which opened the recent channels over it
- 🔎 **Search added to the live-TV keys**, assignable to any of them, pressed or held

- 🧭 Menú: al moverte por él, una sección ya no se lleva el foco por su cuenta. Tras volver del reproductor o arrancar en una sección vacía (Descargas sin nada, Favoritos sin canales) quedaba pendiente «devolver el foco», y la siguiente sección lo cogía mientras aún te movías por el menú, que parecía bloquearse.
- 🌈 Progress bars (programme and film progress, downloads, the player's seek bar, next-episode countdown, music) are drawn with the accent's gradient when one is on, like the focus ring; without a gradient they stay as they were.
- ✨ **Search and Files build up row by row**, the way Home and the Guide already do, instead of the whole list appearing at once. In Search it runs once when the results first come up, not on every letter typed; in Files, each time a folder opens
- ✨ **Downloads, Recordings and Customize build up row by row too.** Each group in Downloads cascades on its own, so a long list does not wait on the one above it, and the build-up plays again when you change tab
- 🗑️ **For you: hold OK to forget a card.** A recent channel offers "Forget <channel>" and "Forget them all"; a Keep watching card offers taking it out, with the title's page as the second choice, where a hold used to go straight there. Until now only a match answered a hold on this layout
- 🗑️ **The recent-channels drop (▶ in live TV) takes a hold too**: "Forget <channel>" or the whole of Recently watched. The row goes without the list closing
- 🗑️ **The Recently watched category answers a hold too**, not only the history screen: forget that channel, or the lot. The "Hold OK · Forget" hint now shows there as well
- 🧹 **A long channel name no longer squeezes that menu**: it is cut short so "Forget them all" and Cancel keep their room
- 🗑️ **The player's big list forgets channels too.** In Recently watched, holding OK on a channel offers to forget that one or the lot — the same hold the groups already answered. A normal OK still tunes
- 🌈 **Live TV and the zap list join the gradient bars**: the programme bar in the list, in the panel beside it and on the Live TV page sweep with the accent when a gradient is on
- 🔄 **Merged from the original OwnTV, up to v5.2.3** (thank you, ahXN00): auto frame rate now plays 25 fps at 50 Hz and 30 fps at 60 Hz when the TV offers both, with a new **Free frame timing** setting for televisions whose video plane runs at another rate; the error screen names the player that failed; plus the author's fixes to the offline-server choice, film details, Retry and the Guide filter. The core moves to **core-1.0.73** with **libmpv 2026.12.1**
