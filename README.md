# Nuclear Radiation Compatibility

Compatibility and optimisation addon for [Nuclear Radiation](https://github.com/igentuman/Nuclear-Radiation) by igentuman.

Minecraft 1.21.1, NeoForge 21.1.x, Java 21. HBM's Nuclear Tech Mod, NTM Space Continuum, Mekanism, Create Nuclear, Create: CROWNS and YACL are optional.

**Nuclear Radiation is required.** Without it this mod does nothing, and the game warns about the missing dependency when it starts.

## What it does

Makes radiation and nuclear mods work together with Nuclear Radiation instead of next to it. Either the mods understand each other and add what the other lacks, or Nuclear Radiation handles all the radiation and the other mod's own simulation is switched off, so two radiation systems never run in parallel and cost server time. It also trims some of Nuclear Radiation's own server cost.

## Supported features

**HBM's Nuclear Tech Mod / NTM Space Continuum**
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

**Nuclear Radiation**
- Radius cap for the entity scan, throttled mutation checks, entity filter by mod id or entity tag.

## Safety checks

A module only starts when its target looks the way it was written for: required mods present, target methods exist, the original mod does not already ship the same compat, mixins applied. If a mod updates and something changed, the module turns itself off and `/nrc status` tells why. A module that keeps throwing errors also turns itself off, `/nrc reenable <module>` brings it back.

Mixin switches are in `config/nuclearradiationcompatibility-mixins.properties` and need a restart. Everything else is in the normal config and can be changed in game.

## Config basics

Mirror strength is RAD/s of the other mod times `bqPerHbmRad`, and 1 RAD/s is 36 Sv/h. Stand still for about 10 seconds and run `/nrc radstatus`: it shows the expected dose, what Nuclear Radiation measures and the value to put in the config when they differ. Every other option has a comment in the config file and a tooltip in the YACL screen.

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
