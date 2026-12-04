# Nuclear Radiation Compatibility

Compatibility and optimisation addon for [Nuclear Radiation](https://github.com/igentuman/Nuclear-Radiation) by igentuman.

Minecraft 1.21.1, NeoForge 21.1.x, Java 21. HBM's Nuclear Tech Mod, NTM Space Continuum, Mekanism, Create Nuclear, Create: CROWNS, Alex's Caves, Nuke Bay, SQ-Nuclear, GregTech (GTCEu Modern), Curios, Pollution of the Realms, Pollutant Pump, Advanced Chimneys, Burnt, Burnt Additions, KubeJS and YACL are optional.

**Nuclear Radiation is required.** Without it this mod does nothing, and the game warns about the missing dependency when it starts.

## What it does

Makes radiation and nuclear mods work together with Nuclear Radiation instead of next to it. Either the mods understand each other and add what the other lacks, or Nuclear Radiation handles all the radiation and the other mod's own simulation is switched off, so two radiation systems never run in parallel and cost server time. It also trims some of Nuclear Radiation's own server cost.

## Supported features

Every feature, formula and config option is explained in [docs/features.md](docs/features.md).

| Mod | What Nuclear Radiation Compatibility does |
|---|---|
| HBM's Nuclear Tech Mod / NTM Space (Continuum port) | Links HBM radiation to Nuclear Radiation, or lets Nuclear Radiation do all of it (`NR_ONLY`). Adds HBM's missing elements and item bindings. NTM Space gets its own radiation scale |
| Mekanism | Nuclear Radiation's radiation shows in Mekanism's Geiger counter, Dosimeter and HUD. Mekanism's own damage can be skipped |
| Create Nuclear | Its radioactive items and irradiated biomes reach Nuclear Radiation |
| Create: CROWNS | Running fuel assemblies become Nuclear Radiation sources |
| Alex's Caves | The Irradiated effect and radioactive items use Nuclear Radiation, the hazmat suit protects |
| Nuclear Bomb Bay | Its bombs, like every Alex's Caves nuke, leave radioactive hot spots and fallout that drifts with the wind |
| Pollution of the Realms | Radioactive smoke from furnaces and campfires drifts with the wind, falls with rain, is lifted by fire. Respirators protect only while their filter works |
| Pollutant Pump | The pump removes airborne activity together with the pollutant |
| Advanced Chimneys | Dust is released at the top of the chimney |
| SQ-Nuclear | Its radiation at the player becomes a Nuclear Radiation source, its hazmat suit and respirator protect against Nuclear Radiation, and Nuclear Radiation can deal the damage |
| GregTech (GTCEu Modern) | Radioactive materials irradiate through Nuclear Radiation instead of GregTech's carcinogen, its hazmat suit and protective gear protect against Nuclear Radiation |
| Curios | A Geiger Counter or Dosimeter in a Curios slot shows on the HUD, a worn Geiger Counter clicks |
| Burnt | Fallout follows Burnt's wind, and smouldering and igniting blocks lift it back into the air |
| Burnt Additions | Gas masks protect against airborne radiation, its fires and eruptions lift fallout |
| KubeJS | Scripts can change the radiation maths, shape nuke fallout, add sources, armor and radioactive items, see [docs/kubejs.md](docs/kubejs.md) |
| Nuclear Radiation | Radius cap for the entity scan, throttled mutation checks, entity filter |

## Safety checks

A compat only starts when its target looks the way it was written for. If a mod updates and something changed, it turns itself off and `/nrc status` tells why. A compat that keeps throwing errors also turns itself off, `/nrc reenable <module>` brings it back. Turning a compat off in the config also keeps its mixins from being applied after the next restart.

Settings are in the mod list screen (YACL adds a search bar and shows which mods are not installed) or in `config/nuclearradiationcompatibility-common.toml`. All options and the radiation maths are in [docs/features.md](docs/features.md).

## Datapack hooks

- Entity tag `nuclearradiationcompatibility:nr_skipped_entities`: mobs Nuclear Radiation does not simulate.
- Item tag `nuclearradiationcompatibility:binding_excluded`: HBM items that get no automatic binding.

## For addon developers

Package `me.thanhtnt2.nrcompat.api`: `CompatModule` and `RegisterCompatModulesEvent` (posted to the mod bus of every mod, so an addon listens on its own mod bus) to add a module, `ForeignSourceBridgeEvent` (game bus, cancellable) to change, replace or veto the foreign value of any player bridge, `NuclearDetonationEvent` to shape nuke fallout, `NrcApi` to read module states. Modpack makers can do the same from KubeJS, see [docs/kubejs.md](docs/kubejs.md).

## Commands

`/nrc` or `/nrc status`, `/nrc reenable <module>`, `/nrc radstatus`, `/nrc detonate <blastRadius>` (permission level 2).

## Building

Open the folder in IntelliJ IDEA, let Gradle sync, run the `build` task. The jar is in `build/libs`. The YACL jar in `libs/` is compile-only and is not bundled. For the KubeJS bridge also put `kubejs-neoforge-2101.7.2-build.381.jar` and `rhino-2101.2.8-build.91.jar` in `libs/`, without them the bridge is left out and the rest still builds.

## License

MIT, see `LICENSE`. Credits in `NOTICE.md`.
