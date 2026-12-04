# Changelog

## 1.5.0

- New: GregTech (GTCEu Modern 7.x) support. Radioactive materials irradiate through Nuclear Radiation: every item GregTech's hazard system calls radioactive gets a binding with the isotope of its material, strength `hazard multiplier x ingots x itemBqPerUnit`. In `NR_ONLY` a mixin on `HazardProperty.getValidHazardMaterial` hides those materials from GregTech, so its carcinogen does not run next to Nuclear Radiation's damage. GregTech's protective equipment (`gtceu:ppe_armor`) protects against Nuclear Radiation. Own `guard` package: `GtApi` validates every class and field it reads, `GtGuard` keeps our scans out of the hiding. Options under `compat.gregtech`.
- New: Curios support. A Geiger Counter or Dosimeter in a Curios slot shows on the radiation HUD, a worn Geiger Counter clicks. Options under `compat.curios`.
- `/nrc radstatus` and `/nrc status` list both new modules and mixins.

## 1.4.2

- Nuclear Bomb Bay: the compat is now specific. Every Alex's Caves nuclear explosion leaves fallout, bombs of the bay are marked through a mixin on `TinyNuke.boom` and scaled by `compat.detonations.nukeBayMultiplier`. Removed: the `nuclear_explosions` tag, `NuclearDetonations`, `defaultBlastRadius`, `NRC.detonate` and `NRC.radiusOf`. The module is now `nuke_fallout_bridge` and needs Alex's Caves.
- Radiation sources are never lost silently: when Nuclear Radiation keeps no source (spot taken, below its minimum) the bridges skip it instead of failing. Sources are placed on the next free block above.
- Error counts of a compat start again after `errorWindowMinutes` (10) without an error.
- Config changes refresh the compats on the server thread. Ledgers are written right before Nuclear Radiation saves the world.
- HBM `NR_ONLY`: radiation levels are saved when the takeover stops and restored when it starts again, NTM Space dimensions use their scale for the sources too.
- `nearbyRadiusCap` default is 64, the value Nuclear Radiation uses itself.
- Armor guard errors no longer break Nuclear Radiation's entity loop. Furnace and campfire hits count only when dust was released. Alex's Caves and Mekanism stay active when only their optional mixins are missing and say so in the status.
- Player mirrors keep ledger lines of sources that could not be removed.
- Config comments for Mekanism and the NTM Space scale corrected.

## 1.4.1

- New: Nuclear Bomb Bay support and nuclear detonation. A nuclear explosion leaves hot spots at ground zero and in two rings around it, plus fallout that joins the PotR air and drifts with the wind. Alex's Caves bombs and the Nuke Bay work out of the box (Alex's Caves 2.0.3 NeoForge port), other mods add their explosion entity to the tag `nuclear_explosions`, call `NuclearDetonations.detonate` or use KubeJS. Hot spots fade over `hotSpotMinutes` and are saved with the world. Options under `compat.detonations`, test command `/nrc detonate <blastRadius>`.
- New: Burnt Additions support. Breathing helmets (the Gas Mask) protect against airborne radiation, Soul Fire, Flaming Tar, Devil Flames and eruptions lift ground fallout. Options under `compat.burnt_additions`.
- New: KubeJS bridge. The `NRC` object in server scripts: change or replace the radiation calculation of any player bridge (an alternative to the calibration in the config), shape or trigger detonations, add sources, armor protection and radioactive items. Options under `compat.kubejs`, guide in `docs/kubejs.md`. The plugin is compiled only when the KubeJS and Rhino jars are in `libs/`.
- `ForeignSourceBridgeEvent` has `setAbsoluteBq()`, which skips the config calibration. All player bridges, HBM included, honour it.
- New API: `NuclearDetonationEvent`, `NuclearDetonations`, entity tag `nuclear_explosions`.
- A mixin rule can now name several targets, each is checked on its own.

## 1.4.0

