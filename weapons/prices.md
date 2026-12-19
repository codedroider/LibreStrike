prices.md - Economy, Weapon Prices, and Kill Rewards

> In TDM (5v5), all weapons are free and available to select without cash.
> 
> In Duels, a random weapon loadout is assigned each round, and both sides receive the exact same weapons.

1. Starting Money & Limits:
- Starting Cash (Pistol Round): $800 (Competitive 5v5 / Allies 2v2)
- Max Cash Limit: $16,000
- Buy Zone & Timer: Players can buy equipment only inside their team's spawn zone during the first 20 seconds of a round.
- Casual Modes (Team Deathmatch / Arms Race): Weapons are free (no cash required); Arms Race progresses automatically on kills.

2. Weapon Prices (Mapped to /weapons/guns/):

Melee & Starter Pistols:
- knife.glb: $0 (Free default)
- g22.glb: $0 (Free default starter pistol; $200 if re-bought)

Pistols:
- deagle.glb: $700

SMGs:
- uzi.glb: $1,050 (T exclusive)
- p90.glb: $2,350 (Shared CT/T)

Rifles:
- famas.glb: $2,050 (CT exclusive)
- m4.glb: $3,100 (CT exclusive)
- akr.glb: $2,700 (T exclusive)

Sniper Rifles:
- awp.glb: $4,750 (Shared CT/T)

Shotguns:
- mallard.glb: $1,100 (T exclusive)
- sm1014.glb: $2,000 (Shared CT/T)
- spas.glb: $1,800 (CT exclusive)

3. Grenades & Utility (Mapped to grenade .glb models & model-less gear):
- flash.glb (Flashbang): $200 (Max 2, Shared CT/T)
- smoke.glb (Smoke Grenade): $300 (Max 1, Shared CT/T)
- he.glb / he2.glb (HE Grenade): $300 (Max 1, Shared CT/T; model chosen in Settings)
- molotov.glb (Molotov): $400 (Max 1, T exclusive)
- incendiary.glb (Incendiary Grenade): $500 (Max 1, CT exclusive)
- Kevlar Vest (no 3D model): $650
- Kevlar Vest + Helmet (no 3D model): $1,000 ($350 upgrade if Kevlar is undamaged)
- Defuse Kit (CT only, no 3D model): $400 (Reduces C4 defuse time from 10s to 5s)

4. Kill Rewards (Cash per Elimination):
- knife.glb: $1,500
- Shotguns (mallard.glb, sm1014.glb, spas.glb): $900
- SMGs (uzi.glb, p90.glb): $600
- Pistols & Rifles (g22.glb, deagle.glb, famas.glb, m4.glb, akr.glb): $300
- Grenade Kill (he.glb, he2.glb, molotov.glb, incendiary.glb): $300
- Sniper Rifle (awp.glb): $100

5. Round End & Objective Rewards (Bomb Defusal / Allies):
- Round Win (Elimination / Time Expired): $3,250
- Round Win (C4 Detonation / C4 Defusal): $3,500
- Bomb Plant Bonus (T team, even if round is lost): +$800
- Individual C4 Plant / Defuse Bonus: +$300 to the player
- Round Loss Streak Bonus:
  - 1st consecutive loss: $1,400
  - 2nd consecutive loss: $1,900
  - 3rd consecutive loss: $2,400
  - 4th consecutive loss: $2,900
  - 5th+ consecutive losses: $3,400 (Max loss bonus)

6. Important Instructions for AI Agent:
- Load all item prices and kill rewards from a centralized economy config mapped directly to the exact .glb filenames (and state flags for model-less gear like Defuse Kit and Kevlar).
- Enforce team restrictions (CT vs T) and current player cash balance before allowing purchases in the Buy Menu.
- NEVER launch an Android emulator or UI tests in GitHub Actions / CI.
