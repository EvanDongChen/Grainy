# Grainy

A film camera for Android. Pick a film stock, and the viewfinder becomes that film: grain, halation, light leaks and colour, all live. Every shot is developed on the GPU with the same shader you were looking through, then saved to `Pictures/Grainy`.

## Film stocks

Each film comes loaded in its own camera. Switching film changes the screen's material, the viewfinder's shape and markings, and the shutter.

| Stock | ISO | Character | Camera |
|---|---|---|---|
| Golden | 200 | Warm, soft, fine grain | Sunny 35 point-and-shoot |
| Pacific | 160 | Pastel, cool, airy | Tide Mini pocket camera |
| Noir | 400 | Black and white, punchy | Range M rangefinder (leather) |
| Cine | 800 | Tungsten, red halation | Super 8 cine camera (brushed metal) |
| Chroma | 50 | Slide film, vivid, crisp | Chroma SLR (leather) |
| Instant | 600 | Faded and dreamy | Instant 600: square prints in a white border |
| Throwaway | 400 | Disposable: green cast, leaks, grit | Snap & Go single-use, tiny finder |

## Shooting

- Swipe the canister shelf to change film. The look cross-fades.
- Tap to focus, pinch to zoom, or tap the `.5 · 1 · 2` stops.
- Press the shutter, or either volume key.
- **DATE** burns the orange seven-segment date into the corner.
- The thumbnail develops like an instant print. Tap it to open the photo.
- **Tune** (sliders icon): strength, grain, fade and warmth for the loaded film, saved per film.
- **Darkroom** (photo icon): develop any photo from your gallery on any film. Hold the picture to compare it with the original. The date stamp uses the day the photo was taken.

## Install on your phone

Open https://github.com/EvanDongChen/Grainy/raw/feature/retro-camera/apk/Grainy.apk on the phone and install it.

## Build and install

Needs JDK 17 and the Android SDK (platform 35). The phone must run Android 13 or later.

```sh
./gradlew assembleRelease        # app/build/outputs/apk/release/app-release.apk
adb install -r app/build/outputs/apk/release/app-release.apk
```

Use the release build on a phone; Compose debug builds are noticeably less smooth.

## How it works

- `film/FilmShader.kt` holds one AGSL shader: chromatic aberration, halation and bloom, white balance, S-curve, split toning, fade, light leak, vignette, and two-octave grain that re-rolls at 24 fps.
- The viewfinder is a TextureView-backed `PreviewView` with that shader applied as a `RenderEffect`.
- `film/FilmProcessor.kt` renders the captured frame through the same shader with `HardwareRenderer` (off-screen), stamps the date and writes to MediaStore.
