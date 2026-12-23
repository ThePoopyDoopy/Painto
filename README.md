# Painto

Painto is a native Android drawing app starter project built with Kotlin and the Android SDK. It targets Android 8.0 (API 26) and newer and uses a responsive, programmatic interface that works on phones and tablets.

## Current working features

- Open images through Android's system document picker (`image/*`).
- Decode imported images at their native pixel dimensions; the app does not downsample or resize them on import.
- Preserve PNG transparency in the editable document.
- Export to PNG using lossless PNG encoding.
- Pencil, eraser, line, rectangle, and oval tools.
- Color swatches and adjustable brush width.
- Undo and redo for drawing operations.
- Fit the full image to the available screen while keeping the document bitmap at full resolution.
- No storage permission is required; Android's Storage Access Framework grants access to the selected file.

## Build an APK on GitHub

1. Create a new **public or private** repository on GitHub named `Painto`.
2. Upload the contents of this folder to the repository root (the `.github` folder must be included).
3. Commit the files to the `main` branch.
4. Open the repository's **Actions** tab and allow GitHub Actions if prompted.
5. Select **Build Painto APK** and choose **Run workflow**, or push a commit to `main` to trigger a build automatically.
6. Open the completed workflow run. Under **Artifacts**, download `Painto-debug-apk`.
7. Extract the downloaded ZIP; it contains `app-debug.apk`. Transfer it to your Android device and install it. You may need to allow installation from your browser or file manager.

The workflow uses JDK 17, Gradle 8.9, and Android Gradle Plugin 8.7.3. The APK is a debug build intended for testing. A release APK suitable for distribution/signing can be added once the app's features and package identity are finalized.

## Project structure

```text
Painto/
├── .github/workflows/build-apk.yml
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/painto/app/
│       │   ├── MainActivity.kt
│       │   └── PaintoCanvasView.kt
│       └── res/values/styles.xml
├── build.gradle.kts
├── gradle.properties
└── settings.gradle.kts
```

## Image fidelity notes

The import path decodes the selected image without `inSampleSize` and retains the decoded width and height. The display canvas scales only the on-screen presentation; it does not scale the document bitmap. PNG export writes the full-resolution bitmap with PNG encoding (lossless, including alpha transparency).

Very large images are limited by the device's available memory. The app currently keeps the working image in an ARGB_8888 bitmap, which uses approximately 4 bytes per pixel, before accounting for temporary rendering and Android overhead. Extremely large files may therefore exceed the memory available on some phones.

## Planned next features

Layers, text tool, crop/resize/rotate/flip, selection and clipboard, flood fill, spray brush, custom color picker, pinch zoom/pan, stylus pressure, project files, and a signed release build are not implemented in this first milestone yet.
