# Grainy

A film camera for Android. Pick a film stock, and the viewfinder becomes that film: grain, halation, light leaks and colour, all live. Every shot is developed on the GPU with the same shader you were looking through, then saved to `Pictures/Grainy`.

## Film stocks

25 films in six groups. Each film comes loaded in its own camera, so switching film changes the screen's material, the viewfinder's shape and markings, and the shutter. The tabs above the shelf jump between groups.

| Group | Films |
|---|---|
| Colour | Golden 200 (warm, soft), Pacific 160 (pastel, cool), Velour 400 (portrait, gentle skin), Verdant 400 (everyday, green, punchy), Saffron 100 (seventies reds), Harbour 800 (night, neon, heavy grain), Attic 200 (expired, magenta, faded) |
| B&W | Noir 400 (punchy), Silver 100 (fine grain, smooth), Grit 3200 (pushed, crushed), Sepia 125 (toned print), Ghost 200 (infrared glow) |
| Slide | Chroma 50 (vivid, crisp), Vista 64 (deep skies, warm reds), Cross 100 (cross-processed) |
| Cine | Cine 800 (tungsten, red halation), Daylight 250 (teal and orange), Bypass 500 (bleach bypass) |
| Instant | Instant 600 (faded, dreamy), Ash 640 (black-and-white instant), Sunburnt 600 (expired, orange). All print square in a white border. |
| Toy | Throwaway 400 (disposable, leaks), Bloom 120 (square plastic medium format), Pinhole 100 (no lens, deep vignette), Redscale 50 (loaded backwards) |

## Shooting

- Swipe the shelf to change film, or tap a group. The look cross-fades.
- Tap to focus, pinch to zoom, or tap the `.5 · 1 · 2` stops.
- Press the shutter, or either volume key.
- **Drive** (the slider above the shutter):
  - **SINGLE**: one frame per press.
  - **BURST**: hold the shutter and it keeps firing, up to 20 frames. The count shows on the shutter.
  - **TIMER**: 3 or 10 seconds (tap TIMER again to switch). A big countdown fills the finder, the ring drains and it beeps. Press again to call it off.
  - **DOUBLE**: the first frame stays over the viewfinder as a ghost. Line up the second and both are developed on one picture. Tap the caption to discard the first frame.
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
