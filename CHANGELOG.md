# Changelog

## 1.8.5 - 2026-12-10

### Added
- New client option `ammunitionRulesPopup` under `[notifications]` in `config/jeg-client.toml` (default `true`). Set it to `false` and the "Server ammunition rules" pop-up never opens, on any server or world, including newly created ones. The rules are posted once in chat instead and acknowledged automatically.

### Fixed
- The "Server ammunition rules" pop-up now always closes with "Got it" or Esc. Before, it could not be dismissed when another mod opened a screen at the same time: the pop-up reopened over that screen every tick, and a pop-up left over from an earlier notice ignored "Got it". Now another mod's screen stays open and the pop-up comes back after it closes. Inventories, loading screens and screens that cannot be closed with Esc are never replaced.
- JEGN no longer replaces (redirects) the explosion knockback call in `ServerExplosion`. If another mod redirected the same call, the game crashed at startup with "Critical injection failure" in `VehicleExplosionMixin` (`jeg$limitImpulse`); this was reported with Carpet on Fabric. The knockback cap for players hit by enemy vehicle shells now adjusts the knockback value after NeoForge's explosion knockback event, so it works together with such mods.
- Vehicle passengers now keep their seats on every player's screen when someone else boards or leaves. Before, each client moved the remaining passengers into the first free seats, so a gunner whose pilot got out was shown in the pilot's seat, with the pilot's weapons and HUD and no reload readout for their own weapon, until they changed seat. On 26.4 this also happened to a player who changed seat as they boarded.

### Changed
- Set the mod version to `1.8.5`.

### Port to Minecraft 26.4
- New NeoForge 26.4 line, carried forward from NeoForge 26.3 with the same features and content. It builds against NeoForge `26.4.0.9-beta` with ModDevGradle `2.0.150` and GeckoLib `geckolib-neoforge-26.4:5.6-alpha-1`, and the jar is named `jegn-1.8.5+neoforge26.4.jar`. The resource pack format is `104.0`.
- Entity renderers, block entity renderers, menu screens and particle providers are now registered through NeoForge's client registries, which replace the old registration events.
- C4, claymores and TM-62 mines are fired from dispensers through data-driven dispense behaviors (`data/jeg/dispense_behavior/`), because 26.4 removed `DispenserBlock.registerBehavior`.
- The sonic ring, confetti, hit marker and popcorn particles still show nothing, as on the 26.x line before; 26.4 requires a provider for every particle type, so they now have one that spawns no particle.
- Menus that need a block position or the vehicle's slot count send it with `writeClientSideData`; container slots declare their section for 26.4's slot grouping.
- The first-person arm hiding for the rocket launcher and Typhoonee targets 26.4's renamed `submitPlayerArm`.
- The `/justEnoughGuns` commands use 26.4's own argument types (`IntegerArgument`, `DoubleArgument`, `BooleanArgument`, `StringArgument`) and build their tab-completion through `SuggestionProviders.serverOnly`. 26.4 rejects Brigadier's plain argument types and suggestion lambdas when it builds the command tree, and then no world can be loaded.
- Placed C4, claymores and TM-62 mines declare that their flight is simulated on both server and client, as vanilla TNT does. 26.4 development builds otherwise stop when a thrown or dispensed mine moves on the client.

### Verification
- Ran a real client with a temporary test hook (not included in the release), in a world whose saved ammunition rules state had been deleted, as in a new world. The pop-up opened on first join. Another screen opened over it stayed open for 20 ticks, and the pop-up came back when that screen closed. "Got it" closed it, also on a stale pop-up, and the server recorded the confirmation. After a rules change, a screen that kept reopening itself was left alone for 60 ticks and the pop-up opened once afterwards. With `ammunitionRulesPopup = false` no pop-up opened, the rules appeared in chat and the server recorded the confirmation.
- In the same run, blasts next to the player: an ordinary blast pushed the player 0.58 blocks/tick horizontally; a blast from an enemy vehicle shell was capped at 0.35 horizontal and 0.18 upward; a second shell in the same window added 0.00.
- On 26.4, the same pop-up and blast checks gave the same results, and all 27 JEGN mixins found their target classes in the running client.
- On 26.4, a second test hook spawned every JEGN entity type: all 33 have a renderer and the 5 mob types have their attributes. 14 particle types created a particle and the 5 listed above created none, as intended. The magazine loader, vehicle assembling table, vehicle charging station, attachment and vehicle screens opened. Holding attack with an assault rifle fired 10 shots, and three powered dispensers each placed one C4, claymore and TM-62.
- On 26.4, the vehicle fire check gave the same results as 26.3: the LAV-150 destroyed its target with 40 shells and the BMP-2 with 27, and every helicopter seat, including the Mi-28 gunner seat, showed its reload countdown in first and third person.
- On 26.4, the server configuration screen was captured in Chinese and in English.
- In a real client, a player moved to seat 1 of a Mi-28, then a husk boarded into seat 0 and left again. After each step the client showed the same seats as the server; before the fix it showed the player in seat 0 from the moment the husk boarded.
- Ran `gradlew build`.

## 1.8.4 - 2026-11-19

### Fixed
- Vehicle muzzle flashes and projectiles now leave from the barrel tip. On the LAV-150, the BMP-2 and the speedboat they spawned about 2.7 blocks above the barrel, because the stored muzzle position was offset by the turret and barrel twice. The HUD aim origin and the enemy AI aim origin use the same corrected point. The BMP-2 missile now launches from the roof launcher.
- Helicopter crews now see the reload countdown (e.g. "Reloading 4s") clearly in every view. In first person the pilot's countdown was only drawn small in the crowded upper-left corner of the sight HUD; it is now also shown in orange under the reticle while reloading. The Mi-28 gunner previously saw no ammo or reload readout unless zoomed in. The same readout now also appears for land vehicles in third person and for the speedboat gunner.
- Players who start tracking a vehicle after its crew took their seats (coming into range, rejoining, or a vehicle spawned with its crew already seated) now receive the seat assignments one tick after the vehicle appears. Before, their client fell back to boarding order, so for example a Mi-28 gunner could be shown the pilot's rocket pod and no reload countdown. In the 26.3 test this happened every time.
- **NeoForge:** holding a gun while seated at a vehicle weapon no longer hides the vehicle HUD. The gun HUD could cancel the crosshair layer before the vehicle HUD was drawn, leaving no sight, ammo or reload readout (always on 26.3 in testing). The vehicle HUD now draws first.

