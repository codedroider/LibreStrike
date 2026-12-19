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
to Terrorists and Incendiary to Counter-Terrorists. Sensitivity and graphics
settings are saved on the device.

The arsenal only lists weapons with models in `weapons/guns/`: Knife, G22,
Deagle, Uzi, P90, Famas, M4, AKR, AWP, SM1014, SPAS-12, and Mallard. Uzi, AKR,
and Mallard are Terrorist-only; Famas, M4, and SPAS-12 are Counter-Terrorist-only.
HE, Flash, and Smoke grenades are shared; Molotov is Terrorist-only and
Incendiary is Counter-Terrorist-only. Android packages these models from
`android/assets/weapons/`.

For desktop testing, WASD moves, Space jumps, mouse looks, left-click fires,
R reloads, B opens the arsenal, T switches grenades, G throws one, and Escape
returns to the menu.
