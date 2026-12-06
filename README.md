# Exigecher

Exigecher is an Android home-screen launcher. It provides a home screen with four configurable favorite app slots and an app browser for launching installed apps.

## Features

- Configure a favorite by long-pressing a home-screen slot; selections are saved across app and device restarts.
- Open the app browser from the fifth home-screen slot. It displays launchable apps in a searchable grid.
- Search installed apps in the browser and in the favorite-slot picker.
- Long-press an app in the browser to open the system uninstall flow.
- Request Android's Home role so the app can be selected as the device's default launcher.
- Refresh the app list when packages are installed, removed, or changed.

The manifest declares `QUERY_ALL_PACKAGES` because a launcher needs to discover apps that can be launched. Android and Google Play restrict this permission; review the applicable distribution requirements before publishing.

## Requirements

- Android SDK Platform 37 (compile SDK)
- Android 10 / API 29 or later (minimum supported SDK)
- JDK supported by the configured Gradle and Android Gradle Plugin versions

The project uses Gradle 9.6.0 and Android Gradle Plugin 9.5.3. Version numbers for AndroidX, Material, and test libraries are in `gradle/libs.versions.toml`.

## Build

From the project root, run:

```bash
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/`.

To build the optimized release variant:

```bash
./gradlew assembleRelease
```

The release APK is written to `app/build/outputs/apk/release/app-release.apk`. Release optimization is enabled with R8, and native debug-symbol packaging is disabled. For local device testing, this project signs the release variant with the local debug key. This is not a production release signing setup; use a private release key before distributing the app.

## Dependencies

Production dependencies:

- **AndroidX AppCompat** (`androidx.appcompat:appcompat`) — activity compatibility and support APIs.
- **AndroidX Core KTX** (`androidx.core:core-ktx`) — AndroidX Kotlin extensions, including window and inset helpers.
- **Material Components for Android** (`com.google.android.material:material`) — Material dialogs and UI components.

Test dependencies:

- **JUnit 4** (`junit:junit`) — local unit tests.
- **AndroidX Test JUnit** (`androidx.test.ext:junit`) — Android instrumentation test support.
- **Espresso** (`androidx.test.espresso:espresso-core`) — UI instrumentation testing.

## Project layout

- `app/src/main/java/com/b2r1s/exigecher/` — launcher activity, app discovery, favorites persistence, and app grid adapter.
- `app/src/main/res/layout/` — home screen, app browser, and picker layouts.
- `app/src/main/res/drawable/` and `app/src/main/res/mipmap-*/` — launcher icons and UI graphics.
- `app/src/main/AndroidManifest.xml` — launcher activity and package visibility permission.