### Changed
- The 30mm AP shell (BMP-2 2A42) now deals 65 direct damage to vehicles. Damage to living targets stays at 25. Against a LAV-150 this goes from about 3.8 to about 14.6 damage per hit, so one 30-round magazine destroys it (27 head-on hits; previously more than 64 hits did not).
- Higher crafting yields, so vehicle ammunition is about as cost-effective as RPG rockets made from similar materials:
  - 20mm HE Shell: 16 → 36 per craft.
  - 30mm AP Shell: 24 → 30 per craft (one full 2A42 magazine).
  - Small Rocket (AH-6 70mm / Mi-28 80mm pods): 4 → 18 per craft.
- Set the mod version to `1.8.4` on all six maintained branches.

### Verification
- Ran a real client on all six branches with a temporary fire-test hook (not included in the release). The tester sat in the gunner seat and fired the real cannons. Muzzle positions matched the barrel tips, a head-on LAV-150 was destroyed by 27 30mm shells or 40 20mm shells, and the loaded recipes produced 36 / 30 / 18. During AH-6 and Mi-28 reloads, the countdown was visible in first and third person for every pilot weapon (fired empty from a full magazine, and a manual reload) and for the Mi-28 gunner. The pilot's first-person screenshots were checked for the orange countdown under the reticle, also with a gun in hand.
- Ran `gradlew build` on all six branches.

## 1.8.3 - 2026-11-18

### Fixed
- Added the missing crafting recipes for the **20mm HE Shell** (`jeg:small_shell`, LAV-150 cannon) and the **30mm AP Shell** (`jeg:autocannon_shell`, BMP-2 2A42 cannon). Both were registered as ammunition and listed in the Gunsmith Manual, but could not be crafted.
  - 20mm HE Shell ×16: shaped ` C ` / `GTG` / ` I ` — copper ingot, 2 gunpowder, TNT, iron ingot.
  - 30mm AP Shell ×24: shaped ` I ` / `CGC` / `CTC` — iron ingot, 4 copper ingots, gunpowder, TNT.
- Magazines that carry an ammo count but no ammo type, such as `/give @p jeg:rifle_extended_magazine[jeg:magazine_ammo_count=45]`, no longer show "Ammo type: Empty" and refuse to load. They now hold the magazine's standard round: Pistol Ammo for pistol/SMG magazines, Rifle Ammo for rifle/machine-gun magazines, and Shotgun Shells for shotgun magazines. An explicit `jeg:magazine_ammo_item` is still respected.

### Changed
- Rebalanced the BMP-2 30mm 2A42 cannon so that it behaves like an autocannon. It now fires automatically while the trigger is held:
  - Fire rate: 80 → 300 RPM (fire delay 15 → 4 ticks).
  - Damage per shell: 60 → 25. Raw burst DPS rises from 80 to 125, but vehicle flat armour reduction means the effective DPS against armour stays close to before.
  - Magazine: 8 → 30 shells (reload time unchanged at 3 s), so the cannon can sustain bursts.
  - Per-shell splash: explosion power 0.75 → 0.5 and blast damage 4 → 2.5, which limits splash damage and block damage at the higher fire rate.
  - The directly hit target's hurt cooldown is cleared after each shell, so damage invulnerability does not absorb the faster shots.
  - Estimated direct-fire time to kill (old → new): BMP-2 ≈23 s → ≈27 s, LAV-150 ≈22 s → ≈21 s, Mi-28 ≈14 s → ≈14 s, AH-6 ≈4.5 s → ≈3.4 s, truck ≈13 s → ≈10 s. Infantry wearing Tier VI ballistic armour and full Netherite armour now take about 3 shells (≈0.4 s) instead of being killed by 1 shell.
  - Enemy AI BMP-2s still fire single heavy rounds per attack cycle, so each AI cannon hit now deals 25 instead of 60.
- Set the mod version to `1.8.3`; the artifact is `jegn-1.8.3+neoforge26.3.jar`.

### Verification

- Compiled the module and started a dedicated server (`runServer`). It reached `Done` and loaded 161 → 163 JEG recipes. A temporary in-process check confirmed that the new recipes were loaded, the count-only magazine fallback works for every magazine family, an explicit ammo type is preserved, empty magazines stay empty, the count is clamped to capacity, and the 30mm stats are applied. Magazines built with `item replace … jeg:rifle_extended_magazine[jeg:magazine_ammo_count=45]`, with and without `jeg:magazine_ammo_item`, load as 45 rounds of Rifle Ammo. The temporary check is not included in the release.
- Ran `gradlew build`, including the existing vehicle damage/geometry, magazine-mode, raid-balance and explosion-shake checks.

## 1.8.2-hotfix1020 - 2026-10-20

### Fixed
- Fixed missing Phantom SMG textures by supplying both the animated texture and the item fallback used by gun rendering.

- Fixed the startup crash on NeoForge `26.3.0.95` / FancyModLoader `12.0.12` caused by the removed `ModConfig.Type.SERVER` field. Resolve the renamed `SYNCED` type at runtime, with `SERVER` support retained for earlier 26.3 loaders.
- Kept the existing `jeg-server.toml` filename and server-to-client configuration synchronization, so the global `config/jeg-server.toml` continues to be used.
- Included the recipe-map fix from commit `c999b73c`: build filtered recipe maps through `RecipeMap.create()` to preserve platform and mod initialization hooks. The Fabric-specific synchronized-serializer crash was not reproduced on NeoForge.

### Changed

- Set the mod version to `1.8.2-hotfix1020`; the artifact is `jegn-1.8.2-hotfix1020+neoforge26.3.jar`.
- This hotfix applies to the NeoForge 26.3 module only.

### Upgrading

- FML 12.0.8+ uses the world's `syncedconfig` directory instead of `serverconfig` for synchronized configuration overrides. If a world uses `serverconfig/jeg-server.toml`, copy that file to `syncedconfig/jeg-server.toml` when upgrading the loader. The global `config/jeg-server.toml` needs no rename or move.

### Verification

