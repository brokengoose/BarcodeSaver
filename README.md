# Barcode Saver

An Android app built with Jetpack Compose and Material 3 for scanning, labeling, saving, and displaying barcodes and QR codes.

## Features

- **Main Collection Screen**: View all saved barcodes with crisp thumbnails, labels, format badges, and delete confirmation, plus a `+` button to scan new codes. Includes a pre-populated sample QR code (*Rick's Place*) on first launch.
- **Live Camera & Photo Scanner**: Defaults to live camera scanning via CameraX + ML Kit (`FORMAT_ALL_FORMATS`), with a torch toggle, **Choose Image** button (`PickVisualMedia`), and **Cancel** button.
- **Custom Labeling & Local Persistence**: Prompts for a name/label after scanning and saves entries locally in JSON (`saved_barcodes.json`).
- **Full-Screen & Fold-Aware Detail View**: Displays the barcode graphic as large as possible along with its name, format, decoded contents, **Copy** button, rename/delete actions, and a **Back** button. On foldable devices, automatically splits across vertical or horizontal `FoldingFeature` hinges/creases so the barcode never crosses the folding area.
- **Clickable Links**: Automatically detects `http://`, `https://`, and `www.` URLs in barcode contents so tapping opens the link in your browser.
- **Localization-Ready**: All UI titles, button labels, prompts, and format names live in `app/src/main/res/values/strings.xml`.

## Requirements

- **Android 7.0 (Nougat, API level 24)** or higher
- Gradle 9.1.0 / Kotlin 2.3.20 / Android Gradle Plugin 9.0.1 (JDK 17 toolchain)

## Building & Testing

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.
