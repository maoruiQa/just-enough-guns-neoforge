# Changelog

## 1.8.5 - 2026-12-10

### Added
- New client option `ammunitionRulesPopup` under `[notifications]` in `config/jeg-client.toml` (default `true`). Set it to `false` and the "Server ammunition rules" pop-up never opens, on any server or world, including newly created ones. The rules are posted once in chat instead and acknowledged automatically.

### Fixed
- The "Server ammunition rules" pop-up now always closes with "Got it" or Esc. Before, it could not be dismissed when another mod opened a screen at the same time: the pop-up reopened over that screen every tick, and a pop-up left over from an earlier notice ignored "Got it". Now another mod's screen stays open and the pop-up comes back after it closes. Inventories, loading screens and screens that cannot be closed with Esc are never replaced.
- JEGN no longer replaces (redirects) the explosion knockback call in `Explosion`. If another mod redirected the same call, the game crashed at startup with "Critical injection failure" in `VehicleExplosionMixin` (`jeg$limitImpulse`); this was reported with Carpet on Fabric. The knockback cap for players hit by enemy vehicle shells now adjusts the knockback value after NeoForge's explosion knockback event, so it works together with such mods.
- Vehicle passengers now keep their seats on every player's screen when someone else boards or leaves. Before, each client moved the remaining passengers into the first free seats, so a gunner whose pilot got out was shown in the pilot's seat, with the pilot's weapons and HUD and no reload readout for their own weapon, until they changed seat.

### Changed
- Set the mod version to `1.8.5`.

### Verification
- Ran a real client with a temporary test hook (not included in the release), in a world whose saved ammunition rules state had been deleted, as in a new world. The pop-up opened on first join. Another screen opened over it stayed open for 20 ticks, and the pop-up came back when that screen closed. "Got it" closed it, also on a stale pop-up, and the server recorded the confirmation. After a rules change, a screen that kept reopening itself was left alone for 60 ticks and the pop-up opened once afterwards. With `ammunitionRulesPopup = false` no pop-up opened, the rules appeared in chat and the server recorded the confirmation.
- In the same run, blasts next to the player: an ordinary blast pushed the player 0.65 blocks/tick horizontally; a blast from an enemy vehicle shell was capped at 0.35 horizontal and 0.18 upward; a second shell in the same window added 0.00.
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
- Added GameTests for the vehicle muzzle positions and for ammunition damage and per-craft value against a LAV-150 (`runGameTestServer -PvehicleDamageOnly`, 17/17 passed).

## 1.8.3 - 2026-11-18

### Fixed
- Added the missing crafting recipes for the **20mm HE Shell** (`jeg:small_shell`, LAV-150 cannon) and the **30mm AP Shell** (`jeg:autocannon_shell`, BMP-2 2A42 cannon). Both were registered as ammunition and listed in the Gunsmith Manual, but could not be crafted.
  - 20mm HE Shell ×16: shaped ` C ` / `GTG` / ` I ` — copper ingot, 2 gunpowder, TNT, iron ingot.
  - 30mm AP Shell ×24: shaped ` I ` / `CGC` / `CTC` — iron ingot, 4 copper ingots, gunpowder, TNT.
- Restored the missing **Finger Gun** recipe on this branch (shapeless: 2 sticks, iron nugget, string), matching the 26.x branches.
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
- Set the mod version to `1.8.3`; the artifact is `jegn-1.8.3+neoforge1.21.1.jar`.

### Verification

- Compiled the module and started a dedicated server (`runServer`). It reached `Done` and loaded 101 → 104 (direct-feed run configuration) JEG recipes. A temporary in-process check confirmed that the new recipes were loaded, the count-only magazine fallback works for every magazine family, an explicit ammo type is preserved, empty magazines stay empty, the count is clamped to capacity, and the 30mm stats are applied. Magazines built with `item replace … jeg:rifle_extended_magazine[jeg:magazine_ammo_count=45]`, with and without `jeg:magazine_ammo_item`, load as 45 rounds of Rifle Ammo. The temporary check is not included in the release.
- Ran `gradlew build`, including the existing vehicle damage/geometry, magazine-mode, raid-balance and explosion-shake checks.

## 1.8.2-hotfix1020 - 2026-10-20

### Fixed

- Fixed missing Phantom SMG textures by supplying both the animated texture and the item fallback used by gun rendering.

## 1.8.2 - 2026-10-07

### Added

#### Combat-career advancement system

- Added a complete survival progression guide in Minecraft's native advancement screen, organized into four chapters: **Ready for Action**, **Front-line Experience**, **Special Operations**, and **Steel and Expeditions**. This branch has **72 visible nodes** and **53 core objectives**.
- **Ready for Action:** learn recipes, craft a gun and compatible ammunition, load magazines, reload, land aimed hits, and defeat a first gunner. Related routes teach ballistic protection, weapon repair/cooling, attachments, magazine logistics, flashlights, and lasers.
- **Front-line Experience:** master representative weapon roles and follow a complete Raid campaign: defeat a patrol, gain Faction Omen, return home, and win the home raid. Enemy objectives cover armed zombie-, skeleton-, and pillager/piglin-family gunners, actual Elite Gunners, stopping a C4 bomber before its vest detonates, and destroying enemy BMP-2/LAV-150 armor and AH-6/Mi-28 aircraft. Phantom Gunner is an independent challenge.
- **Special Operations:** learn timed throwing weapons, flashbangs, smoke, incendiaries, C4 placement and timed/remote detonation, mines, defusing, and drone deployment/control/payload release/recovery. Guided-hit objectives cover Javelin direct and top-attack modes plus Igla anti-air hits.
- **Steel and Expeditions:** assemble and deploy vehicles, perform characteristic missions with BMP-2, LAV-150, Speedboat, AH-6, and Mi-28, and learn crew roles, ammunition, charging, hull/part repairs, countermeasures, and recovery. The **Sky Ship / End Ship Armada** route covers entering the fleet, opening its loot, defeating the Bound Terror Phantom guardian, and winning the follow-up Terror Raid.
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
- Fixed dedicated servers failing while registering items. `MonitorItem` referenced client-only `Minecraft`, so the dedicated server rejected `LocalPlayer` at class load. The distance tooltip now lives in client-only `MonitorDistanceTooltip`.
- Fixed the in-game server config menu and gunner-growth config commands crashing the server. `ServerConfigOptions` asserted a stale size of 292 while the list is 20 non-growth options (including `ui.hideMedals`) plus 15 growth types × 18 settings. Opening the pause-menu config or running `/justEnoughGuns config mob spawn ...` initialized that class and stopped the server tick. The expected size is now computed from those lists.