- Passed all 24 RecipeMap regression steps covering dedicated login, same-player reconnect, server restart, singleplayer, both ammunition modes, and reloads; checked all 14 controlled recipes, ordinary recipes, and client recipe books.
- Repeated all 18 dedicated-server recipe steps with the combined `1.8.2-hotfix1020` source snapshot, including the config compatibility fix. Verified the delivered JAR's classes and resource contents against the independently built snapshot; the mixin JSON differs only in formatting.
- Passed `gradlew.bat clean build`, including all existing magazine-mode, vehicle geometry/damage, explosion-shake, and raid-balance checks.
- Executed the production config-type resolver against FML `12.0.0` and `12.0.12`; both `SERVER` and `SYNCED` paths passed.
- Started the NeoForge `26.3.0.7-beta` dedicated server, reached `Done`, loaded 161 JEG recipes, and stopped it normally.
- Launched the packaged JAR on production NeoForge `26.3.0.95` / FML `12.0.12` with GeckoLib `5.5.7`, then joined a disposable singleplayer world. Confirmed that `syncedconfig/jeg-server.toml` overrides the global configuration: `magazineFeedEnabled = false` loaded direct-feed mode and 151 JEG recipes.
- Verified the packaged version is `1.8.2-hotfix1020`. Full gameplay regression testing was not performed; existing GeckoLib animation parsing warnings remain outside this hotfix.

## 1.8.2 - 2026-10-07

### Added

#### Combat-career advancement system

- Added a complete survival progression guide in Minecraft's native advancement screen, organized into four chapters: **Ready for Action**, **Front-line Experience**, **Special Operations**, and **Steel and Expeditions**. This branch has **73 visible nodes** and **54 core objectives**.
- **Ready for Action:** learn recipes, craft a gun and compatible ammunition, load magazines, reload, land aimed hits, and defeat a first gunner. Related routes teach ballistic protection, weapon repair/cooling, attachments, magazine logistics, flashlights, and lasers.
- **Front-line Experience:** master representative weapon roles and follow a complete Raid campaign: defeat a patrol, gain Faction Omen, return home, and win the home raid. Enemy objectives cover armed zombie-, skeleton-, and pillager/piglin-family gunners, actual Elite Gunners, stopping a C4 bomber before its vest detonates, and destroying enemy BMP-2/LAV-150 armor and AH-6/Mi-28 aircraft. Phantom Gunner is an independent challenge.
- **Special Operations:** learn timed throwing weapons, flashbangs, smoke, incendiaries, C4 placement and timed/remote detonation, mines, defusing, and drone deployment/control/payload release/recovery. Guided-hit objectives cover Javelin direct and top-attack modes plus Igla anti-air hits.
- **Steel and Expeditions:** assemble and deploy vehicles, perform characteristic missions with BMP-2, LAV-150, Speedboat, AH-6, and Mi-28, and learn crew roles, ammunition, charging, hull/part repairs, countermeasures, and recovery. The **Sky Ship / End Ship Armada** route covers entering the fleet, opening its loot, defeating the Bound Terror Phantom guardian, and winning the follow-up Terror Raid.
- On 26.2 / 26.3, the logistics route also covers equipping and repairing an armored Happy Ghast harness; any supported color or tier counts.
- Kept the guide focused on representative gameplay: equivalent weapons and equipment can satisfy the same objective, each node has at most three direct children, and independent challenges do not block chapter or career completion. Valid actions can be recorded before their displayed parent is completed.
- Gameplay objectives require successful server-confirmed actions; failed requests, friendly targets, owned vehicles, and Creative/Spectator actions do not count. Driving and landing objectives require actual movement and controlled flight. Delayed projectiles and explosives retain player ownership.
- Added silent migration of proven old advancement criteria, including partial progress, without duplicate XP or inferring past crafting/combat from inventory. Retired nodes remain as hidden compatibility records. English and Simplified Chinese descriptions are included; other languages use English fallback.

#### Server-join ammunition rules popup

- Added a native **Server ammunition rules** popup after the world has loaded on a player's first join under this notification system. It explains the server's current magazine-feed or direct-feed mode, the matching reload/capacity choices, and that special weapons retain their own ammunition rules. English and Simplified Chinese text is included.
- **Magazine feed:** load compatible ammunition into physical magazines, then reload supported guns by swapping magazines; use physical extended magazines or drums for more capacity. The legacy Extended Magazine and Drum Magazine capacity attachments are unavailable in this mode, and their `extended_mag` / `drum_mag` recipes are disabled.
- **Direct feed:** reload supported guns from compatible loose ammunition in the inventory; use the legacy capacity attachments for expansion. All 11 physical-magazine recipes and the Magazine Loader recipe are disabled in this mode.
- Confirm with **Got it** or Esc. Confirmation is saved per player in the server world, so reconnecting or restarting the server does not repeat an unchanged notice. A player who disconnects before confirming receives it again on the next join.
- When the feed mode changes, online players receive an updated popup immediately; offline players receive it on their next join. Each actual mode change advances the saved rules revision, so returning players must confirm the new rules.
- Recipe filtering is enforced by the server, including manual crafting. Startup, configuration/command changes, and `/reload` refresh allowed recipes, online recipe books, and existing crafting-grid results. Existing items are not deleted or automatically converted.

#### Combat feedback and helicopter assistance

- Added SW-style explosion camera shake with delayed, distance-scaled rotation and configurable strength, including stun-grenade feedback.
- Added SW helicopter hover assistance and its HUD for AH-6 and Mi-28.

### Changed
- Added five dynamic faction-raid difficulty and reward tiers based on participating players' usable equipment, world-time progression, and party size; each raid saves its difficulty profile for recovery.
- Raid waves now scale gunner loadouts, elite chances, and enemy vehicle reinforcements, with tier-matched reward loot and rare rewards in higher tiers.
- Enemy vehicles now prioritize combat threats and adapt weapon selection, firing windows, and accuracy to their targets; unguided rockets follow cannon accuracy.
- Natural gunners adapt to nearby Survival players' equipment while retaining time-based growth and accuracy floors; living gunners do not downgrade their equipment. Added server configuration controls for the dynamic difficulty systems.
- Aligned BMP-2, LAV-150, truck, speedboat, AH-6, and Mi-28 controls, cameras, crew permissions, and HUDs with Superb Warfare 0.8.8; adapted enemy vehicle AI to those controls.
- Ported SW vehicle part hitboxes and damage behavior across all eleven existing SW-derived vehicles, including component faults, repairs, collision damage, destruction feedback, and visible debug part hitboxes.
- Retuned ADS recoil, hip-fire spread, and shotgun pellet grouping; added the configurable hip-fire spread multiplier (default 1.5). Client shot-spread feedback now follows the current aiming state.
- Restored the Finger Gun inventory icon using the original player-skin presentation.

