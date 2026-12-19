logic.md - Shooting, Recoil, Spread, and Grenade Mechanics

1. Asset Loading & Weapon Registry:
- Load gun models strictly from /weapons/guns/ using exact filenames:
  knife.glb, g22.glb, deagle.glb, uzi.glb, p90.glb, famas.glb, m4.glb, akr.glb, awp.glb, sm1014.glb, spas.glb, mallard.glb.
- Load grenade models from /weapons/grenades/ (or /weapons/ if stored at root) using exact filenames:
  he.glb, he2.glb, flash.glb, smoke.glb, incendiary.glb, molotov.glb.
- Non-Model Items (No .glb files): Defuse Kit, Kevlar Vest, and Helmet have NO 3D models. Handle them purely via player state flags (hasDefuseKit, armorValue, hasHelmet) and UI/HUD indicators; never attempt to load a .glb asset for them.
- HE Grenade Style Setting: Add a setting in Game Settings ("HE Grenade Style": Style 1 = he.glb, Style 2 = he2.glb). Both share identical gameplay stats; only the 3D model changes.
- Always implement safe null/error fallbacks when loading .glb models so missing meshes or nodes never crash the app on startup.

2. Core Shooting System:
- Use hitscan raycasting from camera center / crosshair (multi-pellet spread raycast for shotguns: sm1014, spas, mallard).
- Hitbox multipliers: Head (4.0x), Chest/Arms (1.0x), Stomach (1.25x), Legs (0.75x).
- Melee (knife.glb): Short-range raycast/sphere check with primary slash and secondary heavy stab.

3. Recoil Multipliers & Per-Weapon Profiles (Baseline = 1.0x):
- Base Recoil Unit = 1.0 (calibrated to m4.glb). Multiply base vertical kick, horizontal sway, and recovery time by these weapon multipliers:
  - knife.glb: Recoil 0.0x (Melee only, no camera kick)
  - g22.glb: Vertical 0.6x | Horizontal 0.3x | Recovery 0.25s (Fast reset, accurate tapping)
  - deagle.glb: Vertical 2.4x | Horizontal 0.8x | Recovery 0.65s (Heavy upward kick, slow reset, punishes spamming)
  - uzi.glb: Vertical 0.65x | Horizontal 0.75x | Recovery 0.30s (Low vertical climb, noticeable side-to-side jitter at high RPM)
  - p90.glb: Vertical 0.7x | Horizontal 0.6x | Recovery 0.35s (Very controllable spray, low kick)
  - famas.glb: Vertical 0.9x | Horizontal 0.7x | Recovery 0.38s (Lower kick in 3-round burst; moderate spray in full-auto)
  - m4.glb: Vertical 1.0x | Horizontal 0.8x | Recovery 0.40s (Standard baseline recoil, predictable T-shaped spray)
  - akr.glb: Vertical 1.45x | Horizontal 1.25x | Recovery 0.50s (Strong vertical kick on first 4 shots, wide horizontal sway in sustained spray)
  - awp.glb: Vertical 3.0x | Horizontal 0.5x | Recovery 0.85s (Massive single-shot camera punch, resets during bolt-action cycle)
  - sm1014.glb: Vertical 1.8x | Horizontal 0.6x | Recovery 0.45s (Heavy semi-auto kick per shell, 8 pellets per shot)
  - spas.glb: Vertical 2.1x | Horizontal 0.5x | Recovery 0.55s (Stronger pump/heavy kick, tighter pellet spread, 9 pellets per shot)
  - mallard.glb: Vertical 2.6x | Horizontal 0.7x | Recovery 0.60s (Extreme close-range recoil, 12 pellets per shot, 2-shell capacity)

4. Spread & Stance Modifiers:
- Total Spread = (Base_Spread + Firing_Inaccuracy) * Stance_Multiplier + Movement_Penalty + Jumping_Penalty.
- Stance Multipliers:
  - Standing Still: 1.0x spread | 1.0x recoil
  - Crouching: 0.80x spread | 0.85x recoil
  - Walking (Shift/Slow walk): 1.6x spread (Rifles/Snipers), 1.15x spread (Pistols/SMGs)
  - Running (Full speed): 3.5x spread (Rifles), 6.0x spread (AWP), 1.5x spread (Pistols/SMGs/Shotguns)
  - Jumping / Mid-Air: 8.0x spread across all weapons
