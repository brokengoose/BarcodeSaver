# Barcode Saver

An Android app built with Jetpack Compose and Material 3 for scanning, labeling, saving, and displaying barcodes and QR codes.

## Screenshots

| Main Screen | Live Scanner | Detail (Light) | Detail (Dark) |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/main-screen.png" width="200" alt="Main screen showing saved barcodes" /> | <img src="docs/screenshots/scanner-screen.png" width="200" alt="Live camera scanner with Choose Image and Cancel buttons" /> | <img src="docs/screenshots/detail-light.png" width="200" alt="Full-screen barcode detail view with clickable URL in light mode" /> | <img src="docs/screenshots/detail-dark.png" width="200" alt="Full-screen barcode detail view in dark mode with black-on-white QR code" /> |

### Fold-Aware Layout (Unfolded Foldable)

On foldable devices, the barcode stays cleanly inside one pane and never crosses the center fold or hinge:

<img src="docs/screenshots/detail-foldable.png" width="440" alt="Fold-aware split detail view on an unfolded foldable phone" />

## Features

- **Main Collection Screen**: View all saved barcodes with crisp thumbnails, labels, format badges, and delete confirmation, plus a `+` button to scan new codes.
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
