LibreStrike - Project Rules for AI Agents

General Information
- Game Title: LibreStrike
- Package Name: io.github.codedroider.librestrike
- Engine and Stack: libGDX (Java 17), Gradle.
- Platforms: Android, iOS, and Desktop (Windows, Linux, macOS) via LWJGL3. No dedicated servers.
- Game Modes: Local Area Network (LAN over Wi-Fi/Ethernet using UDP/TCP or KryoNet) and offline play with bots.
- Languages: RU/EN.

Module Structure
- core/: Contains all main game logic, including the 3D scene (ModelBatch, PerspectiveCamera), movement and shooting physics, bot AI, LAN networking layer, UI, and controls.
  IMPORTANT: Importing platform-specific classes (android.*, iOS RoboVM, or desktop LWJGL3 classes) inside the core/ module is strictly forbidden. Use cross-platform libGDX wrappers (Gdx.files, Gdx.input, Gdx.net, Gdx.preferences) instead.
- android/: Contains only the Android entry point (AndroidLauncher.java), Android resources, and AndroidManifest.xml.
- ios/: Contains the iOS entry point (RoboVM / MobiVM).
- lwjgl3/: Contains the Desktop entry point (Lwjgl3Launcher.java) for Windows, Linux, and macOS builds.

Technical Requirements
1. Zero Allocations in the Game Loop: Inside render() and update() methods, creating new objects with the new keyword (such as new Vector3(), new Ray(), new Matrix4()) is forbidden. Reuse pre-allocated class fields (e.g., tmpVec, tmpRay) to prevent Garbage Collector (GC) stutters on mobile devices.
2. Dual Input Support (Touch + Desktop):
   - Mobile: All player actions (movement, camera look, shooting, jumping, reloading, weapon switching) must be mapped to on-screen UI controls (Touchpad / ImageButton in Scene2D).
   - Desktop: Support standard WASD movement, Space to jump, R to reload, mouse look (with Gdx.input.setCursorCatched(true)), and left-click to shoot so the game can be tested on PC and played cross-platform over LAN.
3. Assets and Licensing: This project is strictly open-source. Do not use models, textures, or audio from CS2, Standoff 2, or any proprietary games. For prototypes, generate geometry in code (ModelBuilder) or use free CC0/MIT licensed assets.
