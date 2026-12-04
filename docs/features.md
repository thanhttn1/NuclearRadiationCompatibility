# Features, formulas and config

Everything Nuclear Radiation Compatibility does, how the numbers are calculated and every config option. The short list is in the [README](../README.md).

## Contents

1. [Radiation modes](#radiation-modes)
2. [Units and calibration](#units-and-calibration)
3. [HBM's Nuclear Tech Mod and NTM Space (Continuum port)](#hbms-nuclear-tech-mod-and-ntm-space)
4. [Mekanism](#mekanism)
5. [Create Nuclear](#create-nuclear)
6. [Create: CROWNS](#create-crowns)
7. [Alex's Caves](#alexs-caves)
8. [Alex's Caves nukes and the Nuclear Bomb Bay](#alexs-caves-nukes-and-the-nuclear-bomb-bay)
9. [Pollution of the Realms](#pollution-of-the-realms)
10. [Pollutant Pump and Advanced Chimneys](#pollutant-pump-and-advanced-chimneys)
11. [Burnt](#burnt)
12. [Burnt Additions](#burnt-additions)
13. [SQ-Nuclear](#sq-nuclear)
14. [GregTech (GTCEu Modern)](#gregtech-gtceu-modern)
15. [Curios](#curios)
16. [KubeJS](#kubejs)
17. [Nuclear Radiation optimisations](#nuclear-radiation-optimisations)
18. [Addon events](#addon-events)
19. [Safety checks and commands](#safety-checks-and-commands)
20. [Config reference](#config-reference)

## Radiation modes

Two radiation systems running side by side cost server time and can disagree, so every compat that has radiation of its own has a `radiationMode`:

- `NR_ONLY` (default, recommended): Nuclear Radiation does all the radiation work. The other mod's own simulation or damage is switched off, its values are turned into Nuclear Radiation sources.
- `MIRROR`: both mods keep their own radiation and the compat links them around players. Costs more and needs calibration.
- `INHERIT`: follows `radiation.defaultMode`.

## Units and calibration

Nuclear Radiation measures in Sv/h, HBM in RAD/s. 1 RAD/s equals 36 Sv/h. A compat creates a Nuclear Radiation source of

```
source Bq = foreign value x calibration
```

and Nuclear Radiation turns the source into a dose by its own rules (distance, shielding, isotope). To tune a calibration:

```
expected Sv/h = foreign RAD/s x 36
new calibration = current calibration x expected Sv/h / measured Sv/h
```

For HBM the calibration is `bqPerHbmRad`. Stand still for about 10 seconds and run `/nrc radstatus`: it prints the expected dose, the measured dose and the suggested value. Mods without a RAD/s value use the same idea with the Sv/h you want: `new = current x wanted / measured` (Create Nuclear `biomeBqPerValue`, CROWNS `bqPerActivity`, Alex's Caves `bqPerEffectLevel`).

For isotopes added to Nuclear Radiation the amount of atoms behind a source follows from the half life: `atoms = Bq x half life / ln 2`, and the activity decays as `Bq(t) = Bq(0) x 0.5^(t / half life)`.

## HBM's Nuclear Tech Mod and NTM Space (Continuum port)

- **MIRROR mode.** The HBM radiation at each player is mirrored into Nuclear Radiation as a source that follows the player (it moves after 3 blocks, strength changes under 10% are not sent). Strong Nuclear Radiation sources near a player raise HBM's chunk radiation a little (`nrToHbm`, capped by `nrToHbmCap`, searched within `nrRange` blocks) so HBM geigers agree. HBM's dose is switched off where the bridge covers the player. `authority` decides who owns which radiation: `NR_CHUNKS`, `BOTH` or `NR_ALL`.
- **NR_ONLY mode.** HBM keeps reading and writing radiation, but the values are stored per 16x16x16 section by this mod and sent to Nuclear Radiation as sources. HBM's own simulation is skipped. A section decays as `level(t) = level(0) x 0.5^(t / halfLifeSeconds)`. Radiation diffuses into open neighbour sections: `flow = spreadRate / 6 x (own level - neighbour level)` per pass, only into loaded sections that are not solid at their centre. Sections below `minRad` are dropped. `maxSourcesPerLevel` limits the Nuclear Radiation sources and `maxSectionsPerLevel` limits how many sections the spreading may create. Grass and leaves still die through HBM's block decay (`blockDecay`).
- **Content.** Elements Nuclear Radiation lacks are registered when the compat starts and again after every data reload (a changed isotope API of Nuclear Radiation shows as `API_MISMATCH`, not as errors later): Tc-99, Xe-135, Au-198, Pb-209, At-209, Ra-226, Ac-227, Schrabidium (Sa-326, Sa-327), Ghiorsium (Gh-336) and Balefire, with real half lives where the element is real. HBM items get an automatic binding in `NR_ONLY` mode, items in the tag `binding_excluded` do not.
- **NTM Space.** Space dimensions get an ambient radiation scale (`ambientScale`) and the extra isotopes Cm-242, Cm-244, Es-253 and Es-255.

## Mekanism

Nuclear Radiation's radiation reaches Mekanism's Geiger counter, Dosimeter and HUD. In `NR_ONLY` mode Mekanism's own radiation damage is skipped so a player is not hurt twice. `svScale` is the calibration from Nuclear Radiation's Sv/h to the level Mekanism's devices show. Mekanism decays an entity's stored radiation in a separate call from the one that deals damage, so what is already stored still fades.

## Create Nuclear

Nuclear Radiation already switches off Create Nuclear's own dose, effect and damage. This mod gives it what Create Nuclear defines: radioactive items get a binding and a player standing in an irradiated biome gets a source of `biome value x biomeBqPerValue` Bq.

## Create: CROWNS

A running fuel assembly becomes a Nuclear Radiation source of `activity x bqPerActivity` Bq, so standing next to a reactor is dangerous.

## Alex's Caves

- A player with the Irradiated effect gets a source that follows them: `effect level x bqPerEffectLevel` Bq.
- `NR_ONLY` mode: the effect stays as a marker but deals no damage of its own, and radioactive items (uranium, waste, fissile core and so on) get a Nuclear Radiation binding instead of rolling the effect from the inventory.
- The hazmat suit protects against Nuclear Radiation.
- Bombs and the Nuclear Bomb Bay: see [Alex's Caves nukes and the Nuclear Bomb Bay](#alexs-caves-nukes-and-the-nuclear-bomb-bay).

## Alex's Caves nukes and the Nuclear Bomb Bay

Every Alex's Caves nuclear explosion leaves fallout in Nuclear Radiation. That includes the bombs of the Nuclear Bomb Bay (Immersive Aircraft weapon by Lorez): its tiny nuke creates Alex's Caves' own explosion entity, a small mixin on `TinyNuke.boom` only marks it as coming from the bay. Needs Alex's Caves (2.0.3 NeoForge port) and Nuclear Radiation, see `compat.detonations`.

- **Radius.** `ceil(size) x 15` blocks, the number Alex's Caves destroys with. The "intentional game design" explosion has no radiation in Alex's Caves and none here.
- **Strength.** `blastRadius^2 x bqPerSquareBlock x falloutMultiplier` Bq, radius 15 gives 9e12 Bq. Bombs from the bay are also multiplied by `nukeBayMultiplier`.
- **Distribution.** `groundZeroShare` stays at ground zero as one hot spot. `airShare` goes into the PotR fallout so wind and rain carry it (without PotR it goes to the ring). The rest is 8 hot spots at the blast radius (60%) and 8 at `falloutRadiusMultiplier x blastRadius` (40%). Unloaded chunks are skipped.
- **Fading.** Hot spots fall exponentially to 1% over `hotSpotMinutes` and are removed. They are saved with the world. At most `maxHotSpots` at once, the oldest go first.
- **Test it:** `/nrc detonate <blastRadius>`, `/nrc radstatus` shows the nearest hot spot.
- **Addons and scripts.** `NuclearDetonationEvent` (game bus, cancellable) changes radius or strength, `getSourceId()` is `alexscaves` or `nuke_bay`. Scripts use `NRC.onDetonation`, see [kubejs.md](kubejs.md).

## Pollution of the Realms

All the amounts below are Becquerel of the item's activity. A cell is one chunk of one dimension and holds an airborne amount and a ground amount.

1. **Release.** A lit furnace, smoker or blast furnace releases `input activity x furnaceShare` once per second of smelting, a lit campfire releases `cooked activity x campfireShare`. A chimney moves the release point to its top.
2. **Decay.** Both amounts decay by elapsed game time, so a chunk that was unloaded for hours has cooled down when it loads again: `air x 0.5^(seconds / airHalfLifeSeconds)` and `ground x 0.5^(seconds / groundHalfLifeSeconds)`. Unloaded chunks only decay, they are never loaded by this mod.
3. **Wind.** Each pass `moved = air x min(1, windShift x strength)` goes one chunk downwind. The direction is PotR's wind. With Burnt installed and `useBurntWind` on, the direction and strength come from Burnt's wind (see Burnt). Without Burnt `strength` is 1.
4. **Rain.** While it rains over the chunk `deposited = air x min(1, rainoutShare)` becomes ground fallout. In acid rain (PotR sulfur present) the share is multiplied by `acidRainMultiplier`.
5. **Fire.** A fire over a contaminated chunk lifts `ground x min(1, fireShare x fireMultiplier (Burnt))` back into the air.
6. **Sources.** Airborne activity becomes a Nuclear Radiation source at `airAltitude` blocks above the surface, ground fallout a source on the surface. A source is only refreshed when its value changed by more than 10%. A cell under `minBq` is forgotten. At most `maxChunks` cells exist.
7. **Respirators.** PotR iron, gold and diamond respirators protect against Nuclear Radiation particles (alpha and beta, `respiratorProtection`) and gas. With `respiratorFilterCheck` on, Nuclear Radiation is told "no protection" for a respirator that PotR counts as not working (filter used up, broken). Nuclear Radiation cannot see PotR's filter state, so this is done by a small mixin on Nuclear Radiation's armour lookup.

## Pollutant Pump and Advanced Chimneys

- Pollutant Pump: the pump removes the airborne activity of a chunk together with the pollutant it sucks. When it vents into open air the activity moves to the vent position.
- Advanced Chimneys: the release point of a furnace below a chimney moves to the top, so the dust rises before it drifts.

## Burnt

- **Wind.** Burnt keeps one wind per world (angle in degrees, speed 0 to 100), fed by Weather2, Living Wind and the other wind mods Burnt bridges. The direction is `x = -sin(angle)`, `z = cos(angle)` (the same axes Burnt uses), rounded to the nearest horizontal direction. The strength is `clamp(speed / windReferenceSpeed, 0, windMaxFactor)`, so fallout drifts faster in a storm and not at all in calm air.
- **Fire.** `fireMultiplier` scales the fire resuspension of PotR for every fire.
- **Smouldering.** Each smouldering tick Burnt reports lifts `smolderShare` of the chunk's ground fallout (`smolderResuspension`).
- **Ignition.** A block Burnt sets on fire lifts a one-time `igniteShare` (`igniteBurst`).
- Needs Burnt and Pollution of the Realms. The smoulder and ignition hooks are a mixin on Burnt's own PotR bridge.

## Burnt Additions

Burnt Additions 0.1.x (bundled in the combined Burnt jar, or on its own) needs Burnt. Options under `compat.burnt_additions`.

- **Breathing equipment** (`breathingEquipment`, `breathingProtection`). Every helmet in the tag `burnt_additions:breathing_equipment` (the Gas Mask, and anything another mod adds to the tag) protects against airborne radiation: alpha and beta by `breathingProtection` (default 0.5), gamma and neutrons not at all, and it counts as a gas helmet. Items Nuclear Radiation already has protection for are not changed. The Gas Mask wears down by itself when it filters smoke, and breaks, so no extra check is needed.
- **Fires** (`fireResuspension`, `fireShare`). Soul Fire, Flaming Tar, Devil Flames and the Soul Flames ground block lift `fireShare` of the chunk's ground fallout on each of their ticks, like vanilla fire does. Needs the PotR compat.
- **Eruptions** (`eruptionResuspension`, `eruptionShare`). An Eruption block lifts `eruptionShare` of the chunk's ground fallout on each of its ticks, so a volcano above a contaminated area throws fallout into the air. Needs the PotR compat.
- The toxic smoke of Burnt Additions (`ToxicSmokeManager`) is a separate system with its own damage, it is left alone.
- The two mixins are only applied when the target blocks still have the expected `tick` method, `/nrc status` shows each one.

## SQ-Nuclear

SQ-Nuclear has a radiation system of its own (reactors, fuel rods, turbines, fallout, bombs, contaminated bodies, hazmat, respirator, dosimeter). Its machines, decontamination and devices are built on that system, so it keeps running. This compat makes Nuclear Radiation the one that sees the player and, in `NR_ONLY`, the one that deals the damage.

- **Source at the player.** Every `intervalTicks` the rate SQ-Nuclear says the player receives is turned into a Nuclear Radiation source that follows the player:

```
rate (Sv/h) = (SQ rate at the chest x (1 - suit shielding) + carried contamination) x medicine factor
source Bq   = rate x bqPerSvPerHour
```

  The SQ rate already includes distance and the shielding of blocks (lead, concrete, water ...). With `hazmatProtection` on, the suit term is 0 because Nuclear Radiation applies the suit instead. Players under `minSvPerHour` get no source.
- **Suit and respirator.** With `hazmatProtection` on, every SQ-Nuclear hazmat piece is registered in Nuclear Radiation with SQ-Nuclear's own value, `piece weight x SHIELD[tier - 1]`, on all four radiation types. The respirator counts as half a helmet. Nuclear Radiation sources that have nothing to do with SQ-Nuclear are now stopped by the suit as well.
- **Filter.** With `respiratorFilterCheck` on, the respirator protects only while SQ-Nuclear says it has filter time left. Nuclear Radiation cannot see that, so the same armour lookup mixin as for PotR hides it.
- **NR_ONLY.** SQ-Nuclear's radiation sickness (vomiting, weakness, damage) is skipped for players, Nuclear Radiation deals the damage. SQ-Nuclear's dose number, dosimeter, geiger counter, decontamination and gear wear keep working. Mobs keep SQ-Nuclear's own sickness because no source is created for them.
- **MIRROR.** Both mods keep their own damage on the player, so both hurt. Use it only to compare.
- **Calibration.** `new bqPerSvPerHour = current x wanted Sv/h / measured Sv/h`. `/nrc radstatus` prints the SQ-Nuclear rate, the measured Nuclear Radiation value and the formula with your numbers. The default is the same scale as HBM's (1 RAD/s = 36 Sv/h).

## GregTech (GTCEu Modern)

GregTech has no radiation of its own: a radioactive material (uranium 235 and 238, plutonium 239 and 241 and a few more) is a material with a carcinogen hazard on any contact. Carrying such an item in an inventory slowly gives the player that condition. This compat gives the same items to Nuclear Radiation and lets it do the damage. Needs GTCEu Modern 7.x and Nuclear Radiation.

- **Item bindings.** Every item GregTech's hazard system treats as radioactive gets a Nuclear Radiation binding, so it irradiates from the inventory, from the ground and from a chest. The isotope follows the material name (`uranium_235` is U-235, plutonium is Pu-239, thorium is Th-232 ...), anything else uses `isotope`. With GregTech's `universalHazards` on, items of other mods made of such a material count as well.

```
hazard units = progression multiplier of the material x ingots in the item
source Bq    = hazard units x itemBqPerUnit
```

  A nugget is 1/9 of an ingot, a block is 9, a bucket about 7. Change `itemBqPerUnit` to make GregTech's items stronger or weaker in Nuclear Radiation.
- **NR_ONLY.** The hazard mixin hands the radioactive materials over: GregTech no longer finds a hazard for them, so its carcinogen does not run next to Nuclear Radiation's damage. Hazards of other materials (poisons, burns, frostbite) are untouched and the tooltip of a radioactive item is the one of Nuclear Radiation. Our own item scan sees the materials GregTech hides.
- **MIRROR.** GregTech keeps its carcinogen and Nuclear Radiation sees the items too, both hurt.
- **Protective equipment.** With `ppeProtection` on, every piece GregTech counts as protective equipment (tag `gtceu:ppe_armor`, or armor whose logic says so: hazmat suit, face mask, QuarkTech suit) protects against all four radiation types by `ppePerPiece`, helmets also against gas. 0.5 per piece gives 94% with four pieces.
- **Switched off by GregTech.** If `gameplay.hazardsEnabled` is off in GregTech's own config there is nothing to take over and no item is bound. The status says so.
- **Guard.** `gregtech_bridge` checks the GregTech classes and fields it reads when it starts. If one is missing the module reports `API_MISMATCH` and GregTech keeps its behaviour. An error inside the hazard mixin never breaks GregTech, it keeps its own answer.

## Curios

A Geiger Counter or a Dosimeter worn in a Curios slot works like one in the inventory.

- **HUD.** The radiation HUD of Nuclear Radiation shows the Geiger Counter reading when one is worn and the Dosimeter reading when one is worn. This is a client mixin and does not need the server to have the mod.
- **Clicks.** A worn Geiger Counter clicks like a held one, unless one is held already. Switch off with `geigerClicks`.
- **Slots.** Both items are added to the Curios slots `charm`, `belt` and `curio` by item tags (`data/curios/tags/item`). A pack changes that with its own tags.

## KubeJS

Modpack makers can change almost everything above from a KubeJS server script, without Java and without an addon. Complete guide with examples: [kubejs.md](kubejs.md). Options under `compat.kubejs`.

- The binding `NRC` exists in `server_scripts`. Handlers and registrations are forgotten on `/reload` and registered again by the scripts that run next.
- **Calculate the radiation in a script instead of the config.** `NRC.onForeignSource('alexscaves', e => e.setBq(...))` replaces the calibration of the config (`bqPerEffectLevel`, `bqPerSvPerHour`, `bqPerHbmRad`) for that mod, or `e.setAmount(...)` changes the mod's own number before the config calibration. Both options work side by side.
- Nukes: `NRC.onDetonation`.
- Sources: `NRC.addSource`, `NRC.setSourceBq`, `NRC.removeSource`.
- Protection and items: `NRC.armor`, `NRC.bindItem`.
- Status: `NRC.modules()`, `NRC.isActive(id)`, `NRC.status(id)`.
- The bridge needs the KubeJS plugin in the jar. A build made without the KubeJS jars in `libs/` leaves it out, see kubejs.md.

## Nuclear Radiation optimisations

- **Radius cap** (`nearbyRadiusCap`, default 64): the entity scan radius is capped (Nuclear Radiation default 64 blocks). The active cap is logged at start.
- **Mutation throttle** (`mutationCheckEveryNthCall`): the mutation recipe check walks every recipe per entity, so it can run every Nth sample. Default 1 means off. The sample counter follows Nuclear Radiation's entity interval and entity ids spread the load.
- **Entity filter** (`skippedEntityNamespaces` and the tag `nr_skipped_entities`): these mobs are not simulated. The result is cached per entity type.
- Each part works on its own. If one of the mixins cannot be applied, the rest keeps running and `/nrc status` says which one is missing.

## Addon events

- `NuclearDetonationEvent`: posted on the game bus before a nuke leaves fallout. `getSourceId()`, `getBlastRadius()`, `setBlastRadius()`, `setFalloutMultiplier()`, cancellable.
- `RegisterCompatModulesEvent`: posted to the mod bus of every loaded mod, an addon listens on its own mod bus and registers a `CompatModule`.
- `ForeignSourceBridgeEvent`: posted on the game bus before a bridge turns a foreign value into a player source. It is posted for HBM, Create Nuclear, Alex's Caves and SQ-Nuclear. `getSourceModId()` names the mod, `getAmount()` is the value in that mod's unit, `setAmount()` changes it, `setAbsoluteBq()` skips the config calibration and sets the source strength directly. Cancelling the event, or setting the amount to 0, removes the player's source for that pass.

## Safety checks and commands

A compat only starts when its target looks the way it was written for: the module checks the required mods, versions, the shape of the target classes and the mixins it needs. If a mod updates and something changed, it turns itself off and `/nrc status` tells why. A compat that keeps throwing errors turns itself off after `errorLimit` errors. Turning a compat off in the config also keeps its mixins from being applied after the next restart.

- `/nrc` or `/nrc status`: state of every module.
- `/nrc reenable <module>`: brings an automatically disabled module back.
- `/nrc radstatus`: expected and measured dose and the suggested calibration, and the nearest detonation hot spot.
- `/nrc detonate <blastRadius>`: creates nuclear fallout at your position, for testing.

Statuses: `ACTIVE`, `DISABLED_BY_CONFIG`, `MISSING_MOD`, `DEPENDENCY_OFF`, `VERSION_UNSUPPORTED`, `NATIVE_COMPAT` (the original mod already ships the compat), `API_MISMATCH`, `MIXIN_MISSING`, `AUTO_DISABLED`.

## Config reference

File: `config/nuclearradiationcompatibility-common.toml`. The config screen shows each compat group greyed out with "Not installed" when its mod is missing. Switching a compat that has mixins on or off needs a restart.

### `radiation`

| Option | Default | Allowed | What it does |
|---|---|---|---|
| `defaultMode` | `NR_ONLY` | NR_ONLY / MIRROR | Radiation mode of every compat that is set to INHERIT. NR_ONLY: Nuclear Radiation does all radiation work and the other mod's own radiation code is switched off (recommended, no duplicate simulation). MIRROR: both mods keep their own radiation and are linked, which costs more and needs calibration. |
| `versionPolicy` | `SHAPE_ONLY` | SHAPE_ONLY / WARN / STRICT | How strictly target mod versions are checked. SHAPE_ONLY trusts the code check only, WARN also logs unknown versions, STRICT switches the compat off on an unknown version. |
| `errorLimit` | `5` | 1 to 100 | Errors a compat may cause within the window below before it switches itself off. /nrc reenable <module> brings it back. |
| `errorWindowMinutes` | `10` | 1 to 1440 | Minutes without an error after which the error count of a compat starts again from zero. |

### `logging`

| Option | Default | Allowed | What it does |
|---|---|---|---|
| `level` | `NORMAL` | NORMAL / DEBUG / VERBOSE | NORMAL: status changes, warnings and errors. DEBUG: also what the compats decide (sources added, bindings registered). VERBOSE: every line, including per-tick passes and mixin hits. Very noisy, only for bug reports. |

### `compat.hbm`

| Option | Default | Allowed | What it does |
|---|---|---|---|
| `enabled` | `true` | true / false | HBM's Nuclear Tech Mod (Continuum port) support. Off: no bridge, no takeover, no content and its mixins are not applied after a restart. |
| `radiationMode` | `INHERIT` | one of the listed modes (INHERIT / NR_ONLY / MIRROR) | INHERIT uses radiation.defaultMode. NR_ONLY: HBM's own radiation simulation is switched off and Nuclear Radiation does the work. MIRROR: both run and are linked around players. |
| `intervalTicks` | `20` | 1 to 200 | Ticks between two passes of the bridge or the takeover. |
| `minHbmRad` | `1` | 0 to 1000 | HBM radiation (RAD/s) below this is ignored. |
| `bqPerHbmRad` | `1e+14` | 1 to 1e+30 | Calibration: Becquerel of the Nuclear Radiation source per 1 RAD/s of HBM radiation. Needed in both modes. Formula: new = current x expected Sv/h / measured Sv/h, where expected = RAD/s x 36. /nrc radstatus prints both numbers and the suggested value. |
| `isotope` | `nr:cs_137` | text | Nuclear Radiation isotope used for HBM sources. |

### `compat.hbm.mirror`

| Option | Default | Allowed | What it does |
|---|---|---|---|
| `authority` | `NR_CHUNKS` | NR_CHUNKS / BOTH / NR_ALL | MIRROR mode only. Who hurts players. NR_CHUNKS: Nuclear Radiation, HBM's dose is off only where the bridge covers the player. BOTH: both apply their dose. NR_ALL: HBM never hurts players. |
| `nrToHbm` | `true` | true / false | MIRROR mode only. Nuclear Radiation sources near a player also raise HBM chunk radiation, so HBM geigers agree. Off: HBM never sees Nuclear Radiation. |
| `nrToHbmCap` | `4` | 0 to 1000 | MIRROR mode only. Highest RAD/s Nuclear Radiation may add to HBM. Keep it below HBM's block decay threshold. |
| `nrRange` | `32` | 4 to 128 | MIRROR mode only. Blocks around a player searched for Nuclear Radiation sources. |

### `compat.hbm.nr_only`

| Option | Default | Allowed | What it does |
|---|---|---|---|
| `halfLifeSeconds` | `120` | 1 to 86400 | Half life of the radiation kept per 16x16x16 section. HBM's own default is 120. |
| `minRad` | `0.05` | 0 to 100 | Sections below this level are dropped. |
| `maxSourcesPerLevel` | `1024` | 16 to 65536 | Most Nuclear Radiation sources created per dimension. |
| `maxSectionsPerLevel` | `4096` | 64 to 262144 | Most radioactive sections tracked per dimension by the spreading. Radiation never spreads into a new section once the limit is reached. Sections written by HBM itself are not limited. |
| `spread` | `true` | true / false | Radiation diffuses into open neighbour sections. Off: no spreading work at all. |
| `spreadRate` | `0.15` | 0 to 0.6 | Share of the level difference that flows per pass. |
| `spreadMinRad` | `0.5` | 0 to 100 | Sections below this level do not spread. |
| `blockDecay` | `true` | true / false | Strong radiation kills grass and leaves through HBM's own block decay. Off: no block work at all. |
| `decayMinRad` | `5` | 0 to 1000 | Section level needed for block decay. |
| `decayBlocksPerPass` | `16` | 1 to 512 | Most blocks decayed per pass. |

### `compat.hbm.content`

| Option | Default | Allowed | What it does |
|---|---|---|---|
| `enabled` | `true` | true / false | Teach Nuclear Radiation the elements and items HBM has. Off: nothing of HBM's content is registered. |
| `registerIsotopes` | `true` | true / false | Add HBM's missing elements (Tc-99, Ra-226, Schrabidium, Balefire ...) to Nuclear Radiation. |
| `registerBindings` | `true` | true / false | Only in NR_ONLY mode: give HBM items a Nuclear Radiation binding. In MIRROR mode HBM irradiates them itself, bindings would count twice. |
| `itemBqPerHbmRad` | `1.95e+13` | 1 to 1e+30 | Becquerel of an item binding per RAD/s of its HBM radiation. |

### `compat.ntm_space`

| Option | Default | Allowed | What it does |
|---|---|---|---|
| `enabled` | `true` | true / false | NTM Space Continuum support: space radiation scaling. |
| `registerIsotopes` | `true` | true / false | Add the extra elements NTM Space defines to Nuclear Radiation. |
| `ambientScale` | `1` | 0 to 100 | Extra factor on the HBM radiation of NTM Space dimensions, on top of NTM Space's own multiplier. Used in both radiation modes. |
| `dimensionNamespace` | `ntmspace` | text | Namespace of the NTM Space dimensions. |

### `compat.mekanism`

| Option | Default | Allowed | What it does |
|---|---|---|---|
| `enabled` | `true` | true / false | Mekanism support. Off: Mekanism's Geiger counter, Dosimeter and HUD show only Mekanism's own radiation and its mixins are not applied after a restart. |
| `radiationMode` | `INHERIT` | one of the listed modes (INHERIT / NR_ONLY / MIRROR) | INHERIT uses radiation.defaultMode. NR_ONLY: Mekanism's own radiation damage is skipped, only Nuclear Radiation hurts. MIRROR: Mekanism keeps the damage of entities it irradiates directly. Radiation of blocks (barrels, meltdowns) is always turned into Nuclear Radiation sources by Nuclear Radiation itself. In both modes Mekanism's devices show Nuclear Radiation's level. |
| `svScale` | `1` | 0 to 1000 | Calibration: factor from Nuclear Radiation Sv/h to the level Mekanism's devices show. 1.0 shows the same number as Nuclear Radiation's own display, which already includes its factor of 72 for the 20 minute day. |
| `isotope` | `nr:cs_137` | text | Nuclear Radiation isotope used when this compat has to create a source. |

### `compat.create_nuclear`

| Option | Default | Allowed | What it does |
|---|---|---|---|
| `enabled` | `true` | true / false | Create Nuclear support. Nuclear Radiation already switches off Create Nuclear's own dose, effect and damage. This compat gives Nuclear Radiation the radioactive items and irradiated biomes Create Nuclear defines. |
| `registerItemBindings` | `true` | true / false | Give every item Create Nuclear marks as radioactive a Nuclear Radiation binding. Items Nuclear Radiation already knows are skipped. |
| `biomeMirror` | `true` | true / false | A player standing in an irradiated biome of Create Nuclear gets a Nuclear Radiation source at their feet. Off: no player scan at all. |
| `intervalTicks` | `20` | 1 to 200 | Ticks between two biome passes. |
| `itemBqPerValue` | `1.95e+13` | 1 to 1e+30 | Calibration: Becquerel of an item binding per point of Create Nuclear radiation value. |
| `biomeBqPerValue` | `1e+14` | 1 to 1e+30 | Calibration: Becquerel of the biome source per point of Create Nuclear biome radiation. Check /nrc radstatus and adjust. |
| `isotope` | `nr:cs_137` | text | Nuclear Radiation isotope used for biome sources and for items with no better match. |

### `compat.crowns`

| Option | Default | Allowed | What it does |
|---|---|---|---|
| `enabled` | `true` | true / false | Create: CROWNS support. Running fuel assemblies become Nuclear Radiation sources. Off: the assembly mixin is not applied after a restart. |
| `intervalTicks` | `20` | 5 to 200 | Ticks between two updates of one assembly. |
| `bqPerActivity` | `1e+12` | 1 to 1e+30 | Calibration: Becquerel of an assembly source per point of CROWNS radioactive activity. |
| `minActivity` | `0.001` | 0 to 1000 | Assemblies below this activity send nothing to Nuclear Radiation. |
| `maxSources` | `256` | 1 to 4096 | Most assembly sources alive at once. |
| `isotope` | `nr:cs_137` | text | Nuclear Radiation isotope used for assembly sources. |

### `compat.gregtech`

| Option | Default | Allowed | What it does |
|---|---|---|---|
| `enabled` | `true` | true / false | GregTech (GTCEu Modern) support. Radioactive GregTech materials become Nuclear Radiation sources and GregTech's protective equipment protects against Nuclear Radiation. Off: the hazard mixin is not applied after a restart and nothing is registered. |
| `radiationMode` | `INHERIT` | one of the listed modes (INHERIT / NR_ONLY / MIRROR) | INHERIT uses radiation.defaultMode. NR_ONLY: the carcinogen GregTech applies for radioactive items is switched off, Nuclear Radiation does the damage. MIRROR: GregTech keeps its carcinogen and Nuclear Radiation sees the items as well, so both hurt. |
| `registerItemBindings` | `true` | true / false | Give radioactive GregTech items (every item GregTech's hazard system treats as radioactive) a Nuclear Radiation binding. Items of other mods count when GregTech's universalHazards is on. |
| `itemBqPerUnit` | `1e+13` | 1 to 1e+30 | Calibration: Becquerel of an item binding per unit of GregTech hazard, which is the progression multiplier of the material times the ingots in the item (a nugget is 1/9, a block 9, a bucket about 7). |
| `isotope` | `nr:cs_137` | text | Nuclear Radiation isotope for radioactive materials with no better match, for example those added by other mods. |
| `ppeProtection` | `true` | true / false | Give GregTech's protective equipment (item tag gtceu:ppe_armor: hazmat suit, face mask, QuarkTech suit) protection against Nuclear Radiation. |
| `ppePerPiece` | `0.5` | 0 to 1 | Protection of one piece. Pieces combine, 0.5 gives 94% with four pieces. |

### `compat.curios`

| Option | Default | Allowed | What it does |
|---|---|---|---|
| `enabled` | `true` | true / false | Curios support. A Geiger Counter or Dosimeter in a Curios slot works like one in the inventory: the HUD shows it. Off: the HUD mixin is not applied after a restart. |
| `geigerClicks` | `true` | true / false | A Geiger Counter in a Curios slot clicks like a held one. |

### `compat.alexs_caves`

| Option | Default | Allowed | What it does |
|---|---|---|---|
| `enabled` | `true` | true / false | Alex's Caves support. Off: no mixin is applied after a restart and nothing is registered. |
| `radiationMode` | `INHERIT` | one of the listed modes (INHERIT / NR_ONLY / MIRROR) | INHERIT uses radiation.defaultMode. NR_ONLY: the Irradiated effect and radioactive items no longer hurt by themselves, Nuclear Radiation does the damage. MIRROR: Alex's Caves keeps its own damage and Nuclear Radiation sees the effect as well, so both hurt. |
| `intervalTicks` | `20` | 1 to 200 | Ticks between two passes over the players that carry the Irradiated effect. |
| `bqPerEffectLevel` | `1e+14` | 1 to 1e+30 | Calibration: Becquerel of the source that follows an irradiated player, per effect level (amplifier + 1). Check /nrc radstatus and adjust. |
| `registerItemBindings` | `true` | true / false | Give Alex's Caves radioactive items (uranium, waste, fissile core ...) a Nuclear Radiation binding. They stop applying the effect from the inventory in NR_ONLY mode. |
| `itemBqPerChance` | `2e+16` | 1 to 1e+30 | Calibration: Becquerel of an item binding per point of the item's own irradiation chance (uranium has 0.001). |
| `hazmatProtection` | `true` | true / false | Give the Alex's Caves hazmat suit protection against Nuclear Radiation. |
| `hazmatPerPiece` | `0.5` | 0 to 1 | Protection of one hazmat piece. Pieces combine, 0.5 gives 94% with the full suit. |
| `isotope` | `nr:u_238` | text | Nuclear Radiation isotope used for the player source and for items with no better match. |

### `compat.potr`

| Option | Default | Allowed | What it does |
|---|---|---|---|
| `enabled` | `true` | true / false | Pollution of the Realms support: radioactive dust in smoke. Burning or smelting radioactive items puts activity into the air of a chunk, it drifts with PotR's wind, rain washes it to the ground and it becomes Nuclear Radiation sources. Off: no mixin is applied after a restart and nothing is simulated. |
| `passTicks` | `100` | 20 to 1200 | Ticks between two simulation passes (decay, wind, rain, source updates). |
| `maxChunks` | `256` | 8 to 4096 | Most chunks that may hold airborne or ground activity at once, over all dimensions. |
| `minBq` | `1e+09` | 1 to 1e+30 | A chunk below this activity (air and ground) is forgotten and its sources are removed. |
| `isotope` | `nr:cs_137` | text | Nuclear Radiation isotope of the dust and fallout sources. |
| `furnaceSmoke` | `true` | true / false | A lit furnace, smoker or blast furnace smelting a radioactive item releases part of its activity as dust. Off: furnaces are never touched. |
| `furnaceShare` | `0.02` | 0 to 1 | Share of the input stack's activity released per second of smelting. |
| `campfireSmoke` | `true` | true / false | A lit campfire cooking a radioactive item releases dust. Off: campfires are never touched. |
| `campfireShare` | `0.05` | 0 to 1 | Share of the cooked stack's activity released per second. Open fires hold the dust worse than furnaces. |
| `airHalfLifeSeconds` | `300` | 10 to 86400 | Seconds until half of the airborne activity of a chunk has dispersed. |
| `airAltitude` | `24` | 0 to 128 | Blocks above the surface where the airborne source sits. Higher means less dose at ground level. |
| `wind` | `true` | true / false | Airborne activity drifts with the wind direction PotR reports. Off: it stays in the chunk where it was released. |
| `windShift` | `0.35` | 0 to 1 | Share of a chunk's airborne activity that moves one chunk downwind per pass. |
| `windPollutant` | `carbon` | text | PotR pollutant whose motion direction counts as the wind. |
| `rainWashout` | `true` | true / false | Rain brings airborne activity down as ground fallout. Off: nothing is ever deposited. |
| `rainoutShare` | `0.3` | 0 to 1 | Share of the airborne activity deposited per pass while it rains over the chunk. |
| `acidRainMultiplier` | `2` | 1 to 20 | Factor on the rainout while PotR sulfur pollution is present in the chunk (acid rain). |
| `groundHalfLifeSeconds` | `7200` | 10 to 8.64e+06 | Seconds until half of the ground fallout of a chunk has decayed or been washed away. |
| `fireResuspension` | `true` | true / false | Fire over a contaminated chunk lifts ground fallout back into the air. Off: fire is never touched. |
| `fireShare` | `0.01` | 0 to 1 | Share of the chunk's ground fallout lifted per fire tick. |
| `respirators` | `true` | true / false | PotR respirators protect against Nuclear Radiation particles and gas. |
| `respiratorFilterCheck` | `true` | true / false | A PotR respirator protects only while PotR counts it as working (filter not used up, mask not broken). Off: it protects as long as it is worn. Needs the PotR mixins, a restart applies a change of compat.potr.enabled. |
| `respiratorProtection` | `0.7` | 0 to 1 | Alpha and beta protection of a worn respirator. Gamma and neutrons are not stopped by a filter. |

### `compat.pollutant_pump`

| Option | Default | Allowed | What it does |
|---|---|---|---|
| `enabled` | `true` | true / false | Pollutant Pump support. The pump cleans airborne activity together with the pollutant it sucks. Needs the PotR compat. |
| `scrubPerUnit` | `0.002` | 0 to 1 | Share of the chunk's airborne activity removed per unit of pollutant sucked. |
| `moveOpenAir` | `true` | true / false | When the pump vents into open air the removed activity appears at the vent. Off: it is destroyed. |

### `compat.adchimneys`

| Option | Default | Allowed | What it does |
|---|---|---|---|
| `enabled` | `true` | true / false | Advanced Chimneys support. Dust of a furnace below a chimney leaves at the top of the chimney. Needs the PotR compat. |
| `maxHeight` | `64` | 1 to 256 | Most chimney blocks followed upwards. |

### `compat.burnt`

| Option | Default | Allowed | What it does |
|---|---|---|---|
| `enabled` | `true` | true / false | Burnt support: Burnt's fires and smouldering blocks lift fallout, and Burnt's wind carries it. Needs the PotR compat. Off: the Burnt mixin is not applied after a restart. |
| `fireMultiplier` | `1.5` | 0 to 20 | Factor on potr fireShare for vanilla fire while Burnt is installed. |
| `smolderResuspension` | `true` | true / false | Burnt's smouldering blocks over a contaminated chunk lift ground fallout back into the air. Off: smouldering never touches fallout. |
| `smolderShare` | `0.005` | 0 to 1 | Share of the chunk's ground fallout lifted per smouldering tick that Burnt reports. |
| `igniteBurst` | `true` | true / false | A block that Burnt sets on fire over a contaminated chunk lifts a one-time burst of fallout. Off: igniting never touches fallout. |
| `igniteShare` | `0.03` | 0 to 1 | Share of the chunk's ground fallout lifted when Burnt ignites a block. |
| `useBurntWind` | `true` | true / false | Fallout drifts along Burnt's wind (angle and speed, also fed by Weather2, Living Wind and the other wind mods Burnt bridges) instead of PotR's wind. Off, or when Burnt's wind is switched off: PotR's wind is used. |
| `windReferenceSpeed` | `10` | 0.1 to 1000 | Burnt wind speed at which the drift equals compat.potr.windShift. Faster wind drifts more, slower wind less. |
| `windMaxFactor` | `3` | 1 to 20 | Largest factor the Burnt wind speed may put on the drift. |

### `compat.sq_nuclear`

| Option | Default | Allowed | What it does |
|---|---|---|---|
| `enabled` | `true` | true / false | SQ-Nuclear support. Off: no mixin is applied after a restart and nothing is registered. |
| `radiationMode` | `INHERIT` | one of the listed modes (INHERIT / NR_ONLY / MIRROR) | INHERIT uses radiation.defaultMode. NR_ONLY: SQ-Nuclear's radiation sickness is skipped for players, Nuclear Radiation does the damage (SQ-Nuclear's dose, devices, decontamination and gear keep working). MIRROR: both keep their own damage, so both hurt. |
| `intervalTicks` | `20` | 1 to 200 | Ticks between two passes over the players. SQ-Nuclear itself updates once per second. |
| `bqPerSvPerHour` | `2.78e+12` | 1 to 1e+30 | Calibration: Becquerel of the source that follows a player, per Sv/h that SQ-Nuclear says the player receives. Check /nrc radstatus and adjust. |
| `minSvPerHour` | `1e-06` | 0 to 1000 | Below this rate (Sv/h in SQ-Nuclear) a player gets no source. SQ-Nuclear's own background is 2.7E-7. |
| `hazmatProtection` | `true` | true / false | Give SQ-Nuclear hazmat suits and the respirator protection against Nuclear Radiation, using SQ-Nuclear's own suit values. Off: SQ-Nuclear's suit is applied to the player's source instead, so it never protects against other Nuclear Radiation sources. |
| `respiratorFilterCheck` | `true` | true / false | Nuclear Radiation counts the SQ-Nuclear respirator as protection only while it still has filter time left. Needs hazmatProtection. |
| `isotope` | `nr:cs_137` | text | Nuclear Radiation isotope used for the source that follows a player. |

### `compat.burnt_additions`

| Option | Default | Allowed | What it does |
|---|---|---|---|
| `enabled` | `true` | true / false | Burnt Additions support. Off: the Burnt Additions mixins are not applied after a restart and nothing is registered. |
| `breathingEquipment` | `true` | true / false | Helmets in the tag burnt_additions:breathing_equipment (the Gas Mask and anything an addon adds) also protect against airborne radiation. Items Nuclear Radiation already has a protection for are left alone. |
| `breathingProtection` | `0.5` | 0 to 1 | Alpha and beta protection of such a helmet, 0 = none, 1 = full. Gamma and neutrons are not stopped by a mask. |
| `fireResuspension` | `true` | true / false | Burnt Additions' soul fire, flaming tar and devil flames lift ground fallout like vanilla fire does. Needs the PotR compat. |
| `fireShare` | `0.02` | 0 to 1 | Share of the chunk's ground fallout lifted per tick of such a fire. |
| `eruptionResuspension` | `true` | true / false | A Burnt Additions eruption block lifts a large part of the ground fallout of its chunk. Needs the PotR compat. |
| `eruptionShare` | `0.25` | 0 to 1 | Share of the chunk's ground fallout lifted per eruption tick. |

### `compat.detonations`

| Option | Default | Allowed | What it does |
|---|---|---|---|
| `enabled` | `true` | true / false | Alex's Caves nuclear explosions, including the ones of the Nuclear Bomb Bay, leave radioactive fallout in Nuclear Radiation. Off: the Nuke Bay mixin is not applied after a restart and no explosion is watched. |
| `nukeBayMultiplier` | `1` | 0 to 100 | Factor on the fallout of every Nuclear Bomb Bay bomb. A bay drops many bombs in a row, lower it if that is too much, 0 = no fallout from the bay. |
| `bqPerSquareBlock` | `4e+10` | 1 to 1e+30 | Calibration: total Becquerel of fallout per square block of blast radius. Radius 15 gives 9E12 Bq with the default. |
| `groundZeroShare` | `0.4` | 0 to 1 | Share of the fallout that stays at ground zero as a hot spot. |
| `airShare` | `0.3` | 0 to 1 | Share of the fallout lifted into the air so it drifts with the wind. Needs the PotR compat, otherwise this share is spread over the ring. |
| `falloutRadiusMultiplier` | `2.5` | 1 to 20 | Outer radius of the ring of hot spots, as a multiple of the blast radius. |
| `hotSpotMinutes` | `120` | 1 to 100000 | Minutes of game time (1200 ticks each) until a hot spot has faded to 1% of its start strength and is removed. |
| `maxHotSpots` | `96` | 8 to 4096 | Most hot spots alive at the same time. A new detonation removes the oldest ones when the limit is reached. |
| `isotope` | `nr:cs_137` | text | Nuclear Radiation isotope of the hot spots. |

### `compat.kubejs`

| Option | Default | Allowed | What it does |
|---|---|---|---|
| `enabled` | `true` | true / false | KubeJS bridge: the NRC object in server scripts. Off: scripts cannot reach Nuclear Radiation Compatibility and no script source or handler is kept. |
| `maxScriptSources` | `256` | 1 to 65536 | Most radiation sources scripts may keep alive at once. |
| `isotope` | `nr:cs_137` | text | Nuclear Radiation isotope of a script source when the script does not name one. |

### `compat.nr_optimizations`

| Option | Default | Allowed | What it does |
|---|---|---|---|
| `enabled` | `true` | true / false | Performance fixes for Nuclear Radiation. Off: the mixins are not applied after a restart. |
| `nearbyRadiusCap` | `64` | 4 to 256 | Largest radius in blocks Nuclear Radiation scans for entities around a dosed entity. 64 is Nuclear Radiation's own default, lower values are faster but entities far from a source stop being irradiated by it. |
| `mutationCheckEveryNthCall` | `1` | 1 to 100 | Only every Nth mutation check of an entity really runs, counted in Nuclear Radiation samples. 1 = off, vanilla behaviour. The saving is small, measure with spark before raising it. |
| `skippedEntityNamespaces` | `` | text | Comma separated mod ids whose mobs Nuclear Radiation does not simulate. The entity tag nuclearradiationcompatibility:nr_skipped_entities does the same per entity. |
