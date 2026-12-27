# BrickID

An Android app to identify LEGO® bricks, sets, and minifigures by photo — point your camera at a piece and get matching catalog items with confidence scores. It also scans blind-bag box codes and set-box barcodes, keeps a collection, and lets you look up any set or part by its number.

Built with Kotlin, Jetpack Compose, and CameraX. Photo recognition is powered by the public (unofficial) [brickognize.com](https://brickognize.com) API; blind-bag and box barcode recognition uses Google ML Kit (delivered through Google Play services, so it doesn't bloat the APK).

## Features

- Live camera preview with tap-to-focus, or pick a photo from your gallery
- Recognize parts, sets, or minifigures (separate API endpoints per category)
- **Search a set by number** (e.g. `6689`) straight from the Scan screen — the set lands directly in your scan history (with its BrickLink photo and real name) and opens in the in-app WebView, where you can find building instructions or star it as a Favorite
- **Search a part by number** — the same dialog has a Set/Part switch; a part opens a quick card with a BrickLink link and buy searches for the exact part number (handy for replacing one lost piece)
- On any set result: one-tap share, building-instruction lookup (LEGO, Rebrickable, BrickInstructions, Brickset, BrickOwl, ToysPeriod, Let's Build It Again, Peeron, WorldBricks — order and visibility configurable), and a "buy" menu with Allegro/OLX/eBay/Google Shopping/BrickOwl offers — same buttons everywhere (scan results, scan details, favorites); which services appear and in what order is configurable in Settings, and any part can be added to a parts wishlist from the results, scan details, or favorites
- Blind-bag collectible minifigure identification by scanning the box Data Matrix / QR code — continuous live scanning of every code in the frame at once (up to 5 boxes): each figure's thumbnail sits at the height of its own box on the side opposite the code, is smoothed so it doesn't jitter, never overlaps a neighbour, and stays listed briefly (dimmed) when the code flickers out of view, so you can sweep an entire case of boxes; a torch toggle lights up low-light boxes and a short sound + vibration confirms each new match
- Collection screen — one list holding everything you own: figurines, sets and parts in a single feed (most recently added first), exactly like Favorites & History. Rows share the same thumbnail + category badge (Auto/Części/Zestaw/Figurka, mirroring the Scan screen's selector) + the same action toggles (favorite, a single box toggle that adds/removes from the collection tinted when owned, share, delete); search + category filter chips, blind-bag series chips and the per-series checklist ("what's left of this series") appear when you filter to Figurki. The same toggles live on scan results, scan details, History rows and the in-app WebView set page, so parts/sets/figurines from a photo scan, a blind-bag QR scan, or a set-number lookup can all be collected. The whole collection (figurines with collected quantities, sets, parts) exports as a BrickLink Wanted List XML — handy for keeping a wanted list in sync with what you already own
- **Set-box barcode scan** — point the camera at the EAN/UPC barcode on a boxed set and jump straight to buy searches (Allegro, OLX, eBay, Google Shopping, BrickOwl) using the raw barcode number
- Classic photo crop after capture: drag and resize the selection rectangle (8 handles) to set the recognition area, with pinch-to-zoom still available
- Local scan history (Room database) with thumbnails, full result lists, and per-item instruction lookup
- Favorites and the Collection both export to BrickLink Wanted List XML (each can be hidden from Settings), plus full backup/restore (import too) covering settings, the collection, favorites and the entire scan history with its photos
- Result links (e.g. BrickLink, BrickOwl, Rebrickable, Brickset) open in an in-app WebView, not an external browser; building-instruction PDFs downloaded there are saved inside the app and listed under Saved instructions, so they open offline
- **Import a collection** from a BrickLink XML (inventory / wanted list) or a Rebrickable Set/Part List CSV — additive only, never overwrites what you already have
- Share a match as text via the Android share sheet
- Numeric keypad when typing a set number to look up
- Fully localized: English (default) and Polish, following the system language
- Client-side image downscaling before upload for faster recognition

## Tech stack

- **UI:** Jetpack Compose, Material 3, Navigation Compose
- **Camera:** CameraX (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`) + ML Kit barcode scanning (Play services variant)
- **Networking:** Retrofit + OkHttp + kotlinx.serialization
- **Persistence:** Room + DataStore (settings, collection)
- **Images:** Coil

## Building

Requires a JDK (not just a JRE — `jlink` must be available) and the Android SDK.

```bash
./gradlew assembleDebug    # unsigned debug build
./gradlew assembleRelease  # requires keystore/keystore.properties (see below)
```

If your machine doesn't already have `ANDROID_HOME` configured, point `local.properties` (gitignored) at your SDK:

```
sdk.dir=/path/to/Android/Sdk
```

### Release signing

`app/build.gradle.kts` reads signing credentials from `keystore/keystore.properties` (gitignored — never commit this file or the `.jks` it references). To create your own:

```bash
keytool -genkeypair -v -keystore keystore/brickscan-release.jks \
  -alias brickscan -keyalg RSA -keysize 2048 -validity 10000
```

Then create `keystore/keystore.properties`:

```
storeFile=brickscan-release.jks
storePassword=...
keyAlias=brickscan
keyPassword=...
```

Without this file, `assembleRelease` still builds but produces an unsigned APK.

## Disclaimer

This is a private, non-commercial project for personal use. It is not affiliated with, associated with, authorized by, or in any way officially connected to [Brickognize](https://brickognize.com), [BrickLink](https://www.bricklink.com), [BrickOwl](https://www.brickowl.com), [Rebrickable](https://rebrickable.com), [Brickset](https://brickset.com), or the LEGO Group, or any of their subsidiaries or affiliates.

LEGO® is a trademark of the LEGO Group, which does not sponsor, authorize, or endorse this app.

### Please be nice to the API

`api.brickognize.com` is a free, early-beta service run by one person — it's not built to absorb mass traffic. If you build and run this code (or a fork of it):

- Keep usage to normal personal, occasional scanning — don't script bulk/automated requests against it.
- Don't mass-deploy this app to many users; it wasn't built with that in mind and neither was their API.
- If you're doing something more serious with the API, reach out via their [Contact](https://brickognize.com/about) page first rather than assuming it's fine.

Brickognize's author has been informed about this project and is supportive of it.

## Sources & credits

The same list is shown in the app itself, under About → Sources and links.

- Recognition API: [brickognize.com](https://brickognize.com) ([About](https://brickognize.com/about), [Terms of Service](https://brickognize.com/terms-of-service), [API docs](https://api.brickognize.com/docs)) — an early-beta, unofficial API reverse-engineered from its published OpenAPI schema (`https://api.brickognize.com/openapi.json`); endpoints may change without notice.
- Catalog data linked from results: [BrickLink](https://www.bricklink.com), [BrickOwl](https://www.brickowl.com), [Rebrickable](https://rebrickable.com), [Brickset](https://brickset.com)
- Blind-bag minifigure code catalog: [le0pard/lego-scanner](https://github.com/le0pard/lego-scanner) (MIT license)
- Icons: [Tabler Icons](https://tabler.io/icons) (MIT license)
- Font (optional LEGO style): [Fredoka](https://fonts.google.com/specimen/Fredoka) (OFL license, see `licenses/Fredoka-OFL.txt`)
- [GitHub](https://github.com/notoco/brickid-android): source code, releases and update checking

## License

[MIT](LICENSE) — the app's own code is open source. The brickognize.com API it calls is a separate, unofficial third-party service with its own [terms of service](https://brickognize.com/terms-of-service); anyone building and running this code is responsible for their own compliance with it (personal, non-commercial use only).

## Author

notoco
