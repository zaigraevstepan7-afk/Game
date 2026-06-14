# One-Tap Arcade — OnePlus Watch 4 (Wear OS)

A tiny collection of **four one-tap mini-games** built for the round screen of
the OnePlus Watch 4 (Wear OS 5). Everything is controlled with a single tap
anywhere on the display — perfect for a watch.

## Games

| Game | How to play |
|------|-------------|
| 🛰 **Orbit** | A dot circles the planet. **Tap to flip your spin** and dodge the spikes growing inward from the rim. Every dodge scores. |
| 🐤 **Flappy** | **Tap to flap** upward and thread the gaps between the pillars. |
| 🧱 **Stack** | A block slides side to side. **Tap to drop it** in line — overhang gets sliced off. Hit dead-centre for a *perfect*. |
| 🎯 **Reaction** | A pointer sweeps the dial. **Tap the instant it crosses the target.** It shrinks and speeds up every hit. |

- High score per game is saved and shown on the menu tile and start card.
- Haptic feedback on score, new record and game over.
- **Swipe right** during a game to return to the menu (standard Wear gesture).

## Tech

- 100% Kotlin, no game engine — a single `Choreographer`-driven, delta-time game
  loop rendering with `Canvas`.
- `GameView` is the shared base (loop, state machine, HUD, start/over cards,
  score persistence, haptics); each game subclasses it.
- Minimal dependencies: `androidx.core` and `androidx.wear`
  (`SwipeDismissFrameLayout`).
- `minSdk 30`, `targetSdk 34`, designed for a 466×466 circular display.

## Project layout

```
app/src/main/java/com/onetap/watch/
  MainActivity.kt      # launcher menu host
  MenuView.kt          # 2x2 neon game grid
  GameActivity.kt      # hosts one game, swipe-to-dismiss back to menu
  GameView.kt          # shared base: loop, states, overlays
  Palette.kt           # shared neon colours + game ids
  Prefs.kt             # high-score persistence
  Haptics.kt           # vibration helper
  games/
    OrbitGame.kt
    FlappyGame.kt
    StackGame.kt
    ReactionGame.kt
```

## Building

You need the **Android SDK** (via Android Studio Hedgehog+ or command-line
tools). It is **not** required to be committed — set it up locally:

1. Open the project in Android Studio, or create `local.properties` with:
   ```
   sdk.dir=/path/to/Android/sdk
   ```
2. Build the debug APK:
   ```
   ./gradlew assembleDebug
   ```
   Output: `app/build/outputs/apk/debug/app-debug.apk`

## Installing on the OnePlus Watch 4

1. On the watch: **Settings → About → Build number** → tap 7× to enable
   Developer options, then enable **ADB debugging** / **Wireless debugging**.
2. Pair over Wi-Fi:
   ```
   adb pair <watch-ip>:<pair-port>      # use the code shown on the watch
   adb connect <watch-ip>:<port>
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
3. Launch **One-Tap Arcade** from the watch app list.
