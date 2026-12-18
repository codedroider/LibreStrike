All 3D map models are stored in the /maps/ directory in .glb format.

Current Map List and Mode Assignments:

1. assault.glb
Type and Inspiration: Remake of the classic cs_assault map (Counter-Strike).
Game Modes: Classic 5v5, Team Deathmatch (TDM).
Features: Enclosed warehouse with an adjacent outdoor area, multi-level walkways, and ventilation shafts.

2. dust2.glb
Type and Inspiration: Remake of the classic de_dust2 map (Counter-Strike).
Game Modes: Competitive 5v5, Bomb Defusal (Defuse Scenario).
Features: Balanced three-lane layout (Mid, Long A, B Tunnels) with two bomb sites.

3. mirage2x2.glb
Type and Inspiration: Cut-down version of the Mirage map (Allies 2v2 format).
Game Modes: Allies (2v2).
Features: Compact layout with only one active bomb site and part of Mid for fast-paced 2v2 rounds.

4. sakura.glb
Type and Inspiration: Japanese-themed map inspired by Standoff 2.
Game Modes: 5v5 Bomb Defusal (Defuse Scenario).
Features: Stylized location with cherry blossom trees and traditional architecture, designed specifically for bomb defusal matches.

5. sandyards.glb
Type and Inspiration: Sandy courtyard arena (similar to Sand Yards from Standoff 2).
Game Modes: Team Deathmatch (TDM), Arms Race.
Features: Small, symmetrical or semi-symmetrical map with plenty of cover, built for fast respawn modes and weapon progression.

6. trainingoutside.glb
Type and Inspiration: Outdoor training ground (Training Outside).
Game Modes: Training / Practice, Team Deathmatch (TDM), Arms Race.
Features: Open area for weapon testing, target practice, and casual respawn modes (TDM and Arms Race).

Planned Maps (In Development / Not Yet in Repository):

- Dedicated 1v1 Duel maps (e.g., aim_map style or closed arenas).
- Additional maps for Allies (2v2) and Bomb Defusal modes.

Important Instructions for AI Agent:

- Always use the exact filenames listed above (assault.glb, dust2.glb, mirage2x2.glb, sakura.glb, sandyards.glb, trainingoutside.glb) when loading assets from /maps/.
- Strictly bind each map only to its assigned game mode playlists listed above when configuring spawn logic and match rules.
- Keep in mind that dedicated maps for 1v1 Duels and some other modes are not yet in the repository; the map loader architecture must support easily adding new .glb files in the future.
