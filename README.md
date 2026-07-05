# CarTap

A minimal Android WebView shell that runs a bundled HTML5 game (`car_tap_game.html`) full-screen, in landscape, locked to light mode.

## How it works

`MainActivity` hosts a single `WebView` and serves the game from `app/src/main/assets/` over `https://appassets.androidplatform.net/` (via `WebViewAssetLoader`), so the page's own `fetch()` calls work as they would on a real HTTPS origin — this is required because the bundled page loads React and Google Fonts from the network. The activity hides system bars, disables tap highlighting/text selection, and forces `MODE_NIGHT_NO` so the game always renders in light mode regardless of the device theme.

## Project structure

- `app/src/main/java/com/jbsoft/cartap/MainActivity.java` — WebView host activity
- `app/src/main/assets/car_tap_game.html` — the bundled game
- `app/build.gradle.kts` — module config (`minSdk 26`, `targetSdk 36`, `compileSdk 37`)

## Requirements

- Android Studio (latest stable)
- JDK 11
- Android SDK 37 (compile), device/emulator running API 26+

## Building

```bash
./gradlew assembleDebug
```

Or open the project in Android Studio and run the `app` configuration.

## Notes

- Requires the `INTERNET` permission since the bundled page fetches assets from `unpkg.com` and Google Fonts at runtime.
- The main activity is locked to landscape orientation.