### Verification
- `.\gradlew runServer` reached `Done` and loaded 113 jeg recipes.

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
- Fixed gun/missile kills not awarding Free the End / MOB_KILLS; attribute player credit before damage, keep player as bullet causing entity (Ender Dragon), resolve multipart parts, and tag jeg:bullet as always_hurts_ender_dragons.
- Fixed gun/grenade/molotov kills not counting for vanilla advancements, boss kill credit, `killed_by_player` loot, and modpack kill tracking ([#10](https://github.com/maoruiQa/just-enough-guns-neoforge/issues/10)).
- Player-fired bullets now use a dedicated `jeg:bullet` damage type with the shooter as the causing entity, and explicitly set `lastHurtByPlayer` after successful hits.
- Explosive blast paths (rockets, vehicle cannons, grenades, molotovs) now attribute player kill credit the same way.
- Fixed vehicle damage-modifier matching that stacked multiple explosion rules and could one-shot full-HP vehicles or nearly nullify rocket damage on airframes.
- Fixed rocket launcher item tooltip damage readout so it matches actual HE combat numbers (direct + blast).
- Fixed Javelin and Igla item tooltips so combat stats match `VehicleMissileProfile` instead of empty/placeholder GunStats values.

### Verification
- Passed `.\gradlew build`.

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
- Fixed gun/missile kills not awarding Free the End / MOB_KILLS; attribute player credit before damage, keep player as bullet causing entity (Ender Dragon), resolve multipart parts, and tag jeg:bullet as always_hurts_ender_dragons.
- Fixed gunners and vehicles targeting invisible players.
- Fixed bulletproof vest hand UV texture rendering.
- Removed the enchantment glint from bulletproof armor.
- Restored bulletproof vest shoulder UV textures so shoulder armor renders in-game.
- Fixed third-person rocket launcher missile visibility.
- Fixed light machine gun reload interruption.
- Fixed duplicate config screen background rendering.
- Fixed blurred server config labels.
- Guarded unregistered attack target memory.
- Fixed gunner spawn egg item colors so each gunner spawn egg better matches its vanilla mob family.
- Fixed animated gun draw lock handling so held actions are released consistently after the authored draw timing.

### Verification
- Passed `.\gradlew build`.

## 1.7.2 - 2026-06-24

### Changed
- Set the module version to `1.7.2`.

### Fixed
- Fixed gun/missile kills not awarding Free the End / MOB_KILLS; attribute player credit before damage, keep player as bullet causing entity (Ender Dragon), resolve multipart parts, and tag jeg:bullet as always_hurts_ender_dragons.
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
- Added Y-key gun inspect animations for held animated guns, including tooltip guidance.

### Changed
- Increased Terror Phantom and drivable vehicle entity tracking range to 14 chunks so they can stay synced and visible out to roughly 224 blocks.
- Set the module version to `1.7.1`.
- Renamed the visible repair kit item to `Gun Repair Kit` / `枪械维修包` without changing the `jeg:repair_kit` registry ID.
- Changed gun anvil repair material from iron ingots to `jeg:repair_kit`.
- Made `jeg:repair_kit` the bulletproof armor anvil repair material.
- Converted targeted player-visible hardcoded strings to translation keys in vehicle assembly UI, attachment UI, gun overheating tooltip/message, Terror Raid bossbar, and command feedback.
- Reduced rocket and missile block damage and splash reach when directly hitting vehicles, while keeping direct vehicle hit damage intact.
- Increased aircraft no-input descent acceleration so powerless aircraft descend at roughly three times the previous terminal speed.
- Updated vehicle missile profiles, increasing ground-attack missile turn limits and retuning the 9M336 air-target missile turn limit.
- Increased helicopter maximum descent speed to `1.05D/tick` and made unmanned, unpowered, and critically damaged helicopters descend smoothly toward that speed.
- Slowed unmanned helicopter forced descent so falling from the old safe descent speed to max descent takes about 20 seconds.
- Changed unmanned, unpowered, and low-health helicopter forced descent back to a linear curve with 70% of the previous fast transition as the base step, and made low-health forced descent start at 20 health.

### Fixed
- Fixed gun/missile kills not awarding Free the End / MOB_KILLS; attribute player credit before damage, keep player as bullet causing entity (Ender Dragon), resolve multipart parts, and tag jeg:bullet as always_hurts_ender_dragons.
- Fixed Flamethrower reload timing so gameplay reload completion matches the authored 10.25 second first-person reload animation.
- Fixed first-person gun draw startup during hotbar switches so pending draw playback becomes authoritative immediately after switch-in.
- Fixed Grenade Launcher reload animation so it uses the authored single reload clip instead of missing segmented reload loop/stop clips.
- Fixed repair kit behavior so it no longer repairs vehicles on right-click; repair-tool vehicle repair remains intact.
- Fixed helicopter and aircraft impact damage so controlled slow landings no longer explode from accumulated height alone, while uncontrolled high falls still deal crash damage.
- Restored helicopter rotor block-contact damage while airborne.
- Kept tracked backup copies of `GunItem.java` consistent with the repair-kit material change.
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
- Passed `.\gradlew compileJava` after the gun animation fixes.
- Confirmed `repair_kit.json` parses and outputs `jeg:repair_kit`.
- Confirmed `zh_cn.json` has no missing keys relative to `en_us.json`.
- Full `build` and in-game gameplay checks were not run.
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
- Fixed gun/missile kills not awarding Free the End / MOB_KILLS; attribute player credit before damage, keep player as bullet causing entity (Ender Dragon), resolve multipart parts, and tag jeg:bullet as always_hurts_ender_dragons.
- Fixed recipe loading so joining players receive the full active `jeg` recipe set.
- Fixed recipe distribution on player login so loaded recipes are consistently assigned instead of dropping entries on NeoForge 1.21.1.

## 1.7.0 - 2026-06-12

### Added
- Added Forge-style gun melee handling on the V key, including flashlight toggles, baseline melee sweeps, sword bayonet damage, and first-person `melee`/`bayonet` animations for animated guns.
- Added extended and drum magazine items for rifle, SMG, and shotgun magazine-fed reloads, using the same capacities as the old extended-mag and drum-mag attachment modifiers.
- Added loaded-magazine item tracking for magazine-fed guns so the current base, extended, or drum magazine type controls capacity, returned magazines, and gun-model magazine visibility.
- Added yellow tooltip hints for gun attachment-screen access and attachment items, including the magazine-feed incompatibility warning on the drum-mag attachment.

### Fixed
- Fixed gun/missile kills not awarding Free the End / MOB_KILLS; attribute player credit before damage, keep player as bullet causing entity (Ender Dragon), resolve multipart parts, and tag jeg:bullet as always_hurts_ender_dragons.
- Fixed magazine-fed servers so extended-mag and drum-mag attachments can no longer be installed on guns or used from old gun data to bypass magazine-fed reload behavior.
- Fixed magazine-fed reload swaps so full guns can replace the current magazine with a different valid magazine type, and reload completion validates the exact magazine selected when the reload began instead of re-scanning inventory.
- Fixed magazine-fed reload visuals so animated gun models show the old magazine type during the first half of reload and the new magazine type during the second half.
- Fixed interrupted reloads so switching away cancels reload progress and switching back replays the gun draw animation visibly instead of continuing or hiding a stale reload pose.
- Fixed first-person gun draw animations so they only trigger when switching from another hotbar item into the gun, not after inventory screen refreshes or reload state cleanup.
- Fixed reload animations ending early when an authored GeckoLib reload clip is longer than the gun's gameplay reload timer.
- Fixed first-person sprint animations so sprinting immediately after switching to a gun can interrupt lingering draw playback before firing.
- Fixed sword bayonet melee so V-key hits use reliable sword damage, target-center arc checks, and the proper barrel attachment transform.
- Fixed bayonet first-person animation priority so switching to a bayonet-equipped gun plays the draw animation and sprinting with a bayonet uses the bayonet charge animation instead of the normal run pose.
- Restored Forge 1.20.1 explosive-muzzle entity-hit ignition while reducing explosive-muzzle armor piercing by 25% for balance.
- Fixed draw, reload, shoot, sprint, idle, and melee animation priority so first-person GeckoLib controllers recover cleanly after reload cancellation, hotbar switches, and local gunfire.
- Fixed grenade launcher grenades so launcher-fired grenades explode promptly instead of using an excessive fuse.
- Fixed telescope-sight ADS mouse sensitivity so scoped bolt-action aiming slows the mouse further.
- Fixed the attachment screen mod label for built-in JEGN guns.
- Removed temporary animation and overheat debug logging added during the reload/draw diagnosis pass.

### Documentation
- Documented magazine-fed extended/drum magazine item parity and capacity-attachment gating.
- Updated the NeoForge 1.21.1 attachment-port sync notes with the final draw/reload replay behavior and triggerable draw controller handoff.

## 1.6.2 - 2026-05-27

### Changed
- Rebalanced damaged sky ship armada loot so pistol and rifle ammo are more common while iron and lapis are less dominant.
- Tuned vehicle fall impact damage to scale more noticeably with drop height.

### Fixed
- Fixed gun/missile kills not awarding Free the End / MOB_KILLS; attribute player credit before damage, keep player as bullet causing entity (Ender Dragon), resolve multipart parts, and tag jeg:bullet as always_hurts_ender_dragons.
- Fixed high vehicle falls sometimes landing without impact damage.
- Fixed vehicle impact sounds playing inconsistently and stopped vehicle sounds from consuming streaming sound handles.
- Fixed vehicle machine gun and coaxial machine gun fire sounds so sustained fire plays reliably.
- Fixed Waterpipe Shotgun reload animation falling into missing segmented reload clips.

## 1.6.1 - 2026-05-25

### Theme
- Enemy vehicle spawning and recovery.

### Added
- Added an admin login tip showing `/justEnoughGuns config vehicle enemySpawning enabled false` so server admins can disable enemy vehicle spawning.

### Fixed
- Fixed gun/missile kills not awarding Free the End / MOB_KILLS; attribute player credit before damage, keep player as bullet causing entity (Ender Dragon), resolve multipart parts, and tag jeg:bullet as always_hurts_ender_dragons.
- Fixed enemy BMP2 recovery after server restarts and improved unstuck behavior when enemy vehicles block each other.
- Fixed truck model collision coverage while keeping large AABB collision and ram damage disabled.

## 1.6.0 - 2026-05-23

### Added
- Added vehicle muzzle flare visuals and missile explosion effects.
- Added a server vehicle assembly toggle with action bar feedback when vehicle assembly is disabled.
- Added an action bar prompt when using a vehicle container without a crowbar.

### Changed
- Reworked gunner growth and loadout progression with per-type progression data and configurable mob scaling commands.
- Tuned bolt rifle gunner progression and increased minigun armor-piercing strength.
- Refined the mob config command hierarchy for gunner spawn, growth, armor, and weapon tuning.
- Added configurable gunner terrain placement controls.

### Fixed
- Fixed gun/missile kills not awarding Free the End / MOB_KILLS; attribute player credit before damage, keep player as bullet causing entity (Ender Dragon), resolve multipart parts, and tag jeg:bullet as always_hurts_ender_dragons.
- Fixed vehicle entity collision opt-in and aligned vehicle collision bounds with OBB data.
- Fixed OBB vehicle entity collision, including speedboat collision behavior.
- Moved and tuned the MI-28 dismount position to keep players clear of missile pods.
- Fixed server-side class loading by keeping client-only vehicle effect code off dedicated servers.
- Fixed gunner spawn and progression scaling so natural spawns and spawn eggs receive the intended loadouts.
- Fixed oversized gunner ammo drops.
- Fixed rocket gunner friendly-fire aggro.
- Fixed faction raid startup scheduling.
- Fixed gunner support block placement pacing.

### Removed
- Removed obsolete joyous armor plate item remnants and loot references.

## 1.6.0-pre - 2026-05-16

### Added
- Added the configured vehicle system with data-driven vehicles, vehicle inventories, assembling recipes, charging station support, repair tools, missile and decoy entities, vehicle HUDs, vehicle controls, and dedicated renderers.
- Added the LAV-150, BMP-2, speedboat, truck, AH-6, MI-28, A-10, TOM-6, HPJ-11, laser tower, and waveforce tower vehicle content and assets.
- Added SuperbWarfare-aligned vehicle weapons, missiles, sounds, icons, models, textures, recipes, and assembly data.

### Changed
- Tuned land, boat, and aircraft vehicle handling, camera behavior, seat positions, passenger visibility, weapon stations, reverse speeds, collision boxes, armor profiles, and damage behavior.
- Tuned LAV-150 and BMP-2 weapon, mobility, turret, missile, and armor behavior.
- Increased vehicle charging station throughput and added repair-tool vehicle support.
- Increased speedboat, LAV-150, and BMP-2 smoke-screen height, thickness, and density.

### Fixed
- Fixed gun/missile kills not awarding Free the End / MOB_KILLS; attribute player credit before damage, keep player as bullet causing entity (Ender Dragon), resolve multipart parts, and tag jeg:bullet as always_hurts_ender_dragons.
- Fixed vehicle sync, dismount, ghosting, menu validation, hotbar selection, reload HUD, missile lock, target-warning, and blocked-wall handling issues.
- Fixed MI-28 co-pilot weapon state, MI-28 turret pitch limits, speedboat turret control, BMP-2 target road speed, vehicle ammo display names, and duplicate vehicle reload timer display.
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
- Restored balanced gun stats and kept recent first-person pose fixes.

### Documentation
- Documented the ballistic armor interception formula and durability pressure model.

## 1.4.2 - 2026-04-27

### Added
- Added NeoForge 1.21.1 combat HUD rendering for gun name, current ammo, reserve ammo, magazine reserve counts, timer bars, and hit markers.
- Added NeoForge custom crosshair rendering with dynamic crosshair support tied to current ballistic spread.
- Added S2C hit marker feedback for successful living-entity bullet hits.
- Added configurable Phantom Gunner death explosions with `/justEnoughGuns config mob phantom deathExplosion`.

### Changed
- Replaced periodic ammo actionbar updates with the right-side combat HUD while keeping contextual warning prompts.
- Updated timer rendering to use `textures/gui/timer/overheat.png` for overheat and preserve water-cooling progress.
- Rebalanced dynamic spread penalties:
  - rifle, sniper, and `light_machine_gun` walking spread uses `3.30x`, sprinting spread uses `5.50x`, and firing spread cap uses `2.70x`,
  - pistol and SMG walking spread uses `1.425x`, sprinting spread uses `2.475x`, and firing spread cap uses `1.725x`.
- Reduced `light_machine_gun` passive cooling speed to 50% of the previous value.
- Reduced `minigun` overheat gain from `8/6` heat per shot to `6/6`.

### Fixed
- Fixed gun/missile kills not awarding Free the End / MOB_KILLS; attribute player credit before damage, keep player as bullet causing entity (Ender Dragon), resolve multipart parts, and tag jeg:bullet as always_hurts_ender_dragons.
- Fixed dynamic crosshair not reflecting movement spread before the first shot.
- Fixed hit markers triggering on block impacts by only sending them after successful living-entity damage.
- Fixed magazine-fed guns showing "No ammo" instead of "No compatible magazine" when no suitable loaded magazine is available for reload.

## 1.3.1 - 2026-02-19 (NeoForge 1.21.11 v1.3.1 Sync + Bow Removal)

### Added
- Backported faction patrol/raid runtime flow from NeoForge 1.21.11 v1.3.1, including `Faction Omen` effect, related commands, and scheduler/spawn helpers.
- Synced `faction_omen` effect icon and localization keys (`message.jeg.faction_patrol.*`, `message.jeg.faction_raid.home_triggered`, `effect.jeg.faction_omen`) into NeoForge 1.21.1.

### Changed
- Synced 1.3.1 gunner spread scaling behavior to NeoForge 1.21.1 (non-player spread multiplier and shotgun spread multiplier paths).

### Removed
- Temporarily hard-removed non-vanilla bows (`compound_bow`, `primitive_bow`) from NeoForge 1.21.1:
  - removed gun definitions and gameplay/client mapping references,
  - removed bow recipes and bow-specific item/model resources,
  - removed bow localization entries.

## 1.3.0 - 2026-02-19 (1.21.1 Service Rifle ADS Visibility + Handguard Hide)

### Changed
- In first-person, forced `service_rifle` aiming-related bones visible: `railing`, `iron_sight`, `modified_iron_sight`, `stock_iron_sight`.
- In first-person, forced `service_rifle` handguard bones hidden: `handguard`, `light_handguard`, `tactical_handguard`, `weighted_handguard`.
- Lowered `service_rifle` ADS height by a medium step: ADS extra uplift `0.045F` -> `0.020F`.

## 1.3.0 - 2026-02-19 (1.21.1 ADS Raise Pass: Burst + Shotgun/SMG + Hypersonic Centering)

### Changed
- Raised `burst_rifle` ADS height slightly by changing ADS extra uplift from `0.000F` to `0.010F`.
- Raised `burst_rifle` ADS height again slightly by increasing its ADS extra uplift from `0.010F` to `0.020F`.
- Raised `burst_rifle` ADS height slightly again by increasing its ADS extra uplift from `0.020F` to `0.030F`.
- Raised ADS height for shotgun family and `custom_smg`/`phantom_smg` by setting their ADS extra uplift to `0.075F`.
- Raised `supersonic_shotgun` ADS height by a medium-small amount, increasing its ADS extra uplift from `0.020F` to `0.045F`.
- Lowered `service_rifle` ADS height slightly by moving it from default uplift (`0.060F`) to the stable uplift tier (`0.050F`).
- Lowered `service_rifle` ADS height slightly again by reducing ADS extra uplift from `0.050F` to `0.045F`.
- Lowered `service_rifle` ADS height by a medium step by reducing ADS extra uplift from `0.045F` to `0.020F`.
- Added first-person `service_rifle` bone-visibility override:
  - force-show aiming-related bones (`railing`, `iron_sight`, `modified_iron_sight`, `stock_iron_sight`),
  - force-hide handguard bones (`handguard`, `light_handguard`, `tactical_handguard`, `weighted_handguard`).
- Kept previous low-uplift retunes for `flamethrower` and `light_machine_gun` (`0.020F`) and preserved stable-anchor group behavior.
- Centered `hypersonic_cannon` in ADS by shifting `adsX` from `0.35F` to `0.24F`.

## 1.3.0 - 2026-02-19 (1.21.1 ADS Retune: Burst/Flamethrower/Supersonic + Global Others Up)

### Changed
- Raised global ADS extra-height baseline for "other guns" from `0.050F` to `0.060F` (`adsExtraHeight` default path), so non-exempt weapons aim slightly higher.
- Kept these weapons unchanged at their previous ADS uplift level (`0.050F`): `hollenfire_mk2`, `infantry_rifle`, `blossom_rifle`, `subsonic_rifle`, `soulhunter_mk2`.
- Kept `combat_rifle` excluded from ADS extra uplift (`0.0F`) as parity anchor.
- Slightly raised `rocket_launcher` ADS net height indirectly by letting it receive the new default ADS uplift path.
- Applied medium-large ADS downshift for `burst_rifle` via dedicated compensation override: `LegacyComp(0.60F, 0.68F, -0.03F)` and zero ADS extra uplift.
- Lowered `flamethrower` ADS (medium-small) and shifted its overall pose left/down:
  - pose `hipX/hipY`: `0.62/-0.38` -> `0.56/-0.42`
  - pose `adsX/adsY`: `0.34/-0.48` -> `0.28/-0.52`
  - ADS extra uplift reduced to `0.020F`.
- Added dedicated `SUPSERSONIC_SHOTGUN_PROFILE`:
  - ADS lowered slightly-medium (`adsY`: `-0.52` -> `-0.56`)
  - ADS moved forward medium (`adsZ`: `-0.78` -> `-0.86`)
  - ADS extra uplift reduced to `0.020F`.
- Applied slight ADS uplift for `light_machine_gun` by moving it from no ADS extra uplift to `0.020F`.

## 1.3.0 - 2026-02-19 (1.21.1 ADS Coverage Correction + Targeted Recalibration)

### Changed
- Corrected global ADS extra-height coverage so it applies to all guns except only `light_machine_gun` and `combat_rifle`.
- Lowered `soulhunter_mk2` hip (non-ADS) height to a medium-lower profile while keeping its ADS net height near previous level.
- Slightly increased `rocket_launcher` ADS net height via dedicated compensation re-tuning under the corrected global ADS uplift.
- Recalibrated `minigun` ADS dedicated compensation to keep net ADS height stable under the broader global ADS uplift.

## 1.3.0 - 2026-02-19 (1.21.1 ADS Height Batch Retune)

### Changed
- Lowered ADS height moderately for `soulhunter_mk2` and `minigun` by reducing their dedicated ADS compensation targets.
- Lowered ADS height slightly for `rocket_launcher` and shifted its ADS pose slightly left by reducing `rocket_launcher` `adsX`.
- Increased global ADS extra height uplift for all other guns to `0.050F` while excluding `light_machine_gun`, `combat_rifle`, `rocket_launcher`, `minigun`, and `soulhunter_mk2`.

## 1.3.0 - 2026-02-19 (1.21.1 Visibility + ADS Height Retune)

### Changed
- Fixed first-person hand visibility for `rocket_launcher` and `minigun` by forcing dual-arm rendering and replacing their arm transforms with in-frame neutral heavy-arm transforms.
- Lowered `typhoonee` first-person height to a medium-lower profile: `LegacyComp(0.98F, 1.12F, -0.06F)`.
- Greatly lowered `soulhunter_mk2` first-person height with a dedicated override: `LegacyComp(0.22F, 0.30F, -0.04F)`.
- Added an ADS-only extra height uplift for all guns except `light_machine_gun` and `combat_rifle` via `adsExtraHeight(...)`.

## 1.3.0 - 2026-02-19 (1.21.1 Typhoonee Downshift + RPG/Minigun Arm Visibility)

### Changed
- Reduced `typhoonee` first-person compensation from `LegacyComp(1.70F, 1.86F, -0.06F)` to `LegacyComp(1.20F, 1.34F, -0.06F)` to move the weapon substantially lower while keeping it visible.
- Split `rocket_launcher`/`minigun` first-person pose mapping into body-vs-arm responsibilities:
  - kept the currently tuned swapped gun body offsets/scales,
  - restored arm-side behavior and arm transforms to their original weapon ownership to prevent missing-hands frames.

## 1.3.0 - 2026-02-19 (1.21.1 Typhoonee First-Person Visibility Hotfix)

### Changed
- Added a dedicated `typhoonee` first-person compensation override in `GunItemClientExtensions` instead of sharing the generic heavy-weapon compensation bucket.
- Set `typhoonee` compensation to `LegacyComp(1.70F, 1.86F, -0.06F)` to keep the weapon body consistently inside the first-person view window on NeoForge 1.21.1.

## 1.3.0 - 2026-02-19 (1.21.1 Render-Path Flattening Follow-up)

### Changed
- Flattened first-person arm rendering path in NeoForge 1.21.1 to match NeoForge 1.21.11 behavior: `FirstPersonGunArmRenderEvents` now does not render event-based arm overlays by default.
- Kept first-person arm rendering authoritative in GeckoLib bone layer to avoid fallback-path motion flattening across heavy weapons (e.g. `minigun` vs `rocket_launcher`).
- Clarified per-gun compensation intent in `GunItemClientExtensions`: values are anchored by `combat_rifle` parity and used after render-path alignment.

## 1.3.0 - 2026-02-19 (1.21.1 Per-Gun Compensation Table Applied)

### Changed
- Replaced NeoForge 1.21.1 first-person legacy category-based compensation with an explicit per-gun compensation table in `GunItemClientExtensions`.
- Compensation now uses per-gun `hipY/adsY/z` values (linearly blended by ADS progress) derived from the `combat_rifle` visual parity anchor against NeoForge 1.21.11.
- Restored `combat_rifle` `GunPoseProfile` hip/ADS Y values back to NeoForge 1.21.11 baseline values and moved parity uplift responsibility into the per-gun compensation table.

## 1.3.0 - 2026-02-19 (1.21.1 First-Person Arm Visibility Root-Cause Fix)

### Fixed
- Fixed gun/missile kills not awarding Free the End / MOB_KILLS; attribute player credit before damage, keep player as bullet causing entity (Ender Dragon), resolve multipart parts, and tag jeg:bullet as always_hurts_ender_dragons.
- Fixed NeoForge 1.21.1 first-person hand invisibility caused by brittle reflective hand-render invocation:
  - Added a shared hand-render invoker (`HandRenderInvoker`) that supports both 5-parameter and 6-parameter `renderLeftHand/renderRightHand` signatures.
  - Removed duplicated reflection paths between arm-bone layer and event fallback, so both use one compatibility implementation.
- Fixed fallback starvation where event arm rendering was skipped only because GeoLib arm layer was "operational" even when no arm was actually drawn in the current visual flow.

### Changed
- Updated `GunFirstPersonArmsLayer` to publish a recent-render signal and let event fallback activate when no arm was rendered recently.
- Kept GeoLib arm layer active across transient failures (no hard one-way shutdown), with event fallback covering missing-arm frames.

## 1.3.0 - 2026-02-18 (1.21.1 First-Person Compensation Recalibration Follow-up)

### Changed
- Recalibrated NeoForge 1.21.1 first-person legacy compensation in `GunItemClientExtensions` to better match NeoForge 1.21.11 visual framing under the same `GunPoseProfile` parameter system.
- Increased global first-person Y baseline compensation and ADS-stage Y uplift so guns no longer sit excessively low in the 1.21.1 render baseline.
- Increased category-specific Y compensation for `RIFLE/SHOTGUN/SNIPER/LMG/HEAVY/default` groups to preserve relative weapon class posture while lifting overall sightline alignment.

## 1.3.0 - 2026-02-18 (1.21.1 First-Person Parameter-System Adaptation)

### Added
- Added `GunFirstPersonArmsLayer` for the NeoForge 1.21.1 branch (`src/main/java/ttv/migami/jeg/client/render/gun/layer/GunFirstPersonArmsLayer.java`) to attempt GeckoLib-bone-driven first-person arm rendering with runtime safety fallback.
- Added compatibility helpers in `AnimatedGunRenderer` to resolve first-person context and active hand from current render state (`currentPerspective`, `isFirstPersonContext`, `resolveRenderedHand`).

### Changed
- Updated `AnimatedGunRenderer` in NeoForge 1.21.1 to register the first-person arms layer (`addRenderLayer(new GunFirstPersonArmsLayer(this))`), aligning renderer composition with the newer profile-based first-person pipeline.
- Updated `FirstPersonGunArmRenderEvents` to act as fallback-only path: when bone-layer rendering is operational, event-based hand rendering is skipped.
- Updated `GunItemClientExtensions` to keep the 1.21.11 profile interpolation model while adding 1.21.1-specific baseline compensation:
  - global Y/Z baseline compensation,
  - ADS extra Y compensation,
  - category-group compensation (`RIFLE/SHOTGUN/SNIPER/LMG/HEAVY/default`) via `GunCategory`.

### Fixed
- Fixed gun/missile kills not awarding Free the End / MOB_KILLS; attribute player credit before damage, keep player as bullet causing entity (Ender Dragon), resolve multipart parts, and tag jeg:bullet as always_hurts_ender_dragons.
- Fixed first-person guns appearing significantly too low in NeoForge 1.21.1 after profile-system migration by introducing explicit legacy baseline compensation in the hand-transform stage.
- Fixed first-person arm/gun reference-frame drift by prioritizing bone-driven arm rendering and demoting event overlay rendering to compatibility fallback only.

## 1.2.3 - 2026-02-14

### Changed
- Reworked `grenade_launcher`: reduced projectile travel range, aligned launcher grenade explosion damage with direct-thrown `grenade`, and made launched grenades explode immediately on any entity hit.
- Synced gun `damage` and `projectileAmount` values with `Just-Enough-Guns-NeoForge-1.21.11` across branches.
- Rebalanced weapon crafting costs to align with 1.20.1 baselines and current 1.21.x weapon value (hybrid burst + sustained output).
- Rebalanced core ammo economy (`pistol_ammo`, `rifle_ammo`, `shotgun_shell`, `rocket`) to keep high-efficiency loadouts in line with progression.
- Rebalanced `light_machine_gun`: slightly increased damage and updated handling balance.
- Rebalanced `minigun`: higher practical fire output, lower recoil, and reduced per-shot damage.
- Updated `minigun` trigger behavior to fire 5 rounds per trigger for both players and AI.
- Removed trail flame particles from direct-fire (non-drop ballistic) weapons.
- Standardized gunfire audible range to 120 blocks.
- Greatly increased default natural `terror_phantom` spawn chance to `0.03` (3%).
- Increased `terror_phantom` health to `180` and `bound_terror_phantom` health to `200`.

### Fixed
- Fixed gun/missile kills not awarding Free the End / MOB_KILLS; attribute player credit before damage, keep player as bullet causing entity (Ender Dragon), resolve multipart parts, and tag jeg:bullet as always_hurts_ender_dragons.
- Fixed missing `gunner_spawn_egg` texture issues across synced branches.
- Removed `abstract_gun` from Terror Phantom reward/supply barrel outputs, including loot-table and fallback fill paths.
- Fixed raid scheduler `ConcurrentModificationException` crash during post-death terror raid wave execution.
- Fixed terror raid mob attrition caused by raid-on-raid friendly fire and invalid aggro redirection.
- Fixed terror phantom death-phase crash caused by duplicate follow-range modifier application during raid spawn.
- Hardened terror phantom death resolution to ensure one-time death completion and prevent death-phase lockups.

### Added
- Terror raid waves now target nearby players directly.
- Raid wave interval and wave counts are configurable.
- Terror raid now shows a village-raid-style boss bar for active waves.

> Note: NeoForge 1.21.1 branch applies these 1.3.0 changes with behavior-equivalent backports where APIs differ.

## 1.3.0 - 2026-02-15

### Added
- NeoForge 1.21.11: GeckoLib v5 animation support for guns and Terror Phantom variants (Guardian/bound variant shares model/animations and stays in sync with Terror Phantom; texture differs).
- Added a dev smoke-test run config (`runClientJoinLocal`) for quickly joining a local server instance.

### Fixed
- Fixed gun/missile kills not awarding Free the End / MOB_KILLS; attribute player credit before damage, keep player as bullet causing entity (Ender Dragon), resolve multipart parts, and tag jeg:bullet as always_hurts_ender_dragons.
- Fixed client crash on world join caused by incorrect GeckoLib v5 animation resource identifiers (using `.animation` in the id caused GeckoLib to look for `*.animation.animation.json`).
- Fixed NeoForge datapack recipe parse error for `typhoonee` due to invalid shaped-recipe key ingredient format.

## 1.3.0 - 2026-02-16

### Changed
- Reworked NeoForge 1.21.11 first-person gun handling to match 1.20.1 gameplay intent: left click shoots, right click handles ADS.
- Added profile-driven first-person pose tuning via `GunPoseProfile`, including per-gun hip/ADS transforms and explicit `leftArm/rightArm` transform fields.
- Expanded major weapons to explicit profile entries and enabled broad profile reuse for fast iteration (`CUSTOM_SMG_PROFILE`, heavy weapon profiles, etc.).
- Unified multiple weapon groups to shared first-person tuning profiles (rifle family, selected heavy/launcher variants, selected shotgun/bow variants during tuning pass).

### Fixed
- Fixed gun/missile kills not awarding Free the End / MOB_KILLS; attribute player credit before damage, keep player as bullet causing entity (Ender Dragon), resolve multipart parts, and tag jeg:bullet as always_hurts_ender_dragons.
- Fixed first-person arm visibility/placement regressions introduced during 1.21.11 migration (arms occluding camera, detached offhand, and weapon framing drift).
- Added first-person arm rendering controls so per-weapon arm visibility can be configured through profile data (including launcher-specific behavior).
- Integrated client shoot request networking and `GunItem` shoot entrypoint normalization for stable client/server fire flow in 1.21.11.
- Fixed gun rendering in non-first-person contexts (third-person/inventory/GUI/ground/fixed) by restoring a strict vanilla base-model fallback path while keeping GeckoLib for first-person only.
- Prevented transform stacking between GeckoLib and vanilla item display transforms in non-first-person contexts, resolving "floating/invisible/air-like" gun renders.
- Temporarily hard-reverted gun item definitions from `minecraft:special` to `minecraft:model` (1.21.10-style) to guarantee stable third-person/inventory/GUI rendering while GeckoLib item-special pipeline issues are isolated.
- Switched gun item models to `minecraft:select` + `minecraft:display_context`: first-person (`firstperson_righthand`/`firstperson_lefthand`) uses GeckoLib special rendering, while all other contexts use vanilla `minecraft:model` fallback.

## 1.3.0 - 2026-02-16 (Ballistics And Trail Tuning)

### Changed
- Reworked bullet trail rendering in NeoForge 1.21.11 toward 1.20.1 behavior (legacy-style trail growth and per-bullet trail updates from server payloads).
- Updated trail rendering/material setup during visual parity tuning to stabilize visibility and color readability in-game.
- Reduced muzzle smoke (`SMOKE`) spawn chance to `25%` per shot and kept it muzzle-only for both player and AI firing paths.
- Synced spread values to 1.20.1 baselines for `light_machine_gun`, `minigun`, and shotgun family weapons (`double_barrel_shotgun`, `pump_shotgun`, `repeating_shotgun`, `holy_shotgun`, `supersonic_shotgun`, `waterpipe_shotgun`).
- Restored bullet launch speed to direct `stats.projectileSpeed()` for both player and AI paths after temporary slowdown tuning.

### Fixed
- Fixed gun/missile kills not awarding Free the End / MOB_KILLS; attribute player credit before damage, keep player as bullet causing entity (Ender Dragon), resolve multipart parts, and tag jeg:bullet as always_hurts_ender_dragons.
- Fixed multiple bullet trail visibility regressions encountered during 1.21.11 parity iteration (invisible/over-transparent/over-dark trail states depending on render path).

## 1.3.0 - 2026-02-16 (Spawn And Recoil Follow-up)

### Changed
- Reduced default natural `terror_phantom` conversion chance and added time-based spawn scaling controls so gunner/terror conversion rates ramp from early-game values to capped late-game values.
- Added a near-area cap to prevent multiple naturally spawned `bound_terror_phantom` entities from appearing too close together.
- Updated `minigun` trigger behavior to remove the extra per-trigger burst and match other guns (single shot per trigger event).
- Re-tuned NeoForge 1.21.11 shooter backstep recoil repeatedly toward lower force and restored vertical recoil contribution (using full look vector), with global server config scaling support.

### Fixed
- Fixed gun/missile kills not awarding Free the End / MOB_KILLS; attribute player credit before damage, keep player as bullet causing entity (Ender Dragon), resolve multipart parts, and tag jeg:bullet as always_hurts_ender_dragons.
- Set summoned `phantom_gunner` max health to `19` HP when created by `terror_phantom` summon flow.
- Added block-hit impact animation playback for bullet-vs-block hits (vanilla block impact particle event), controlled by server config.

## 1.3.0 - 2026-02-16 (1.20.1 Ballistics Parity Implementation)

### Changed
- Implemented 1.20.1-style bullet trajectory parity for bullet-class firearms in NeoForge 1.21.11, including legacy spread vector math, ADS-aware spread scaling, and server-side burst spread tracking.
- Switched legacy bullet trail synchronization from per-tick bullet updates to spawn-time payload dispatch with client-side trail simulation (position, gravity, age, and distance culling).
- Added C2S aiming-state sync payload to support server-authoritative ADS spread behavior parity.
- Updated player and AI bullet fire paths to dispatch trail payloads at projectile spawn for pellet-safe multi-projectile support.
- Aligned bullet-class gravity handling to 1.20.1 baseline behavior while keeping special projectile weapon behavior intact.

### Fixed
- Fixed gun/missile kills not awarding Free the End / MOB_KILLS; attribute player credit before damage, keep player as bullet causing entity (Ender Dragon), resolve multipart parts, and tag jeg:bullet as always_hurts_ender_dragons.
- Fixed shotgun multi-pellet damage collapsing to single effective hits by restoring 1.20.1-style post-hit invulnerability reset (`invulnerableTime = 0`) for player-fired bullet impacts.
- Fixed pellet cross-interference in legacy entity ray checks by ignoring bullet-on-bullet collisions in closest-hit resolution.

## 1.3.0 - 2026-02-16 (Gunner Spawn Egg Icon Fix)

### Fixed
- Fixed gun/missile kills not awarding Free the End / MOB_KILLS; attribute player credit before damage, keep player as bullet causing entity (Ender Dragon), resolve multipart parts, and tag jeg:bullet as always_hurts_ender_dragons.
- Fixed NeoForge 1.21.11 gunner spawn egg item icons incorrectly sharing the zombie gunner base egg appearance.
- Updated gunner spawn egg item model `layer0` textures to match each corresponding vanilla mob egg base (skeleton/stray/pillager/vindicator/piglin family/drowned/etc.), while preserving the JEG helmet overlay layer.

## 1.3.0 - 2026-02-16 (Terror Phantom Spawn Cadence And Timeout)

### Added
- Added a global natural Terror Phantom spawn cadence gate: at most one natural Terror Phantom conversion can occur every 10 in-game days.
- Added per-entity inactivity timeout for Terror Phantom variants: if not attacked for 1 in-game day, the entity despawns automatically.

### Changed
- Persisted each Terror Phantom's last-attacked game-time data through save/load so inactivity despawn timing remains consistent across chunk unloads/reloads.

## 1.3.0 - 2026-02-16 (Bound Terror Phantom Projectile Protection)

### Added
- Added configurable projectile-protection scaling for `bound_terror_phantom` (guardian variant) using a vanilla-like Projectile Protection reduction formula.
- Added server config `boundTerrorPhantomProjectileProtectionLevel` (default `1`, range `0-20`) to control guardian projectile damage reduction strength.
