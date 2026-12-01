# Nuclear Radiation Compatibility

Compatibility and optimisation addon for [Nuclear Radiation](https://github.com/igentuman/Nuclear-Radiation) by igentuman.

Minecraft 1.21.1, NeoForge 21.1.x, Java 21. HBM's Nuclear Tech Mod, NTM Space Continuum, Mekanism, Create Nuclear, Create: CROWNS, Alex's Caves, Pollution of the Realms, Pollutant Pump, Advanced Chimneys, Burnt and YACL are optional.

**Nuclear Radiation is required.** Without it this mod does nothing, and the game warns about the missing dependency when it starts.

## What it does

Makes radiation and nuclear mods work together with Nuclear Radiation instead of next to it. Either the mods understand each other and add what the other lacks, or Nuclear Radiation handles all the radiation and the other mod's own simulation is switched off, so two radiation systems never run in parallel and cost server time. It also trims some of Nuclear Radiation's own server cost.

## Supported features

**HBM's Nuclear Tech Mod / NTM Space Continuum**
- Radiation mode is set per compat (`radiationMode`), or follows `radiation.defaultMode`.
- `MIRROR` mode: each mod keeps its own simulation. The HBM radiation at a player is mirrored into Nuclear Radiation, strong Nuclear Radiation sources raise HBM's chunk radiation a little so HBM geigers agree, and HBM's dose is switched off where the bridge covers the player.
- `NR_ONLY` mode (recommend): Nuclear Radiation does all radiation work. HBM keeps writing and reading radiation, the values are kept per 16x16x16 section and sent to Nuclear Radiation as sources. HBM's own simulation is skipped. Radiation spreads between sections and still kills grass and leaves through HBM's block decay.
- HBM elements Nuclear Radiation lacks (Tc-99, Xe-135, Au-198, Pb-209, At-209, Ra-226, Ac-227, Schrabidium, Ghiorsium, Balefire) are added to it, and HBM items get a binding in `NR_ONLY` mode.
- NTM Space dimensions get their own radiation scale. Cm-242, Cm-244, Es-253 and Es-255 are added.

**Mekanism**
- Nuclear Radiation's radiation shows in the Geiger counter, Dosimeter and HUD.
- Mekanism's own radiation damage can be skipped so a player is not hurt twice.

**Create Nuclear**
- Nuclear Radiation already switches off Create Nuclear's own dose, effect and damage. This mod gives it the radioactive items and irradiated biomes Create Nuclear defines, so they are not lost: items get a binding, a player in an irradiated biome gets a source.

**Create: CROWNS**
- Running fuel assemblies become Nuclear Radiation sources, so standing next to a reactor is dangerous.

**Alex's Caves (NeoForge 1.21.1 port)**
- A player carrying the Irradiated effect gets a Nuclear Radiation source that follows them, strength per effect level.
- `NR_ONLY` mode: the effect stays as a status marker but no longer deals its own damage, and the radioactive items (uranium, waste, fissile core ...) get a Nuclear Radiation binding instead of rolling the effect from the inventory.
- The hazmat suit protects against Nuclear Radiation.

**Pollution of the Realms (radioactive dust)**
- Smelting or cooking a radioactive item in a furnace, smoker, blast furnace or campfire releases part of its activity as dust into the air of that chunk.
- The dust drifts downwind (the wind PotR reports), disperses over time and becomes a Nuclear Radiation source you can measure. Rain washes it down as ground fallout, acid rain (PotR sulfur pollution present) washes it down faster.
- Fire over a contaminated chunk lifts the fallout back into the air.
- PotR respirators protect against Nuclear Radiation particles and gas.

**Pollutant Pump**
- The pump cleans the airborne activity of a chunk together with the pollutant it sucks. Venting into open air moves the activity to the vent.

**Advanced Chimneys**
- Dust of a furnace below a chimney is released at the top of the chimney, so it rises higher before it drifts.

**Burnt**
- Burnt's long lasting fires lift more fallout back into the air.

**Nuclear Radiation**
- Radius cap for the entity scan, throttled mutation checks, entity filter by mod id or entity tag.

## Safety checks

A compat only starts when its target looks the way it was written for. If a mod updates and something changed, it turns itself off and `/nrc status` tells why. A compat that keeps throwing errors also turns itself off, `/nrc reenable <module>` brings it back. Turning a compat off in the config also keeps its mixins from being applied after the next restart.

## Config

Open it from the mod list (YACL gives a search bar) or edit `config/nuclearradiationcompatibility-common.toml`.

- **Radiation**: `defaultMode` (`NR_ONLY` or `MIRROR`) for every compat that is set to `INHERIT`, plus the version policy and the error limit.
- **Compat**: one group per supported mod with its own `enabled`, its own `radiationMode` where the mod has radiation of its own (HBM, Mekanism, Alex's Caves) and its own calibration values. Nothing here needs the other mods to be installed.
- **Logging**: `NORMAL`, `DEBUG` (what the compats decide) or `VERBOSE` (every line, only for bug reports).

## Radiation maths

Nuclear Radiation measures in Sv/h, HBM in RAD/s, and 1 RAD/s equals 36 Sv/h. A compat makes a Nuclear Radiation source of `foreign value x calibration` Bq. When you do not use `NR_ONLY`, or the other mod's numbers feel off, tune the calibration:

```
expected Sv/h = foreign RAD/s x 36
new calibration = current calibration x expected Sv/h / measured Sv/h
```

For HBM the calibration is `bqPerHbmRad`. Stand still for about 10 seconds and run `/nrc radstatus`: it prints the expected dose, what Nuclear Radiation measures and the suggested value. Mods without a RAD/s value (Create Nuclear `biomeBqPerValue`, CROWNS `bqPerActivity`, Alex's Caves `bqPerEffectLevel`) use the same idea with the Sv/h you want: `new = current x wanted / measured`.

## Datapack hooks

- Entity tag `nuclearradiationcompatibility:nr_skipped_entities`: mobs Nuclear Radiation does not simulate.
- Item tag `nuclearradiationcompatibility:binding_excluded`: HBM items that get no automatic binding.

## For addon developers

Package `me.thanhtnt2.nrcompat.api`: `CompatModule` and `RegisterCompatModulesEvent` (mod bus) to add a module, `ForeignSourceBridgeEvent` (game bus, cancellable) to keep an entity out of the HBM bridge, `NrcApi` to read module states.

## Commands

`/nrc` or `/nrc status`, `/nrc reenable <module>`, `/nrc radstatus` (permission level 2).

## Building

Open the folder in IntelliJ IDEA, let Gradle sync, run the `build` task. The jar is in `build/libs`. The YACL jar in `libs/` is compile-only and is not bundled.

## License

MIT, see `LICENSE`. Credits in `NOTICE.md`.
