t.md - Terrorist (T) Equipment and Arsenal

All weapon 3D models are stored in /weapons/guns/ in .glb format.
All grenade 3D models are stored in /weapons/grenades/ in .glb format (fallback to /weapons/ if needed).

Starting Loadout (Default):
- knife.glb (Melee, free starter)
- g22.glb (Default starter pistol, semi-auto, 20/120 ammo, free)
- Kevlar Vest + Helmet (Buyable armor, no 3D model)
- C4 Explosive (Assigned to one random T player at round start in Bomb Defusal / Allies)

Pistols:
- g22.glb (G22, starter pistol, 20/120 ammo, shared with CT)
- deagle.glb (Desert Eagle, heavy pistol, high damage, 7/35 ammo, shared with T)

SMGs:
- uzi.glb (Uzi, T high fire-rate compact SMG, high mobility, 32/128 ammo)
- p90.glb (P90, high capacity SMG, 50/100 ammo, shared with CT)

Rifles:
- akr.glb (AKR, main T automatic rifle, high damage, one-tap headshot, 30/90 ammo)

Sniper Rifles:
- awp.glb (AWP, heavy bolt-action sniper rifle, one-shot kill to body/head, 5/30 ammo, shared with CT)

Shotguns:
- mallard.glb (Mallard, T double-barrel / hunting shotgun, high close-range burst damage, 2/24 ammo)
- sm1014.glb (SM1014, semi-auto tactical shotgun, 7/32 ammo, shared with CT)

Grenades (Max 4 total per player):
- he.glb or he2.glb (HE Grenade — explosive fragmentation grenade, max 1; visual style selectable between he.glb and he2.glb in Settings)
- flash.glb (Flashbang — blinds players looking at explosion, max 2)
- smoke.glb (Smoke Grenade — creates smoke screen, extinguishes fire, max 1)
- molotov.glb (Molotov — creates fire zone on impact, T exclusive, max 1)

Special Objective Item (Bomb Defusal / Allies):
- C4 Explosive: Planted at active bomb sites. Explosion radius covers 1/4 of the map around the planted location. Can be defused by CTs in 5 seconds (with Defuse Kit) or 10 seconds (without).

Important Note for AI Agent:
- Only use the exact .glb filenames listed above. Do not reference unimplemented weapon or grenade models.
- Kevlar Armor has NO 3D model — implement it purely as player state values / HUD icons without loading any .glb file.
- Respect the user's Settings preference when selecting the 3D model for HE Grenade (he.glb vs he2.glb).