### Fixed
- Fixed dynamic-crosshair idle spread recovery after firing.
- Fixed gun emissive rendering so glowing geometry follows gun models correctly.
- Fixed truncated configuration labels and restored the original configuration text colors.
- Fixed nested glow-bone transforms and reload animation state on GeckoLib 5 gun models.
- Fixed Blossom Rifle reload scaling and silencer decoration visibility.
- Fixed semi-automatic and held-fire trigger release when server lock updates arrive late, including Creative-mode firing.
- Fixed handheld anti-armor rocket damage against vehicle hulls and struck parts, and missile contact with unmounted targets when fired on foot.
- Fixed civilian truck fall immunity: falls up to three blocks are safe, larger falls apply structural hull damage once, and a twenty-block fall destroys the truck.
- Fixed server-config tooltip line breaks and logged failures when opening the config menu without letting that request stop the server tick.
- Fixed a client startup crash when the bullet-trail setting was read before NeoForge finished loading the client config.
- Repaired Gradle check task wiring so magazine-mode and vehicle geometry/damage regressions run in the normal build workflow.
- Smoothed remote land vehicles, boats, and helicopters on NeoForge, preventing competing tracker updates from snapping them backward while preserving local driver prediction.

### Verification
- Passed `gradlew.bat build`, including magazine-mode recipe rules and vehicle geometry, part damage, and damage-modifier assertions.
- Passed the advancement generator's `--check` and trigger-release regression (200 shots per path with delayed synchronization).
- Verified that the generated JAR declares mod version `1.8.2`.

## 1.8.1 - 2026-09-22

### Changed
- Set the module version to `1.8.1`.

### Fixed
- Fixed the in-game server config menu and gunner-growth config commands crashing the server. `ServerConfigOptions` asserted a stale size of 291 while the list is 19 non-growth options plus 15 growth types × 18 settings. Opening the pause-menu config or running `/justEnoughGuns config mob spawn ...` initialized that class and stopped the server tick. The expected size is now computed from those lists.

### Verification
- `.\gradlew runServer` reached `Done` and loaded 163 jeg recipes.

## 1.8.0 - NeoForge 26.3 port

### Changed
- Ported the NeoForge 26.2 1.8.0 line to Minecraft 26.3 / NeoForge 26.3.x.
- Updated the module dependency set to Minecraft `26.3`, NeoForge `26.3.0.7-beta`, ModDevGradle `2.0.147`, and GeckoLib `geckolib-neoforge-26.3:5.5.7`.
- Updated the published artifact suffix to `+neoforge26.3`.
- Resource pack metadata now declares format `97.1`.

## 1.8.0 - 2026-08-05

### Added
- Ported SuperbWarfare-style special equipment into JEG: FPV drones with monitor control, C4 bombs (including remote/detonator variants), claymore mines, and a C4 vest wearable charge.
- Added the C4 Defuser tool for safely removing placed C4 charges, with durability-based uses.
- Added guided launchers **Javelin** and **Igla 9K38**, including lock-on fire, SW-aligned first-person poses/ADS, inventory icons, walk/sprint root motion, and full reload animation support.
- Added C4 drone FPV payload HUD with detonate guidance and a **KAMIKAZE** dive presentation for explosive drone runs.
- Added a C4 vest bomber gunner variant with configurable spawn rates so suicide-bomber pressure can be tuned per server.
- Added SW-style smoke screens that deny missile locks while active, including denser custom smoke particles and dedicated release audio.
- Added SW-style vehicle missile lock frames and seek audio so lockable targets get clear on-screen seek boxes and feedback.
- Soft-disabled natural Terror Phantom spawns by default to reduce unsolicited aerial boss pressure in normal worlds.

### Changed
- Set the module version to `1.8.0`.
- Rebalanced guided missiles: retuned tracking/damage feel and allow unguided Javelin dumps when lock is not available.
- Guided missiles now use SW-aligned direct hit plus explosion falloff (`SwStyleExplosion`); removed per-vehicle missile entity multipliers (e.g. javelin/igla *0.x) in favor of ballistic armor piercing on direct hits.
- Missile combat values aligned to SW where applicable (e.g. Javelin 500/120/R9 AP14, Igla 260/90/R6 AP11; vehicle ATGMs use profile AP 11-15).
- Rebalanced vehicle armor ratings and HE damage modifiers using SW-style `damage_modifiers` with strict damage-type matching (no stacked explosion multipliers on one hit).
- Aligned ported vehicle max health and armor fallback ratings closer to SuperbWarfare where applicable (e.g. BMP-2 300 HP rating 12, LAV-150 270 HP rating 11, Mi-28 350 HP rating 10).
- Raised LAV-150 HE vulnerability (vanilla explosion *7.5, missile blast *2.5) and lowered helicopter/aircraft HE multipliers (Mi-28/AH-6 *1.75, A-10 *2.0).
- Rocket launcher combat values: direct 150, blast 50, AP 10; tooltip shows real direct/blast damage instead of the legacy GunStats value (28).
- Guided launcher (Javelin / Igla) tooltips now mirror the rocket launcher layout: real direct damage, blast damage, blast radius, and profile AP from `VehicleMissileProfile` (GunStats damage was often 0/placeholder); seek range shown as 256; headshot multiplier omitted for HE launchers.
- Rocket / guided launcher tooltips now include blast radius (rocket 11, Javelin 9, Igla 6).
- Improved anti-vehicle rocket performance against armored targets.
- Strengthened drone descent power cut and raised max drone descent speed by about 1.33x for snappier FPV kamikaze dives.
- Aligned drone camera pitch with SuperbWarfare FPV framing.
- Only draw lock boxes for missile/drone targets that are in range and have line of sight.
- Improved vehicle state sync with broader tracking coverage and a 256-block fallback for distant vehicles.

