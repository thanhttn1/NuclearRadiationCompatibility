# KubeJS guide

For modpack makers: change how Nuclear Radiation Compatibility behaves from a KubeJS server script.

Try every script in a test world before you ship a pack.

## Contents

1. [Setup](#setup)
2. [The NRC object](#the-nrc-object)
3. [What every compat gives a script](#what-every-compat-gives-a-script)
4. [Calculating the radiation in a script instead of the config](#calculating-the-radiation-in-a-script-instead-of-the-config)
5. [Examples](#examples)
6. [Sample script to start from](#sample-script-to-start-from)
7. [Troubleshooting](#troubleshooting)

## Setup

Put the Kubejs and Rhino jars into your mods' modpack.

Put scripts in `kubejs/server_scripts/` of the instance, for example `kubejs/server_scripts/nrc.js`. The `NRC` object exists only in server scripts. After editing a script, `/reload` applies it.

## The NRC object

| Call | What it does |
|---|---|
| `NRC.modules()` | List of the module ids, the same ones `/nrc status` prints |
| `NRC.isActive(id)` | `true` while the module is `ACTIVE` |
| `NRC.status(id)` | Status name: `ACTIVE`, `DISABLED_BY_CONFIG`, `MISSING_MOD`, ... |
| `NRC.onForeignSource(fn)` | `fn(event)` runs for the radiation any other mod puts on a player |
| `NRC.onForeignSource(modId, fn)` | Same, only for one mod |
| `NRC.onDetonation(fn)` | `fn(event)` runs for every nuclear detonation |
| `NRC.detonate(level, x, y, z, blastRadius)` | Creates fallout like a detonation, returns `true` when it worked |
| `NRC.radiusOf(entityTypeId, fn)` | Teaches the bridge the blast radius of an explosion entity, `fn(entity)` returns blocks |
| `NRC.addSource(level, x, y, z, bq)` | Creates a radiation source, returns its id (empty text on failure) |
| `NRC.addSource(level, x, y, z, bq, isotope)` | Same with an isotope such as `'nr:cs_137'` |
| `NRC.setSourceBq(id, bq)` | Changes the strength of a source from `addSource` |
| `NRC.removeSource(id)` | Removes a source from `addSource` |
| `NRC.armor(itemId, xray, alpha, beta, neutron, gas)` | Gives an armor item protection, values 0 to 1, `gas` marks a helmet that also stops airborne radiation |
| `NRC.bindItem(itemId, isotope, bq)` | Makes an item radioactive: a source of `bq` Becquerel while carried |

Events:

| `onForeignSource` event | |
|---|---|
| `event.modId` | `hbm`, `createnuclear`, `alexscaves` or `nuclearsq` |
| `event.player`, `event.level` | The player and the world |
| `event.amount` | The other mod's own number: HBM RAD/s, Create Nuclear biome value, Alex's Caves effect level, SQ-Nuclear Sv/h |
| `event.setAmount(n)` | Changes that number, the config calibration still turns it into Becquerel |
| `event.setBq(bq)` | Skips the config calibration, the player gets a source of exactly `bq` Becquerel. `0` takes it back |
| `event.cancel()` | The player gets no source from that mod this pass |

| `onDetonation` event | |
|---|---|
| `event.sourceId` | Entity type id of the explosion (`alexscaves:nuclear_explosion`), `command`, `kubejs` or what an addon reports |
| `event.level`, `event.dimension`, `event.x`, `event.y`, `event.z` | Where |
| `event.blastRadius`, `event.setBlastRadius(n)` | Blast radius in blocks |
| `event.falloutMultiplier`, `event.setFalloutMultiplier(f)` | Factor on the total fallout |
| `event.cancel()` | No fallout for this detonation |

Things to know:

- Everything a script registers (handlers, armor, item bindings, sources) is dropped on `/reload` and on server stop, and the scripts that run next register again. A source from `addSource` is removed on `/reload` and on stop, so a script that wants one permanent source calls `addSource` again every time it loads.
- Armor and item bindings are applied on the next server tick. An item binding is only created for an item that Nuclear Radiation has no binding for yet, to change a binding of a vanilla item edit it in Nuclear Radiation's own datapack data.
- A script error inside a handler is logged (the first five per reload) and the event goes on, it never crashes the mod that raised it.
- All of it is off with `compat.kubejs.enabled = false`.

## What every compat gives a script

| Compat | Module id | What a script can do |
|---|---|---|
| HBM / NTM Space | `hbm_content`, `hbm_radiation_bridge`, `hbm_radiation_takeover`, `ntmspace_bridge` | `onForeignSource('hbm', ...)` changes or replaces the RAD/s to Becquerel conversion of a player. Needs `radiationMode = MIRROR`, in `NR_ONLY` HBM's radiation is Nuclear Radiation's own and has no player mirror |
| Mekanism | `mekanism_bridge` | Nothing to convert. `NRC.armor` can add protection, Mekanism's devices follow Nuclear Radiation's level |
| Create Nuclear | `createnuclear_bridge` | `onForeignSource('createnuclear', ...)` for the irradiated biome value of a player |
| Create: CROWNS | `crowns_bridge` | Assemblies are sources of their own, use `NRC.addSource` for extra ones |
| Alex's Caves | `alexscaves_bridge` | `onForeignSource('alexscaves', ...)` for the effect level of the Irradiated effect, `NRC.armor` for more protective items |
| Nuclear detonations (Alex's Caves bombs, the Nuke Bay, other mods) | `detonation_bridge` | `onDetonation`, `detonate`, `radiusOf`, and the entity tag below |
| Pollution of the Realms | `potr_fallout` | Fallout of a detonation joins its air, so `onDetonation` shapes PotR fallout too |
| Pollutant Pump, Advanced Chimneys | `pollutant_pump_bridge`, `adchimneys_bridge` | Nothing of their own, they work on the PotR fallout |
| Burnt | `burnt_bridge` | Nothing of its own, Burnt's wind and fires work on the PotR fallout |
| Burnt Additions | `burnt_additions_bridge` | `NRC.armor` or the tag `burnt_additions:breathing_equipment` (a KubeJS tag event can fill it) for more breathing helmets |
| SQ-Nuclear | `sqnuclear_bridge` | `onForeignSource('nuclearsq', ...)` for the Sv/h of SQ-Nuclear at a player |
| KubeJS | `kubejs_bridge` | This page |

Another mod's nuclear bomb joins the detonation bridge in two steps:

```js
ServerEvents.tags('entity_type', event => {
  event.add('nuclearradiationcompatibility:nuclear_explosions', 'mymod:mega_explosion')
})
```

and, only when the default blast radius (`compat.detonations.defaultBlastRadius`) is wrong for it, a radius in blocks (`entity` is the explosion entity):

```js
NRC.radiusOf('mymod:mega_explosion', entity => 40)
```

The entity has to be a new entity in the world when the bomb goes off, an entity that is loaded back from disk does not count. The Nuke Bay needs no step at all: its tiny nuke creates Alex's Caves' own explosion entity.

## Calculating the radiation in a script instead of the config

There are two ways to say how strong a foreign source is, and they can be mixed per mod.

**Option 1, the config.** Each bridge multiplies the other mod's number by a calibration: `compat.alexs_caves.bqPerEffectLevel`, `compat.sq_nuclear.bqPerSvPerHour`, `compat.hbm.bqPerHbmRad`, `compat.create_nuclear.biomeBqPerValue`. One number per mod, the same for every player.

**Option 2, a script.** Leave the config alone and compute the Becquerel yourself, with any rule you like (dimension, player, time of day, game stage):

```js
NRC.onForeignSource('alexscaves', event => {
  event.setBq(event.amount * 2.5e13)
})
```

`setBq` skips the config calibration for that player and pass. A handler that only calls `setAmount` keeps option 1 and just changes the input. A handler that does nothing for some players leaves them on option 1. `cancel()` takes the source away.

For the detonation fallout the numbers are `compat.detonations.bqPerSquareBlock` (config) or `event.setFalloutMultiplier(f)` and `event.setBlastRadius(n)` (script).

To find a good number: stand still for about 10 seconds, run `/nrc radstatus`, and use `new = current x wanted Sv/h / measured Sv/h`, see [Units and calibration](features.md#units-and-calibration).

## Examples

All examples go in `kubejs/server_scripts/`.

### 1. Check what is active

```js
ServerEvents.loaded(event => {
  NRC.modules().forEach(id => {
    console.info('NRC ' + id + ': ' + NRC.status(id))
  })
})
```

### 2. Alex's Caves: a stronger irradiation, only in the Overworld

```js
NRC.onForeignSource('alexscaves', event => {
  const dimension = event.level.dimension().location().toString()
  if (dimension === 'minecraft:overworld') {
    event.setBq(event.amount * 3e14)
  }
})
```

Players in other dimensions keep the config value.

### 3. SQ-Nuclear: nothing for creative players

```js
NRC.onForeignSource('nuclearsq', event => {
  if (event.player.isCreative()) event.cancel()
})
```

### 4. Weaker fallout underground, none in a world you do not want it in

```js
NRC.onDetonation(event => {
  if (event.dimension === 'minecraft:the_end') {
    event.cancel()
    return
  }
  if (event.y < 0) event.setFalloutMultiplier(0.3)
})
```

### 5. A bomb of another mod

```js
ServerEvents.tags('entity_type', event => {
  event.add('nuclearradiationcompatibility:nuclear_explosions', 'mymod:mega_explosion')
})

NRC.radiusOf('mymod:mega_explosion', entity => 40)
```

### 6. A nether star that sets off fallout (for testing)

```js
ItemEvents.rightClicked('minecraft:nether_star', event => {
  NRC.detonate(event.level, event.player.x, event.player.y, event.player.z, 20)
})
```

`/nrc detonate 20` does the same without a script.

### 7. A permanent hot spot at spawn

```js
ServerEvents.loaded(event => {
  const level = event.server.overworld()
  NRC.addSource(level, 0, 80, 0, 5e12, 'nr:cs_137')
})
```

The source is removed on `/reload` and on stop, and this script makes it again every time it loads. Keep the id from `addSource` when you want to change or remove it later with `NRC.setSourceBq(id, bq)` and `NRC.removeSource(id)`.

### 8. Protection and radioactive items

```js
NRC.armor('minecraft:leather_helmet', 0.0, 0.3, 0.3, 0.0, true)
NRC.armor('mymod:lead_chestplate', 0.6, 0.9, 0.9, 0.2, false)
NRC.bindItem('mymod:glowing_ore', 'nr:u_238', 4e9)
```

Protection values run from 0 (nothing) to 1 (everything), pieces of a suit combine.

### 9. Hide the mirror of one mod for everyone but operators

```js
NRC.onForeignSource('createnuclear', event => {
  if (!event.player.hasPermissions(2)) event.cancel()
})
```

## Sample script to start from

Copy this as `kubejs/server_scripts/nrc.js` and delete what you do not need.

```js
// Status in the log when the world has loaded
ServerEvents.loaded(event => {
  NRC.modules().forEach(id => console.info('NRC ' + id + ': ' + NRC.status(id)))
})

// Radiation maths of your own for Alex's Caves
NRC.onForeignSource('alexscaves', event => {
  event.setBq(event.amount * 1e14)
})

// Fallout rules
NRC.onDetonation(event => {
  if (event.y < 0) event.setFalloutMultiplier(0.3)
})

// Bombs of other mods
ServerEvents.tags('entity_type', event => {
  // event.add('nuclearradiationcompatibility:nuclear_explosions', 'mymod:mega_explosion')
})

// Gear and items
// NRC.armor('mymod:lead_chestplate', 0.6, 0.9, 0.9, 0.2, false)
// NRC.bindItem('mymod:glowing_ore', 'nr:u_238', 4e9)
```

## Troubleshooting

- **`NRC is not defined`**: the script is not in `server_scripts`, or `kubejs_bridge` is not `ACTIVE`. Run `/nrc status`.
- **`MISSING_MOD`**: KubeJS or Nuclear Radiation is not installed.
- **A handler seems ignored**: look in `logs/latest.log` for `a KubeJS handler failed`, and in `logs/kubejs/server.log` for script errors.
- **A detonation leaves nothing**: `/nrc status` must show `detonation_bridge: ACTIVE`. An Alex's Caves "intentional game design" explosion and an explosion whose entity is not in the tag are ignored.
- **`addSource` returns an empty text**: the module is not active, the level is not a server level, `bq` is 0 or less, or `compat.kubejs.maxScriptSources` is reached.
