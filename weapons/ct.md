ct.md - Counter-Terrorist (CT) Equipment and Arsenal

All weapon 3D models are stored in /weapons/guns/ in .glb format.
All grenade 3D models are stored in /weapons/grenades/ in .glb format (fallback to /weapons/ if needed).

Starting Loadout (Default):
- knife.glb (Melee, free starter)
- g22.glb (Default starter pistol, semi-auto, 20/120 ammo, free — used temporarily until CT starter pistol is added)
- Kevlar Vest + Helmet (Buyable armor, no 3D model)
- Defuse Kit (Buyable utility, no 3D model — reduces bomb defuse time from 10s to 5s)

Pistols:
- g22.glb (G22, starter pistol, 20/120 ammo, shared with T)
- deagle.glb (Desert Eagle, heavy pistol, high damage, 7/35 ammo, shared with T)

SMGs:
- p90.glb (P90, high capacity SMG, 50/100 ammo, shared with T)

Rifles:
- famas.glb (FAMAS, CT burst/auto budget rifle, 25/90 ammo)
- m4.glb (M4, standard CT automatic rifle, 30/90 ammo)

Sniper Rifles:
- awp.glb (AWP, heavy bolt-action sniper rifle, one-shot kill to body/head, 5/30 ammo, shared with T)

Shotguns:
- sm1014.glb (SM1014, semi-auto tactical shotgun, 7/32 ammo, shared with T)
- spas.glb (SPAS-12, pump/auto heavy shotgun, 8/32 ammo, CT exclusive)

Grenades (Max 4 total per player):
- he.glb or he2.glb (HE Grenade — explosive fragmentation grenade, max 1; visual style selectable between he.glb and he2.glb in Settings)
- flash.glb (Flashbang — blinds players looking at explosion, max 2)
- smoke.glb (Smoke Grenade — creates smoke screen, extinguishes fire, max 1)
- incendiary.glb (Incendiary Grenade — creates fire zone on impact, CT exclusive, max 1)

Important Note for AI Agent:
- Only use the exact .glb filenames listed above. Do not reference unimplemented weapon or grenade models.
- Defuse Kit and Kevlar Armor have NO 3D models — implement them purely as boolean player state flags / HUD icons without loading any .glb file.
- Respect the user's Settings preference when selecting the 3D model for HE Grenade (he.glb vs he2.glb).
