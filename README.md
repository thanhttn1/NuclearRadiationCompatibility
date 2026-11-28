# Nuclear Radiation Compatibility

Compatibility and optimisation addon for [Nuclear Radiation](https://github.com/igentuman/Nuclear-Radiation) by igentuman.

Minecraft 1.21.1, NeoForge 21.1.x, Java 21. Nuclear Radiation is required. HBM's Nuclear Tech Mod, NTM Space Continuum, Mekanism and YACL are optional.

## What it does

**HBM / NTM Space.** Makes HBM radiation and Nuclear Radiation one system instead of two running side by side.

- `MIRROR` (default): each mod keeps its own simulation. The HBM radiation at a player is mirrored into Nuclear Radiation, and strong Nuclear Radiation sources raise HBM's chunk radiation a little so HBM geigers agree. HBM's dose is switched off where the bridge covers the player, so nobody is hit twice.
- `NR_ONLY`: Nuclear Radiation does all radiation work. HBM keeps writing and reading radiation, the values are kept per 16x16x16 section and sent to Nuclear Radiation as sources. HBM's own simulation is skipped, which is where most of its server time goes. Radiation spreads between sections and still kills grass and leaves through HBM's own block decay.
- HBM elements and items Nuclear Radiation lacks are added to it. NTM Space dimensions get their own radiation scale and elements.

**Mekanism.** Nuclear Radiation's radiation is fed into Mekanism's radiation level, so the Geiger counter, Dosimeter and HUD work. Optional: Mekanism's own damage is skipped. (From Nuclear Radiation's [Issues#24](https://github.com/igentuman/Nuclear-Radiation/issues/24))

**Optimisations.** Radius cap for the entity scan, throttled mutation checks, entity filter by mod id or entity tag.

## Safety checks

A module only runs when all of this passes: its config switch, required mods, modules it depends on, version policy, the original mod not having the same compat already, the mixin target methods (exact name and descriptor), the reflection lookups and, for the takeover, a live handshake with HBM. If Nuclear Radiation, HBM or Mekanism update and something changed, the module turns itself off and `/nrc status` tells why. If one day Nuclear Radiation ships its own HBM or Mekanism compat, the matching module steps aside.

Mixin switches are in `config/nuclearradiationcompatibility-mixins.properties` and need a restart. Everything else is in the normal config and can be changed in game.

## Datapack hooks

- Entity tag `nuclearradiationcompatibility:nr_skipped_entities`: mobs Nuclear Radiation does not simulate.
- Item tag `nuclearradiationcompatibility:binding_excluded`: HBM items that get no automatic binding.

## For addon developers

Package `me.thanhtnt2.nrcompat.api`: `CompatModule` and `RegisterCompatModulesEvent` (mod bus) to add a module, `ForeignSourceBridgeEvent` (game bus, cancellable) to keep an entity out of the HBM bridge, `NrcApi` to read module states.

## Commands

`/nrc status`, `/nrc reenable <module>`, `/nrc radstatus` (permission level 2).

## Building

Open the folder in IntelliJ IDEA, let Gradle sync, run the `build` task. The jar is in `build/libs`. The YACL jar in `libs/` is compile-only and is not bundled.

## License

MIT, see `LICENSE`. Credits in `NOTICE.md`.
