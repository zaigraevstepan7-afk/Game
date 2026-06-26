# Neon Bird — OnePlus Watch 4 (Wear OS)

A polished **one-tap Flappy game** built for the round screen of the OnePlus
Watch 4 (Wear OS 5). Tap anywhere to flap through the neon pipes.

## Play
- On the home / game-over screen, **tap a difficulty pill** (ЛЕГКО / СЛОЖНО /
  НЕВОЗМОЖНО) to start a run at that level.
- During play, **tap to flap**. Thread the gaps; hitting a pipe or the ground
  ends the run.
- High score is saved **per difficulty** and shown on each pill.
- **Swipe right** to exit to the watch face.

Difficulty only changes the scroll speed and gap size — the bird's control
(gravity + flap strength) stays identical, so it always feels fair.

## Design
- Parallax neon night sky: gradient backdrop, twinkling stars and a scrolling
  city skyline silhouette, with a glowing scrolling ground strip.
- A glowing bird that tilts with its velocity and flaps its wing.
- Real bloom glow (`BlurMaskFilter`), neon text, particle bursts on flap, score
  and crash.

## Tech
- 100% Kotlin, single custom `View` (`FlappyView`) with a `Choreographer`-driven
  delta-time loop rendering on `Canvas` — no game engine.
- Minimal deps: `androidx.core`, `androidx.wear` (swipe-to-dismiss).
- `minSdk 30`, `targetSdk 34`, designed for a 466×466 circular display.

```
app/src/main/java/com/onetap/watch/
  MainActivity.kt   # hosts the game, swipe-to-dismiss to exit
  FlappyView.kt     # the whole game: loop, physics, render, difficulty, scores
  Difficulty.kt     # ЛЕГКО / СЛОЖНО / НЕВОЗМОЖНО
  Palette.kt        # neon colours
  Prefs.kt          # high-score + difficulty persistence
  Haptics.kt        # vibration feedback
```

## Building
Needs the **Android SDK** (Android Studio). Open the project, then:
```
./gradlew assembleDebug
# app/build/outputs/apk/debug/app-debug.apk
```

## Installing on the OnePlus Watch 4
1. Watch: **Settings → About → Build number** → tap 7× (Developer options),
   enable **Wireless debugging**.
2. From a computer:
   ```
   adb pair <watch-ip>:<pair-port>      # code shown on the watch
   adb connect <watch-ip>:<port>
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
3. Launch **Neon Bird** from the watch app list.

## Publishing to Google Play
See **[PUBLISHING.md](PUBLISHING.md)** for the full Wear OS publishing checklist
(developer account, release signing, building the `.aab`, store assets, Wear OS
requirements and testing tracks).
