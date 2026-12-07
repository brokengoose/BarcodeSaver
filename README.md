# Barcode Saver

An Android app built with Jetpack Compose and Material 3 for scanning, labeling, saving, and displaying barcodes and QR codes.

## Screenshots

| Main Screen | Reorder Mode | Live Scanner | Manual Entry |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/main-screen.png" width="190" alt="Main screen showing saved Code 128 and QR barcodes with reorder icon" /> | <img src="docs/screenshots/reorder-mode.png" width="190" alt="Reorder mode with drag handles and Move Up/Down buttons" /> | <img src="docs/screenshots/scanner-screen.png" width="190" alt="Live camera scanner with Choose Image, Enter Manually, and Cancel buttons" /> | <img src="docs/screenshots/manual-entry.png" width="190" alt="Manual entry dialog defaulting to Code 128 with live barcode preview" /> |

| Detail (Code 128) | Detail (QR + Link) | Detail (Dark Mode) |
| :---: | :---: | :---: |
| <img src="docs/screenshots/detail-code128.png" width="210" alt="Full-screen Code 128 barcode detail view" /> | <img src="docs/screenshots/detail-light.png" width="210" alt="Full-screen QR code detail view with clickable URL in light mode" /> | <img src="docs/screenshots/detail-dark.png" width="210" alt="Full-screen QR code detail view in dark mode with black-on-white barcode" /> |

### Fold-Aware Layout (Unfolded Foldable)

On foldable devices, the barcode stays cleanly inside one pane and never crosses the center fold or hinge:

<img src="docs/screenshots/detail-foldable.png" width="440" alt="Fold-aware split detail view on an unfolded foldable phone" />

## Features

- **Main Collection Screen & Persistent Reordering**: View all saved barcodes with crisp thumbnails, labels, format badges, and delete confirmation; rearrange items anytime via drag-and-drop handles or Move Up / Move Down buttons (persisted across restarts), and tap `+` to add new codes.
- **Live Camera, Photo & Manual Entry**: Defaults to live camera scanning via CameraX + ML Kit (`FORMAT_ALL_FORMATS`), with a torch toggle, **Choose Image** (`PickVisualMedia`), **Enter Manually** (defaulting to **Code 128** with format selection including **Code 93** and **None** for text-only entries, live preview, and async validation), and **Cancel**.
- **Custom Labeling, Format Editing & Local Persistence**: Prompts for a name/label after scanning, supports editing both the label and barcode format from the detail screen, and saves entries locally in JSON (`saved_barcodes.json`).
- **Full-Screen & Fold-Aware Detail View**: Displays the barcode graphic as large as possible along with its name, format, decoded contents, **Copy** button, edit/delete actions, and a **Back** button. On foldable devices, automatically splits across vertical or horizontal `FoldingFeature` hinges/creases so the barcode never crosses the folding area.
- **Clickable Links**: Automatically detects `http://`, `https://`, and `www.` URLs in barcode contents so tapping opens the link in your browser.
- **Material You Dynamic Color & Theme Support**: Adapts to system light/dark themes and Android 12+ dynamic wallpaper colors (falling back cleanly on Android 7.0–11), while always rendering barcodes pure black on pure white.
- **Localization-Ready**: All UI titles, button labels, prompts, and format names live in `app/src/main/res/values/strings.xml`.

## Requirements

- **Android 7.0 (Nougat, API level 24)** or higher
- Gradle 9.3.1 / Kotlin 2.3.20 / Android Gradle Plugin 9.1.1 (JDK 17 toolchain)

## Building & Testing

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## License

This project is licensed under the [MIT License](LICENSE).
