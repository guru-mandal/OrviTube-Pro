# OrviTube FAQ & Troubleshooting

Short answers to the most common questions and issues.

### A video keeps buffering or fails to play on my network
- OrviTube automatically tries a fresh stream link when buffering stalls.
- If your Wi-Fi or ISP blocks YouTube directly, configure **Settings → Player → Advanced → Invidious / Piped fallback** with a valid `http://` or `https://` server URL.

### Deleted search history keeps coming back
- Fixed in `4.2.5`: deleted and cleared tags are stored locally so they stay hidden even while remote clear lags, and **Don't keep search history** is synced into storage.

### Where are saved video frames stored?
- When using Gear (**⚙**) → **Save frame**, JPEGs are saved under `Pictures/OrviTube` and appear automatically in your phone's Gallery app.

### Where do I find my saved comments?
- Open the **Comments** panel on the video, tap the **Search (🔍)** icon in the header, and tap **View saved comments (N)**. Tap any saved comment to copy its text.

### Why did cancelling a download leave files behind?
- Fixed in `4.2.5`: cancelling a download now cleans up partial video, audio, thumbnail, and subtitle files automatically.

### How do I save battery or mobile data?
- Enable **Settings → Video quality → Cap video at 30 fps**.
- Lower your **Mobile data** default quality in **Settings → Video quality**.
- Enable Android's **Data Saver** for OrviTube so the metered buffer cap activates automatically on metered connections.
- Pick **Light** effects tier in **Settings → Battery**.

### How do I hide Shorts or play them once?
- To stop Shorts from looping infinitely, turn on **Settings → Playback → Shorts → Play Shorts once**.
- To hide Shorts from feeds, adjust the Shorts filter in **Settings → Feeds / Advanced**.

### Does backup include my Discord token?
- No. Discord tokens are stored with Android Keystore encryption and excluded from backups for safety.

### Importing a corrupt backup file
- Imports always ask for confirmation first, and invalid or corrupt zip files are rejected without overwriting your existing settings.