### Fixed
- Fixed drone FPV rubber-banding and missing pilot render during monitor control.
- Fixed missile/drone seek frames missing when targets were due north.
- Fixed helicopter rotor spin-down and engine sound continuing after dismount.
- Fixed guided launcher fire/lock handling, ADS raise, hand orientation, and inventory GUI presentation (including flat Igla icons that fill the item slot).
- Fixed special equipment audio, monitor link behavior, and payload HUD tip text; repaired related language JSON.
- Fixed vehicle missile and special-equipment presentation issues carried over from the special equipment port.
- Fixed C4/claymore entity scale and claymore facing on NeoForge 26.2.
- Fixed missile/decoy deferred render pose so projectiles keep correct scale.
- Fixed GeckoLib v5 first-person guided launcher hip pose, ScreenProjection capture for HUD frames, and drone rotor bone spin on NeoForge 26.2.
- Fixed gun/missile/grenade kills not awarding Free the End (`player_killed_entity`), `MOB_KILLS`, and related advancement credit on Minecraft 26.2 ([#10](https://github.com/maoruiQa/just-enough-guns-neoforge/issues/10)).
- 26.x no longer sets `lastHurtByPlayer` in the normal hurt path; credit is now applied from the damage source on incoming damage and death, and weapon code attributes **before** `hurtServer`.
- Guided missiles use a player-attributed blast source, pre-credit nearby targets, and explicitly credit lock/direct-hit bosses (e.g. Ender Dragon) that can sit outside a tight blast AABB.
- Fixed rifles not damaging the Ender Dragon: bullet damage no longer strips the player causing entity in creative, multipart parts resolve to the parent dragon for credit, and `jeg:bullet` is tagged `always_hurts_ender_dragons`.
- Fixed vehicle damage-modifier matching that stacked multiple explosion rules and could one-shot full-HP vehicles or nearly nullify rocket damage on airframes.
- Fixed rocket launcher item tooltip damage readout so it matches actual HE combat numbers (direct + blast).
- Fixed Javelin and Igla item tooltips so combat stats match `VehicleMissileProfile` instead of empty/placeholder GunStats values.

### Verification
- Passed `.\gradlew compileJava` / `build`.

## 1.7.5 - 2026-07-22

### Added
- Added category-level configuration reset controls that restore all settings in the selected category to their defaults before applying.

### Changed
- Fixed gunner spawn chance scaling so a configured `maxSpawnChance` below `minSpawnChance` is respected.
- Corrected configuration-menu ranges for gunner probabilities, weapon tiers, armor tiers, rocket launcher timing, and weapon aggression.

## 1.7.4 - 2026-07-12

### Changed
- Set the module version to `1.7.4`.
- Made login intro messages configurable.
- Updated bulletproof helmet IV-VI textures and normalized the IV/V armor-layer UV framing.
- Scaled elite gunner chance by in-game day so advanced gunner pressure ramps later instead of appearing at a flat rate.
- Tuned gunner tactics and smoke concealment.
- Scaled late-game rocket launcher and vehicle spawn chances by in-game day, reaching maximum rocket chance by day 150 and the vehicle conversion cap by day 180.

### Added
- Added the Magazine Loader block for filling compatible magazines from loose ammo.
- Added a gun headshot damage multiplier path for gun damage resolution.
- Added the in-game JEGN server configuration UI.
- Added dense campfire smoke to smoke grenades.

### Fixed
- Fixed gunners and vehicles targeting invisible players.
- Fixed bulletproof vest hand UV texture rendering.
- Removed the enchantment glint from bulletproof armor.
- Restored bulletproof vest shoulder UV textures so shoulder armor renders in-game.
- Fixed third-person rocket launcher missile visibility.
- Fixed light machine gun reload interruption.
- Fixed duplicate config screen background rendering.
- Fixed blurred server config labels.
- Guarded unregistered attack target memory.
- Fixed third-person muzzle flash anchoring on the 26.2 NeoForge render path.
- Fixed animated gun draw lock handling so held actions are released consistently after the authored draw timing.

### Verification
- Passed `.\gradlew build`.

## 1.7.2 - 2026-06-24

### Changed
- Set the module version to `1.7.2`.

### Fixed
- Reworked ADS alignment for reflex, monocle, and holographic sights so their open-sight reticles use the Forge 1.20.1-derived scope camera position and each gun's scope mount transform.
- Kept telescopic sight and spyglass ADS corrections on their existing per-rifle path.
- Matched gun draw operation locks to each weapon's authored draw animation length, unlocking shoot, reload, inspect, melee, attachments, and ADS after 85% of the draw animation instead of a fixed delay.
- Preserved held fire and held action-key input through the draw unlock point while preventing released keys from firing late.

### Verification
- Passed `.\gradlew build`.

## 1.7.1 - 2026-06-17

### Added
- Restored the `jeg:repair_kit` recipe from the disabled recipe file while keeping the existing item ID.
- Added a repair kit tooltip explaining anvil repair support for guns and bulletproof armor.
- Added first-person held-gun left/right movement camera sway, separate from recoil handling.
- Added the maintained NeoForge 26.2 branch, based on the 26.1 maintenance state.
- Added Y-key gun inspect animations for held animated guns, including tooltip guidance.

### Changed
- Increased Terror Phantom and drivable vehicle entity tracking range to 14 chunks so they can stay synced and visible out to roughly 224 blocks.
- Set the module version to `1.7.1`.
- Ported the module target from NeoForge 26.1 to NeoForge 26.2.
- Updated the module dependency set to Minecraft `26.2`, NeoForge `26.2.0.1-beta`, and GeckoLib `geckolib-neoforge-26.2:5.5.1`.
- Updated the published artifact suffix to `+neoforge26.2`.
- Renamed the visible repair kit item to `Gun Repair Kit` / `枪械维修包` without changing the `jeg:repair_kit` registry ID.
- Changed gun anvil repair material and item `repairable(...)` properties from iron ingots to `jeg:repair_kit`.
- Made `jeg:repair_kit` the bulletproof armor anvil repair material and `repairable(...)` material.
- Converted targeted player-visible hardcoded strings to translation keys in vehicle assembly UI, attachment UI, gun overheating tooltip/message, Terror Raid bossbar, and command feedback.
- Migrated NeoForge 26.2 API changes for GUI screen access, camera access, vanilla entity and block-entity registry holders, rarity styling, Happy Ghast body equipment, entity renderer submission, and custom world geometry submission.
- Reduced rocket and missile block damage and splash reach when directly hitting vehicles, while keeping direct vehicle hit damage intact.
- Increased aircraft no-input descent acceleration so powerless aircraft descend at roughly three times the previous terminal speed.
- Updated vehicle missile profiles, increasing ground-attack missile turn limits and retuning the 9M336 air-target missile turn limit.
- Increased helicopter maximum descent speed to `1.05D/tick` and made unmanned, unpowered, and critically damaged helicopters descend smoothly toward that speed.
- Slowed unmanned helicopter forced descent so falling from the old safe descent speed to max descent takes about 20 seconds.
- Changed unmanned, unpowered, and low-health helicopter forced descent back to a linear curve with 70% of the previous fast transition as the base step, and made low-health forced descent start at 20 health.

### Fixed
- Fixed Flamethrower reload timing so gameplay reload completion matches the authored 10.25 second first-person reload animation.
- Fixed repair kit behavior so it no longer repairs vehicles on right-click; repair-tool vehicle repair remains intact.
- Fixed Grenade Launcher reload animation so it uses the authored single reload clip instead of missing segmented reload loop/stop clips.
- Fixed the NeoForge 26.2 client startup crash caused by `ItemInHandRendererMixin` targeting the removed `renderArmWithItem` method; the mixin now targets `submitArmWithItem`.
- Fixed helicopter and aircraft impact damage so controlled slow landings no longer explode from accumulated height alone, while uncontrolled high falls still deal crash damage.
- Restored helicopter rotor block-contact damage while airborne.
- Kept inspect playback from being interrupted by melee, draw, and normal sprint poses; shooting, reloading, and bayonet sprinting can interrupt it and replay starts from the beginning.
- Changed helicopter vertical crash damage to scale only with descent speed, keeping `0.35D/tick` landings safe and capping full-speed vertical impact damage near 70% of max health.
- Kept helicopter rotor motion and engine sound active while helicopters are descending in unmanned, unpowered, or low-health states.
- Let helicopter rotor speed wind down gradually after players leave, matching normal landed shutdown behavior.
- Restored fatal high-speed helicopter impact damage for block and vehicle collisions while leaving non-vehicle entity collisions unchanged.
- Played the missile warning alert for helicopter passengers during unsafe descent.
- Played the helicopter warning alert during forced descent even while the current descent speed is still within the safe-speed range.
- Prevented helicopter lift from holding forced-descent states above their target descent speed.
- Made helicopter forced descent accumulate from the tick-start vertical speed so air drag cannot cap the fall around a low terminal speed.
- Prevented active vehicle engines from continuing to move at very low energy without draining the remaining energy.
- Made missile and helicopter danger warnings flash red, increased helicopter warning volume, and added helicopter HUD warnings for low speed, power loss, and critical damage.
- Moved vehicle warning prompts to a flashing crosshair HUD message instead of the old passenger actionbar position.
- Stopped recovered helicopters from continuing low-health self-destruct decay after being repaired above the critical threshold.
- Prevented no-energy helicopters from spinning rotors or playing engine sound from pilot input alone.
- Prevented stopped helicopters from briefly twitching their rotors when the pilot exits.
- Smoothed fixed-wing no-pilot, no-energy, and critical-damage forced descent from the current vertical speed instead of snapping to maximum descent.
- Lowered the helicopter low-health self-destruct threshold to 20 health.
- Kept stopped helicopter rotors at zero when the pilot exits instead of spinning up briefly before winding down.
- Kept helicopter low-speed warnings from switching into the missile incoming warning while forced descent continues.

### Localization
- Expanded `zh_cn.json` to cover every key present in this branch's `en_us.json`.

### Verification
- Passed `.\gradlew compileJava`.
- Passed `.\gradlew compileJava` after the vehicle direct-hit explosion tuning.
- Passed `.\gradlew compileJava` after the air vehicle impact/descent tuning.
- Passed `.\gradlew build`.
- Passed `.\gradlew runClient` startup/world-load smoke verification on NeoForge 26.2; the client loaded an integrated world, logged in `Dev`, loaded `150 jeg recipes`, and shut down cleanly.
- Confirmed the NeoForge 26.1 legacy branch still passes `.\gradlew compileJava`.
- Passed `.\gradlew compileJava` after the gun animation fixes.
- Confirmed `repair_kit.json` parses and outputs `jeg:repair_kit`.
- Confirmed `zh_cn.json` has no missing keys relative to `en_us.json`.
- Full manual gameplay checks for first-person gun rendering, attachment UI, HUDs, vehicle HUDs, bullet trails, missiles/decoys, and GeckoLib models remain required.
- Passed `.\gradlew compileJava`.
- Passed `.\gradlew compileJava` after the helicopter descent, crash damage, and feedback tuning.
- Passed `.\gradlew compileJava` after the helicopter rotor, descent, fatal impact, and warning updates.
- Passed `.\gradlew compileJava` after the exponential helicopter forced-descent curve update.
- Passed `.\gradlew compileJava` after increasing the helicopter forced-descent base step to 120%.
- Passed `.\gradlew compileJava` after restoring linear forced descent and widening forced-descent warnings.
- Passed `.\gradlew compileJava` after preventing forced-descent lift from limiting descent speed.
- Passed `.\gradlew compileJava` after making forced descent accumulate before air drag.
- Passed `.\gradlew compileJava` after the low-energy engine and helicopter warning updates.
- Passed `.\gradlew compileJava` after crosshair warnings, repair recovery, no-energy rotor gating, rotor-exit stability, and fixed-wing forced-descent smoothing.
- Passed `.\gradlew compileJava` after the stopped-rotor exit, low-speed warning, and 20-health self-destruct threshold fixes.

## 1.7.0-hotfix150620261622 - 2026-06-15

### Fixed
- Fixed recipe loading so joining players receive the full active `jeg` recipe set.
- Fixed recipe distribution on player login so loaded recipes are consistently assigned instead of dropping entries on NeoForge 26.1.

## 1.7.0-hotfix140620261037 - 2026-06-14

### Fixed
- Removed the reload action-bar reflection path that could inspect client-only player methods and load `net.minecraft.client.resources.sounds.SoundInstance`.
- Kept reload gameplay, animation state, and client rendering behavior unchanged; only the server-safe action-bar feedback path was changed.

## 1.7.0 - 2026-06-12

### Added
- Added Forge-style gun melee handling on the V key, including flashlight toggles, baseline melee sweeps, sword bayonet damage, and first-person `melee`/`bayonet` animations for animated guns.
- Added extended and drum magazine items for rifle, SMG, and shotgun magazine-fed reloads, using the same capacities as the old extended-mag and drum-mag attachment modifiers.
- Added loaded-magazine item tracking for magazine-fed guns so the current base, extended, or drum magazine type controls capacity, returned magazines, and gun-model magazine visibility.
- Added yellow tooltip hints for gun attachment-screen access and attachment items, including the magazine-feed incompatibility warning on the drum-mag attachment.

### Fixed
- Fixed NeoForge 26.1 login recipe unlocks so joining players receive every loaded `jeg` recipe, matching the other active branches.
- Fixed magazine-fed servers so extended-mag and drum-mag attachments can no longer be installed on guns or used from old gun data to bypass magazine-fed reload behavior.
- Fixed magazine-fed reload swaps so full guns can replace the current magazine with a different valid magazine type, and reload completion validates the exact magazine selected when the reload began instead of re-scanning inventory.
- Fixed magazine-fed reload visuals so animated gun models show the old magazine type during the first half of reload and the new magazine type during the second half.
- Fixed interrupted reloads so switching away cancels reload progress and switching back replays the gun draw animation visibly instead of continuing or hiding a stale reload pose.
- Fixed first-person gun draw animations so they only trigger when switching from another hotbar item into the gun, not after inventory screen refreshes or reload state cleanup.
- Fixed reload animations ending early when an authored GeckoLib reload clip is longer than the gun's gameplay reload timer.
- Fixed first-person sprint animations so sprinting immediately after switching to a gun can interrupt lingering draw playback before firing.
- Fixed sword bayonet melee so V-key hits use target-center arc checks and the proper barrel attachment transform.
- Fixed bayonet first-person animation priority so switching to a bayonet-equipped gun plays the draw animation and sprinting with a bayonet uses the bayonet charge animation instead of the normal run pose.
- Restored Forge 1.20.1 explosive-muzzle entity-hit ignition while reducing explosive-muzzle armor piercing by 25% for balance.
- Fixed draw, reload, shoot, sprint, idle, and melee animation priority so first-person GeckoLib controllers recover cleanly after reload cancellation, hotbar switches, and local gunfire.
- Fixed grenade launcher grenades so launcher-fired grenades explode promptly instead of using an excessive fuse.
- Fixed telescope-sight ADS mouse sensitivity and FOV behavior so scoped aiming matches the 1.21.1 feel more closely.
- Fixed the attachment screen gun preview size and vertical placement on the 26.1 item preview pipeline.
- Fixed the attachment screen mod label for built-in JEGN guns.
- Fixed laser pointer block red dots so they no longer leave a visible afterimage.
- Removed temporary animation and overheat debug logging added during the reload/draw diagnosis pass.

### Documentation
- Documented magazine-fed extended/drum magazine item parity and capacity-attachment gating.
- Updated the NeoForge 1.21.1 attachment-port sync notes with the final draw/reload replay behavior and triggerable draw controller handoff.

## 1.6.2-patch - 2026-06-04

### Fixed
- Fixed first-person animated gun positioning on NeoForge 26.1.2 while keeping compatibility with NeoForge 26.1.0.

## 1.6.2 - 2026-05-27

### Changed
- Rebalanced damaged sky ship armada loot so pistol and rifle ammo are more common while iron and lapis are less dominant.
- Tuned vehicle fall impact damage to scale more noticeably with drop height.

### Fixed
- Fixed high vehicle falls sometimes landing without impact damage.
- Fixed vehicle impact sounds playing inconsistently and stopped vehicle sounds from consuming streaming sound handles.
- Fixed vehicle cannon muzzle flares and gun muzzle flashes rendering too faint on the 26.1 particle pipeline.
- Fixed vehicle machine gun and coaxial machine gun fire sounds so sustained fire plays reliably.
- Fixed Waterpipe Shotgun reload animation falling into missing segmented reload clips.

## 1.6.1 - 2026-05-25

### Theme
- Enemy vehicle spawning and recovery.

### Added
- Added an admin login tip showing `/justEnoughGuns config vehicle enemySpawning enabled false` so server admins can disable enemy vehicle spawning.

### Fixed
- Fixed enemy BMP2 recovery after server restarts and improved unstuck behavior when enemy vehicles block each other.
- Fixed truck model collision coverage while keeping large AABB collision and ram damage disabled.

## 1.6.0 - 2026-05-23

### Added
- Added vehicle muzzle flare visuals and missile explosion effects.
- Added a server vehicle assembly toggle with action bar feedback when vehicle assembly is disabled.
- Added an action bar prompt when using a vehicle container without a crowbar.
- Synced Happy Ghast armored joy harness behavior, HUD support, and damage handling.

### Changed
- Reworked gunner growth and loadout progression with per-type progression data and configurable mob scaling commands.
- Tuned bolt rifle gunner progression and increased minigun armor-piercing strength.
- Refined the mob config command hierarchy for gunner spawn, growth, armor, and weapon tuning.
- Added configurable gunner terrain placement controls.

### Fixed
- Fixed vehicle entity collision opt-in and aligned vehicle collision bounds with OBB data.
- Fixed OBB vehicle entity collision, including speedboat collision behavior.
- Moved and tuned the MI-28 dismount position to keep players clear of missile pods.
- Fixed server-side class loading by keeping client-only vehicle effect code off dedicated servers.
- Fixed gunner spawn and progression scaling so natural spawns and spawn eggs receive the intended loadouts.
- Fixed minigun third-person render alignment on the 26.1 item model path.
- Fixed oversized gunner ammo drops.
- Fixed rocket gunner friendly-fire aggro.
- Fixed faction raid startup scheduling.
- Fixed gunner support block placement pacing.

### Removed
- Removed obsolete joyous armor plate item remnants and loot references.

## 1.6.0-pre - 2026-05-16

### Added
- Synced the configured vehicle system to NeoForge 26.1, including data-driven vehicles, inventories, assembling recipes, charging station support, repair tools, missile and decoy entities, vehicle HUDs, controls, cameras, and dedicated renderers.
- Added LAV-150, BMP-2, speedboat, truck, AH-6, MI-28, A-10, TOM-6, HPJ-11, laser tower, and waveforce tower vehicle content and assets.
- Added SuperbWarfare-aligned vehicle weapons, missiles, sounds, icons, models, textures, recipes, assembly data, and alignment documentation.

### Changed
- Tuned land, boat, and aircraft vehicle handling, camera behavior, seat positions, passenger visibility, weapon stations, reverse speeds, collision boxes, armor profiles, and damage behavior.
- Tuned LAV-150 and BMP-2 weapon, mobility, turret, missile, and armor behavior.
- Increased vehicle charging station throughput and added repair-tool vehicle support.
- Increased speedboat, LAV-150, and BMP-2 smoke-screen height, thickness, and density.

### Fixed
- Fixed vehicle sync, dismount, ghosting, menu validation, hotbar selection, reload HUD, missile lock, target-warning, and blocked-wall handling issues.
- Fixed MI-28 co-pilot weapon state, MI-28 turret pitch limits, speedboat turret control, BMP-2 target road speed, vehicle ammo display names, and duplicate vehicle reload timer display.
- Synced helicopter zoom camera/passenger fixes, deployed vehicle ten-percent starting energy, and first-person repair-tool player arm rendering.
- Reduced vehicle debug logging noise.

### Documentation
- Added vehicle SuperbWarfare alignment mapping documentation.

## 1.5.1pre2 - 2026-05-09

### Changed
- Aligned muzzle flash and trail rendering with the current branch behavior.

## 1.5.1 - 2026-05-07

### Added
- Added custom bulletproof helmet and vest textures.
- Added ballistic armor interception for bulletproof helmets, bulletproof vests, and Bound Terror Phantom protection.
- Added gun tooltip armor-piercing display and bulletproof armor tooltip values for rating, undermatch multiplier, and overmatch multiplier.

### Changed
- Replaced bulletproof armor Projectile Protection behavior with ammo AP versus armor rating mitigation.
- Set helmet ballistic ratings to 80% of the same-tier vest rating.
- Restored balanced gun stats and preserved recent NeoForge ADS transform fixes.

### Documentation
- Documented the ballistic armor interception formula and durability pressure model.

## 1.4.2 - 2026-04-27

### Added
- Added configurable Phantom Gunner death explosions with `/justEnoughGuns config mob phantom deathExplosion`.

### Changed
- Synced NeoForge 26.1 gun HUD, dynamic crosshair, hit marker, spread, and overheat behavior with the NeoForge 1.21.1 1.4.2 implementation.
- Added configurable ammo HUD, timer HUD, crosshair, hit marker, and dynamic crosshair dot settings.
- Updated player gun spread to combine firing spread accumulation with movement spread degrees.
- Reduced light machine gun passive overheat cooling and lowered minigun heat gain.

### Fixed
- Hit markers now trigger only after successful living-entity bullet damage, including direct explosive hits, and no longer trigger for block hits or failed/friendly-fire hits.
- Overheat now renders with the timer texture while preserving water-cooling progress rendering.
- Fixed magazine-fed guns showing "No ammo" instead of "No compatible magazine" when no suitable loaded magazine is available for reload.

## 1.3.1 - 2026-02-20

### Added
- Added NeoForge 1.21.11 faction patrol/raid runtime modules (`FactionEventTicker`, patrol encounter tracking, home-raid trigger flow, raid controller entity) aligned with newer branch behavior.
- Added faction patrol boss bar UI and localized messages for patrol/omen/home-trigger events.
- Added `Faction Omen` status effect registration and icon resource (`textures/mob_effect/faction_omen.png`).
- Added patrol spawn diagnostics in command feedback/logs, including detailed spawn-failure categories for troubleshooting.
- Added configurable day-scaling gunner accuracy controls (`gunnerAccuracyStartDay`, `gunnerAccuracyDaysToMax`, `gunnerAccuracyMaxSpreadMultiplier`).
- Added configurable gunner shotgun spread control (`gunnerShotgunSpreadMultiplier`).

### Changed
- Crosshair is hidden while the player is holding any gun item (main hand/offhand).
- Faction raids are now bound to patrol omen faction context; patrol boss bar duplication was removed.
- Home-return raid trigger consumes faction omen and starts raid near player respawn/home position.
- Patrol spawn position sampling now prefers valid surface positions near target players.
- Path setup at spawn now uses tolerant fallback flow and records path-init failure for diagnostics.
- Same-faction gunners are treated as friendly targets and no longer attack each other.
- Gunner loadouts are locked: gunner mobs are prevented from picking up loot and can recover a gun when disarmed.
- Non-flamethrower guns now use `IGNORE_LEAVES` bullet collision behavior.
- Weapon handling pass updated recoil/movement spread behavior by weapon class.
- Weapon durability baseline was increased (about 2.5x), with additional durability/gravity tuning pass.

### Fixed
- Fixed raid ground spawns to avoid leaves and unsafe relocation outcomes.
- Fixed raid mob unreachable timeout behavior via forced repath/relocation.
- Fixed unreachable-cleanup edge case when no nearby players are present.
- Unified raid target validation and constrained terror raid target range.
- Removed monster auto-win outcome when no players are inside raid radius.
- Tightened empty-fire visual handling and removed empty-fire recoil animation side effects.
- Fixed machine-gun overheat bar visibility on NeoForge HUD.

### Balance
- Rebalanced terror phantom survivability and protection:
  - adjusted HP/protection values
  - set armor to `6`
  - increased projectile protection to `5`
- Reworked rocket damage model:
  - adjusted blast damage/falloff
  - increased direct-hit damage and ensured direct hits bypass terror projectile protection.
- Rebalanced recoil/spread across weapon classes and removed flamethrower recoil.
- Added/updated tiered low armor values for bulletproof helmets and vests.
- Gunner shot spread now scales with in-game day progression; shotgun pellet spread is tighter by default.
