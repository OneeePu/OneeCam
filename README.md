# OneCam — sapphiren (Redmi Note 13 4G NFC)

iOS-style "Liquid Glass" camera app, on-device tuned for the Redmi Note 13 4G NFC
(Xiaomi codename `sapphiren`). Camera profile derived from the HAL dump in
`OneeCam.txt`.

Package: `com.onecam.sapphiren` · minSdk 30 · targetSdk 34

## Build via GitHub Actions

Only the workflow is needed to produce a sideloadable APK:

1. Push this folder to a GitHub repo (default branch `main`).
2. Actions → **Build OneCam APK** → **Run workflow** (or push to `main`).
3. Download artifacts:
   - `OneCam-sapphiren-debug.apk`
   - `OneCam-sapphiren-release.apk` (+ `SHA256SUMS.txt`)

Install:

```bash
adb install -r OneCam-sapphiren-release.apk
```

## Local build

```bash
./gradlew assembleDebug
# output: app/build/outputs/apk/debug/app-debug.apk
```

Local rig (same toolchain assumptions as CI):

```bash
scripts/tools env
scripts/tools verify
scripts/tools build            # debug + release into dist/
scripts/tools build debug
```

If `gradlew` is missing, gradle 8.9 can generate it:

```bash
gradle wrapper --gradle-version 8.9 --distribution-type bin
```

## Device configuration (sapphiren)

Source of truth: `OneeCam.txt` (camera HAL dump) → `DeviceProfile.kt`.

| Role    | camera2 id (HAL) | Full-res | Lens  | Notes |
|---------|------------------|----------|-------|-------|
| Back main | `legacy/0` (`"0"`) | 4000×3000 | f/1.7, 5.31mm | flash, main camera |
| Front   | `legacy/1` (`"1"`) | 2304×1728 | f/2.4, 3.26mm | no flash |
| Ultra-wide | `legacy/2` (`"2"`) | 3264×2448 | f/2.2, 1.65mm | 0.5× |
| Aux | `legacy/3..6` | — | — | macro / depth / aux (unused) |

Applied in `DeviceProfile.kt`:

- **Responsive main-camera selectors** — pick the physical id directly (`0` back,
  `1` front, `2` ultra-wide), fall back to `LENS_FACING` if ids change.
- **Resolution** — preview/JPEG target 4000×3000 with
  `FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER` (matches HAL `activeArraySize`).
- **Video** — UHD→SD ordered quality, `lowerQualityOrHigherThan(SD)` fallback.
- **Slow-mo** — HD + `upperQualityThan(HD)`, mapped to the HAL high-speed
  configs (`1280×720@120`, `720×480@120`, `640×480@120`).
- **RAW** — enabled when `REQUEST_AVAILABLE_CAPABILITIES_RAW` is present
  (present on ids 0/1/2 in the dump).
- **Flash/torch** — gated on `FLASH_INFO_AVAILABLE`; torch hidden on front.
- **Zoom** — up to `SCALER_AVAILABLE_MAX_DIGITAL_ZOOM` (10× per dump).

`scripts/check_device_profile.sh` asserts the profile still matches the dump;
CI runs it before building.

## Features

- Photo (JPEG q100, MAXIMIZE_QUALITY), Video (4K/1080p/720p), Portrait, Night,
  Macro, Slow-mo, RAW toggle.
- 0.5× / 1× / 2× / 3× / 5× / 10× zoom pills.
- Torch toggle, front/back flip.
- iOS Liquid Glass UI: translucent chips with hairline + specular highlight,
  accent palette swatches (Natural/Amber/Rose/Violet/Teal/Ice), floating
  mode carousel, glass shutter.

## Project layout

```
app/src/main/java/com/onecam/sapphiren/
  DeviceProfile.kt        HAL-derived camera ids, sizes, quality selectors
  Models.kt               Lens / CaptureMode enums
  MainActivity.kt         permission gate + Compose host
  camera/CameraController.kt   CameraX binding, capture, record, zoom, torch
  ui/CameraScreen.kt      Liquid Glass viewfinder UI
  ui/CameraViewModel.kt   state bridge
  ui/GlassSurface.kt      glass chip/surface primitives
  ui/theme/               colors, palettes, theme
app/src/test/java/com/onecam/sapphiren/DeviceProfileTest.kt
scripts/check_device_profile.sh   git-dump + source guards
scripts/check_sources.py          brace/import/manifest guards
scripts/tools                     local build rig
scripts/install.sh                adb install helper
```

## What the workflow does

1. Checkout, JDK 17, Android SDK 34, Gradle 8.9 (cached).
2. Optional release keystore from secrets (`docs/SIGNING.md`).
3. Profile checks + source guards (fails fast on drift).
4. `lintDebug` (non-blocking), `testDebugUnitTest`.
5. `assembleDebug` + `assembleRelease`.
6. Renames APKs, writes `SHA256SUMS.txt`, uploads artifacts.

Local checks running without a JVM:

```bash
scripts/tools verify        # profile dump + source guards
```

A full APK build needs a JDK 21 + Gradle 8.9 + Android SDK 34; CI provides all
three, so push to `main` is the shortest path to an APK.


## UI notes

Android has no realtime backdrop blur on arbitrary content for this device, so
`GlassSurface` stacks translucent fills + hairline border + inner highlight to
approximate the iOS glass look.
