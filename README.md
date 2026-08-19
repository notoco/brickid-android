# BrickScan

An Android app to identify LEGO® bricks, sets, and minifigures by photo — point your camera at a piece and get matching catalog items with confidence scores.

Built with Kotlin, Jetpack Compose, and CameraX. Recognition is powered by the public (unofficial) [brickognize.com](https://brickognize.com) API.

## Features

- Live camera preview with tap-to-focus, or pick a photo from your gallery
- Recognize parts, sets, or minifigures (separate API endpoints per category)
- Local scan history (Room database) with thumbnails and full result lists
- Result links (e.g. BrickLink) open in an in-app WebView, not an external browser
- Share a match via the Android share sheet
- Fully localized: English (default) and Polish, following the system language
- Client-side image downscaling before upload for faster recognition

## Tech stack

- **UI:** Jetpack Compose, Material 3, Navigation Compose
- **Camera:** CameraX (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`)
- **Networking:** Retrofit + OkHttp + kotlinx.serialization
- **Persistence:** Room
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

## Sources & credits

- Recognition API: [brickognize.com](https://brickognize.com) ([About](https://brickognize.com/about), [Terms of Service](https://brickognize.com/terms-of-service), [API docs](https://api.brickognize.com/docs)) — an early-beta, unofficial API reverse-engineered from its published OpenAPI schema (`https://api.brickognize.com/openapi.json`); endpoints may change without notice.
- Catalog data linked from results: [BrickLink](https://www.bricklink.com), [BrickOwl](https://www.brickowl.com), [Rebrickable](https://rebrickable.com), [Brickset](https://brickset.com)

## Author

notoco