- Scoped Rifle Modifier (awp.glb):
  - Scoped + Standing Still: 0.05x base spread (pinpoint accuracy)
  - Unscoped (No-scope): 5.5x base spread

5. Grenade Throwing Mechanics, Trail & Physics:
- Pull-Pin & Release Flow:
  - Pressing/holding the Throw button pulls the safety pin (plays pin-pull animation/sound) and readies the grenade.
  - The fuse timer does NOT start while holding the pin in hand; it starts immediately upon release.
  - Releasing the button spawns the physical grenade projectile slightly in front of the player camera with initial velocity along the camera forward vector + slight upward pitch offset.
  - Switching to another weapon while holding a pulled pin cancels the throw safely without consuming the grenade.
- No Pre-Throw Trajectory Preview (Motion Trail Only):
  - Do NOT draw any predictive aiming arc or trajectory preview line before throwing in ANY game mode (including Training).
  - Instead, render a dynamic 3D ribbon/motion trail behind the thrown grenade projectile in flight (similar to the player cube trail in Geometry Dash or classic CS grenade trails).
  - The trail follows the grenade's exact path behind it, tapers off and fades out smoothly over ~0.5s - 0.8s, and uses subtle team/grenade color tinting (e.g., red/orange for HE/Molotov/Incendiary, white/grey for Smoke, light blue/white for Flashbang).
- Three Throw Strengths (Mobile HUD Buttons or Tap/Hold Modes):
  - Primary Throw (Full Overhand): 1.0x throw force (long distance, high arc, standard fire button release).
  - Medium Throw: 0.65x throw force (mid-range over walls/boxes).
  - Secondary Underhand Toss: 0.35x throw force (short drop right in front of the player or around tight corners).
  - Player Velocity Inheritance: Add a fraction (~0.5x) of the player's current movement velocity to the grenade's launch velocity (running forward throws farther; moving backward shortens the throw).
- Collision, Bouncing & Surface Physics:
  - Use continuous sphere/capsule collision detection (or sub-stepped raycasts) against map geometry (.glb colliders) so fast grenades never tunnel through walls or floors.
  - Bounce Physics: Reflect velocity off surface normals with restitution (bounciness ~0.45) and friction damping (~0.75) on each bounce, plus angular spin rotation in mid-air.
  - Player Impact: Hitting an enemy or teammate deals minor impact damage (1-2 HP) and bounces the grenade back with heavy velocity loss.
- Detonation & Per-Grenade Effects:
  - he.glb / he2.glb (HE Grenade): Fuse timer 1.5s after release. Deals radial explosion damage (max ~98 HP unarmored, ~57 HP with Kevlar) with distance falloff and wall occlusion check.
  - flash.glb (Flashbang): Fuse timer 1.5s after release. Applies white-screen blindness + ringing audio effect to players with line-of-sight; duration scales by distance and angle to crosshair (full blind when looking directly at flash, brief blind when turned away).
  - smoke.glb (Smoke Grenade): Fuse starts only after the grenade comes to rest (velocity near zero) on the ground, then pops after 0.5s. Deploys a volumetric/billboard smoke cloud blocking vision for 18s. Immediately extinguishes active molotov.glb / incendiary.glb fire zones within its radius and prevents fire from spreading inside smoke.
  - molotov.glb / incendiary.glb (Fire Grenades): Shatters immediately on contact with flat/walkable ground surfaces (slope < 45 degrees), bouncing off steep walls. Has a 2.0s mid-air failsafe timer (explodes harmlessly in mid-air if thrown too high without hitting ground). Creates a spreading ground fire zone for 7s that deals rapid tick damage (~40 HP/sec) to anyone standing inside.

6. Important Instructions for AI Agent:
- Store all weapon and grenade stats, throw forces, fuse timers, recoil multipliers, and spread modifiers in a single centralized config file mapped directly to the exact .glb filenames.
- Ensure mobile touch controls allow smooth drag-down recoil control while holding the shoot button, and provide clear HUD buttons for Primary Throw and Underhand Toss when a grenade is equipped.
- NEVER launch an Android emulator or UI tests in GitHub Actions / CI.