- New: SQ-Nuclear support. A player's SQ-Nuclear radiation becomes a Nuclear Radiation source, SQ-Nuclear's hazmat suit and respirator protect against Nuclear Radiation (a respirator without filter time does not), and in `NR_ONLY` Nuclear Radiation deals the damage instead of SQ-Nuclear's radiation sickness. Options under `compat.sq_nuclear`.
- `ForeignSourceBridgeEvent` is now posted by every player bridge (HBM, Create Nuclear, Alex's Caves, SQ-Nuclear). Cancelling it removes the player's source.
- The respirator filter mixin is now shared (`ArmorGuardMixin`), any compat can hide gear that has run out from Nuclear Radiation.
- HBM: the extra isotopes are registered when the compat starts, so an incompatible Nuclear Radiation shows as `API_MISMATCH` right away.

## 1.3.1

- PotR respirators no longer protect against Nuclear Radiation once PotR counts them as not working (filter used up or broken). New option `compat.potr.respiratorFilterCheck`.
- Burnt: fallout drifts with Burnt's wind (direction and strength), smouldering and igniting blocks lift fallout back into the air. New options `smolderResuspension`, `smolderShare`, `igniteBurst`, `igniteShare`, `useBurntWind`, `windReferenceSpeed`, `windMaxFactor`. The Burnt mixin follows `compat.burnt.enabled`.
- PotR fallout decays by elapsed game time, also in unloaded chunks, and no longer loads chunks to refresh sources. Existing saves keep their fallout.
- Config screen: a compat whose mod is not installed shows "Not installed" and cannot be edited. Compat groups show their module state while a world is open, and switches that need a restart are marked.
- Optimisations: the mutation throttle now hooks Nuclear Radiation's mutation processor and counts samples instead of ticks (default off, `mutationCheckEveryNthCall` = 1), skip results are cached per entity type, mixin errors reach the guard instead of being swallowed, the radius cap is logged at start. Each optimisation mixin works on its own.
- HBM `NR_ONLY`: radiation sections are cleared on server start and stop, new option `maxSectionsPerLevel` limits the spreading.
- Reload handling uses Nuclear Radiation's own reload hooks (with the tag update as fallback) and runs once per reload.
- Config file reading no longer breaks on trailing comments. Duplicate module ids are ignored. `RegisterCompatModulesEvent` reaches the mod bus of every mod. Cheaper mixin hit counting.
- Documentation moved to `docs/features.md`, the README shows a table.

## 1.3.0

- Pollution of the Realms support. Radioactive items smelted or cooked release dust that drifts with PotR's wind, is washed down by rain (faster in acid rain), becomes Nuclear Radiation sources, and is lifted again by fire. PotR respirators protect against Nuclear Radiation particles and gas.
- Pollutant Pump support. The pump removes airborne activity together with the pollutant, and moves it to the vent when it vents into open air.
- Advanced Chimneys support. Dust is released at the top of the chimney above the furnace.
- Burnt support. Burnt's fires lift more fallout.
- New config groups `potr`, `pollutant_pump`, `adchimneys` and `burnt` in the Compat tab. The PotR mixins follow `compat.potr.enabled`.

## 1.2.0

- Alex's Caves support (NeoForge 1.21.1 port). Players with the Irradiated effect get a Nuclear Radiation source, the hazmat suit protects against Nuclear Radiation, and in `NR_ONLY` mode the effect and the radioactive items stop dealing their own damage and use Nuclear Radiation bindings instead.
- The config was rebuilt. Tabs: Radiation (shared settings, renamed from General), Compat (one collapsed group per mod, searchable in YACL) and Logging.
- Radiation mode is now set per compat. `radiation.defaultMode` is what a compat uses while it is set to `INHERIT`. It no longer lives inside the HBM section, so HBM does not have to be installed to change it.
- Mekanism `damageAuthority` was removed. `radiationMode` replaces it: `NR_ONLY` skips Mekanism's own damage, `MIRROR` keeps it.
- NTM Space has its own `registerIsotopes` switch.
- Logging level `VERBOSE` added above `DEBUG`. It logs every pass, guard result and mixin call.
- Mixin switches now follow the `enabled` options of the normal config, `config/nuclearradiationcompatibility-mixins.properties` is no longer used and can be deleted. A restart is needed for them.
- README explains the calibration formula.
- The config file layout changed. Old values are not carried over, the file is rewritten with defaults on the first start.

## 1.1.0

- Create Nuclear support: the radioactive items and irradiated biomes Create Nuclear defines now reach Nuclear Radiation (item bindings, biome sources).
- Create: CROWNS support: running fuel assemblies are Nuclear Radiation sources.
- `/nrc radstatus` shows the radiation around you, what Nuclear Radiation measures for it and the `bqPerHbmRad` value that would make the two match. Works in both HBM modes.
- `/nrc` alone shows the status.
- `/nrc status` counts the calls of the Nuclear Radiation optimisation mixins and the Mekanism damage mixin too.

## 1.0.1

- Fixed a crash on startup while creating the config file (NullPointerException in the choice options). The game now starts with a fresh config.

## 1.0.0

First release.

- HBM bridge with two modes. `MIRROR` keeps both simulations and links them around players, `NR_ONLY` lets Nuclear Radiation do all the radiation work and switches HBM's own simulation off.
- HBM elements Nuclear Radiation does not know (Tc-99, Xe-135, Au-198, Pb-209, At-209, Ra-226, Ac-227, Schrabidium, Ghiorsium, Balefire) are added to it. They are added again after every datapack reload.
- HBM items get a Nuclear Radiation binding in `NR_ONLY` mode, using HBM's own hazard value.
- NTM Space Continuum support: radiation scale for its dimensions and the extra elements Cm-242, Cm-244, Es-253, Es-255.
- Mekanism: the radiation Nuclear Radiation measures on an entity now shows in Mekanism's Geiger counter, Dosimeter and HUD. Mekanism's own damage can be skipped so a player is not hurt twice (issue #24 of Nuclear Radiation).
- Nuclear Radiation optimisations: cap on the entity scan radius, throttled mutation checks, entity filter by mod id or by entity tag.
- Every module checks its target before it starts: mod installed, version policy, native compat of the original mod, mixin target methods, reflection lookups, runtime handshake. A module that fails any of it turns itself off, and so does one that keeps throwing errors.
- `/nrc status`, `/nrc reenable <module>`, `/nrc radstatus`.
- YACL config screen, NeoForge's own screen when YACL is missing.
