# LibreStrike
Open-source first-person shooter like CS2

## Android

The Android build is the primary target. Pushes and pull requests to `main` build
a debug APK automatically. You can also start the **Android build** workflow
manually from the repository's Actions tab.

To build locally, install Android Studio / Android SDK (API 35), then run:

```sh
./gradlew :android:assembleDebug
```

In GitHub, download `LibreStrike-debug` from the completed workflow run's
**Artifacts** section. The artifact is retained for 14 days.

On Android, use the left side of the screen to move, the right side to look, the
right button to fire, and the bottom HUD buttons to open the arsenal, switch or
throw grenades, and reload. The upper-right menu button returns to the menu.
Select Terrorists or Counter-Terrorists in the main menu; Molotov is exclusive
to Terrorists and Thermite to Counter-Terrorists. Sensitivity and graphics
settings are saved on the device.

The arsenal includes AKR, AWP, G22, Zeus, Deagle, M16, M4, M4A1, SM1014, FABM,
M60, AKR12, Famas, and SPAS. HE, Flash, and Smoke grenades are available to both
sides.

For desktop testing, WASD moves, Space jumps, mouse looks, left-click fires,
R reloads, B opens the arsenal, T switches grenades, G throws one, and Escape
returns to the menu.
