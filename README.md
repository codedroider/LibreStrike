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
right button to fire, the lower button to reload, and the upper button to jump.
