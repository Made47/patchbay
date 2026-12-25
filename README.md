# Patchbay (NeoForge and Fabric, 1.20.1 – 26.4.1)

*[Polska wersja: README.pl.md](README.pl.md)*

One control system for factories built from many tech mods: probes read machines, a control cabinet applies rules,
relays switch machines on and off. All code and art are original.

> **Made with AI.** This mod was created with the help of artificial intelligence (Claude by Anthropic),
> under the direction of the author.

> **Alpha.** Tested in single player with the mods listed under [Integrations](#integrations), not yet on a dedicated
> multiplayer server. Back up your world first.

## Versions
| Minecraft | NeoForge | Integrations |
|---|---|---|
| 1.20.1 | 47.1.106 (Forge 47.1) | Create, Mekanism, Powah, Generator Galore, Extreme Reactors, Industrial Foregoing, Ender IO, Tinkers' Construct, AE2, Refined Storage 1, KubeJS, Jade, JEI, REI, EMI |
| 1.21.1 | 21.1.268 | Create, Mekanism, Powah, Generator Galore, Extreme Reactors, Industrial Foregoing, Dyson Cube Project, Ender IO, Neo Tinkers', AE2, Refined Storage 2, KubeJS, Jade, JEI, REI, EMI |
| 26.1.2 | 26.1.2.130 | Powah, Industrial Foregoing, Ender IO, AE2, Refined Storage 2, KubeJS, Jade, JEI, REI |
| 26.3 | 26.3.0.119 | Powah, Neo Tinkers', AE2, Jade, JEI, REI |
| 26.4 | 26.4.0.34-beta | Neo Tinkers', Jade, JEI, REI |
| 26.4.1 | 26.4.1.5-beta | Neo Tinkers', AE2, Jade, JEI, REI |

| Minecraft | Fabric API | Integrations |
|---|---|---|
| 1.20.1 | 0.92.13 | Create, Powah, AE2, KubeJS, Jade, JEI, REI, EMI |
| 1.21.1 | 0.116.19 | Refined Storage 2, Jade, JEI, REI, EMI |
| 26.1.2 | 0.155.5 | Refined Storage 2, Jade, JEI, REI |
| 26.3 | 0.170.0 | Jade, JEI, REI |
| 26.4 | 0.169.4 | Jade, JEI, REI |
| 26.4.1 | 0.170.1 | Jade, JEI, REI |

Take the jar with your Minecraft version and loader in its name, and that version of NeoForge or Fabric API, or a newer one.
Fabric also needs Fabric Loader 0.20.1. The features are the same everywhere; an integration is missing where the other mod
had no release for that Minecraft version and loader.

## Content

| Item | Role |
|---|---|
| **Control Cabinet** | keeps up to 32 linked devices; right-click opens the rule editor |
| **Probe** | plate on a machine, reads items, fluids and energy through the face it hangs on |
| **Relay** | plate on a machine, gives a redstone signal to that machine only |
| **Monitor** | plate with a screen, shows values and the number of rules without data |
| **Linker** | links devices to a cabinet |

### Linking
1. Right-click a cabinet with the linker to select it.
2. Right-click a device to link it; click it again to unlink it.
3. Shift + right-click in the air clears the selection.

Links are wireless, up to 64 blocks within one dimension. A device belongs to one cabinet at a time.
Patchbay never loads chunks by itself.

### Rules
Right-click a cabinet, press **Add rule**, pick a probe, a value and a relay, and enter a threshold.
The search box also finds items the machine does not contain right now. Click a rule in the list to edit it;
its third line explains what it is doing or why it has no data.

A cabinet runs up to 16 rules, once per second: *when a value is below/above a threshold, switch a relay on or off;
stop at a second threshold*. Values can be amounts or percent of capacity.
- The topmost rule that is met decides about a relay. If no rule is met, the relay is off.
- When a rule has no data (probe removed, chunk not loaded), its relay is switched off, unless a higher rule decides.
- If the cabinet's own chunk is unloaded, relays keep their last state.

### Monitor
A linked monitor shows the values used by the rules. Right-click it to choose values yourself,
up to 4 per block.
Green means that a rule based on the value is active, red means no data; the bar shows how full the machine is.

Monitors placed next to each other on the same surface join into one screen when they form a full rectangle, up to 8 × 6 blocks.
- A joined screen shows up to 16 values and makes the text as large as it can.
- For the cabinet it is one device: link or right-click any part of it.
- Hold Shift while placing a monitor to keep it apart from its neighbors, for example to start a second screen.
- On machines and other blocks that open a window, monitors placed with Shift do join, because there you need Shift to
  place them at all.
- Monitors linked to different cabinets do not join.
- When a part is broken, the largest remaining part keeps the link and the values.
- Monitors placed before 0.1.0-alpha.3 join once you break one of them and place it again.

## Integrations
All of them are optional. Patchbay works without any of these mods. The versions tested on other Minecraft versions are
in `versions/*/gradle.properties`.

| Mod | What it adds | Tested on NeoForge 1.21.1 |
|---|---|---|
| Create | speed and stress of a kinetic network | 6.0.11 |
| Mekanism | chemicals, temperature, induction matrix | 10.7.20 |
| Mekanism Generators | energy production of generators | 10.7.20 |
| Powah | energy production of generators | 6.2.10 |
| Generator Galore | energy production of generators | 1.3.4 |
| Extreme Reactors | energy production of generators | 2.4.28 |
| Industrial Foregoing | energy production of generators | 3.6.40 |
| Dyson Cube Project | energy production of generators | 1.0.2 |
| Ender IO | energy production of generators, progress and state of machines, joined capacitor banks | 8.2.15-beta |
| Neo Tinkers' (Tinkers' Construct) | how full a smeltery is, heating, temperature, melting and casting progress | v42 |
| Applied Energistics 2 | items, fluids and energy of the whole network | 19.2.20 |
| Refined Storage 2 | items, fluids and energy of the whole network | 2.0.10 |
| JEI / REI / EMI | dragging an item or fluid into a rule or monitor | 19.76.1 / 16.0.799 / 1.1.24 |
| Jade | state of cabinets, probes, relays and monitors | 15.10.6 |
| KubeJS | own probe values, reacting to rules | 2101.7.2 |

### Create
A probe on a Create shaft, cogwheel or machine reads:
- **speed** in RPM, regardless of direction; an overstressed network stands still, so it shows 0,
- **network stress** in SU; as a percentage, anything above 100% means overstressed.

Create vaults and tanks work like ordinary containers. A relay on a clutch stops everything behind it.
Requires Create 6.0 or newer; on Fabric that is the separate mod Create Fabric.

### Mekanism
A probe reads every chemical in a machine and its **temperature** in kelvins. Items, fluids and energy (in FE) are read
like in any other mod. The probe also works on a face closed in the machine's side configuration.

On any wall block of a finished **induction matrix**, also on structural glass, a probe reads:
- **matrix energy** in FE; for the state of charge set a rule to percent,
- **matrix input** and **matrix output** in FE/t; 100% is the transfer limit of its providers.

On an induction port the list also has the plain "Energy" value. It stops at about 2.1 billion FE, so use "Matrix energy".

### Ender IO
A probe on a machine reads its **progress** in percent, for example of an alloy smelter, SAG mill, slicer or soul binder,
and its **states**. A state is 1 when it is true and 0 when it is not, so a rule can say "out of energy above 0, switch the generator on":
working, out of energy, no capacitor, output full, energy buffer full (generators), no fuel (stirling generator), stopped by redstone.
The list shows only the states that the machine has.

On any block of joined **capacitor banks** a probe reads "Capacitor bank energy": the energy of all of them together, in FE.
The plain "Energy" value stops at about 2.1 billion FE. On Minecraft 1.21.1 this needs Ender IO 8.2.13 or newer,
and on 26.1.2 9.0.7 or newer. Energy production of generators is described below.

### Tinkers' Construct
On Minecraft 1.20.1 this is the original Tinkers' Construct, 3.10 or newer; on newer versions its port Neo Tinkers'.

- On the controller of a **smeltery or foundry**, or on a drain, a probe reads the molten fluids, also in percent of the whole tank.
- On the controller and on most other blocks of the finished structure: **structure complete**, **heating** (1 or 0), **temperature** in °C and
  **melting progress**, the average of all items that are melting. For an alarm about a broken wall put the probe on the controller,
  because the other blocks have no data once the structure is incomplete.
- On a **melter** and an **alloyer**: heating and temperature, on a melter also melting progress.
- On a **casting table or basin**: casting progress, from the moment it is full of fluid.

Tinkers' machines burn fuel only when they have something to melt or alloy, so an idle one shows heating 0 and temperature 0 even with fuel in its tank.

### Energy production
A probe on a generator reads its **energy production** in FE/t, whatever amount the cables take away:

| Mod | Generators |
|---|---|
| Mekanism Generators | solar, wind, heat, bio, gas-burning, industrial turbine, fusion reactor |
| Powah | furnator, magmator, thermo generator, solar panel, reactor |
| Generator Galore | all |
| Extreme Reactors | passively cooled reactor, turbine; an actively cooled reactor makes steam, so it shows 0 |
| Industrial Foregoing | pitiful, biofuel and mycelial generators |
| Dyson Cube Project | ray receiver |
| Ender IO | stirling generator, soul engine, photovoltaic modules (solar panels) |

- On a reactor or turbine, the probe works on any block of the finished structure.
- Mekanism wind generators, Powah solar panels, and Ender IO stirling generators and solar panels keep showing their output when their buffer is full.
- On joined Ender IO solar panels the production is that of the one panel with the probe, and the energy is that of all of them.
- An Ender IO soul engine makes energy in portions, so its production is an average; it stops and shows 0 when its buffer is full.
- An Ender IO stirling generator without a capacitor makes no energy, so it shows 0.
- A ray receiver shows all the power its Dyson sphere can give it, also when its buffer is full or other receivers share the sphere.

### AE2 and Refined Storage
Hang a probe on any block of the network, for example a drive or a controller. It reads the amount of an item or fluid in
the **whole network** and the network's energy. Variants of an item, such as renamed or damaged ones, are counted together.
A network without power has **no data** instead of zero, so a rule like "iron below 1000" does not start a machine by mistake.
After power returns, a Refined Storage network has no data for about 2 more seconds, until its storages are back.
The value list shows the 200 largest entries; the search box finds the rest.

**Item disks** and **Fluid disks** show how full the whole network's disks are. Set a rule to percent, for example
"item disks above 90%", to get a warning before the network runs out of space.
- AE2: counts cells in drives and ME chests, in bytes. A cell also has a limit of item types, so it can refuse a new item
  before all its bytes are used.
- Refined Storage: counts disks in disk drives and storage blocks, in items or mB.
- External storage (a storage bus, an external storage) and creative disks are not counted.

### JEI, REI and EMI
Drag an item or fluid from the list onto the value button in the rule editor, or onto the open value list in the rule
editor or monitor. Dragging does not work in REI 26.1.819 for Minecraft 26.1.2, also outside Patchbay; use JEI there.

### KubeJS
```js
// kubejs/startup_scripts/patchbay.js
PatchbayEvents.adapters(event => {
  event.create('composter')
    .block('minecraft:composter')
    .metric('level', 'Compost', block => [Number(block.properties.level), 8])
})
```
```js
// kubejs/server_scripts/patchbay.js
PatchbayEvents.ruleChanged(event => {
  if (event.state == 'active') {
    console.info(`Rule ${event.number} is active, value: ${event.value}`)
  }
})
```
A metric function returns a number, `[amount, capacity]`, or `null` when there is no data. States are `disabled`, `idle`,
`active`, `overridden` and `error` (no data). The event also has `level`, `block` (the cabinet), `metric`, `metricName`,
`oldState` and `reason`. `Patchbay.read(level, pos, adapter, key)` returns the value read by the probe at `pos` or `null`,
and `Patchbay.metrics(level, pos)` lists everything that probe can read. Startup scripts need a game restart.

### Adapters for other mods
Every mod that exposes items, fluids or energy in the standard way works without an adapter: capabilities on NeoForge,
the Transfer API and Team Reborn Energy on Fabric.
For other data implement `ProbeAdapter` from `pl.geesio.patchbay.api` and register it with `ProbeAdapters.register`
in your mod constructor (`onInitialize` on Fabric). An adapter that throws is logged and disabled until restart; the others keep working.
`RuleChangedEvent` reports every change of a rule's state, on the NeoForge event bus or through `RuleChangedEvent.EVENT` on Fabric.

## Roadmap
- [x] Blocks, linker, links
- [x] Reading items, fluids and energy, rule engine
- [x] Rule editor
- [x] Monitor
- [x] Create adapter, first alpha
- [x] Mekanism, Powah, Generator Galore, Extreme Reactors, Industrial Foregoing, Dyson Cube Project, Ender IO, Tinkers' Construct, AE2, Refined Storage, JEI, REI, EMI, Jade, KubeJS
- [x] Joined monitors
- [x] NeoForge 1.20.1, 26.1.2, 26.3, 26.4 and 26.4.1
- [x] Fabric for the same Minecraft versions

## Building
Requires **JDK 25** to run Gradle; it downloads JDK 17 and 21 for older Minecraft versions by itself.
`<version>` is one of `1.20.1-neoforge`, `1.21.1-neoforge`, `26.1.2-neoforge`, `26.3-neoforge`, `26.4-neoforge`, `26.4.1-neoforge`,
or the same with `-fabric`.

| Command | Result |
|---|---|
| `./gradlew build` | jars for all versions in `versions/*/build/libs/` |
| `./gradlew :<version>:build` | jar for one version |
| `./gradlew :<version>:runClient` | game with the mod |
| `./gradlew :<version>:runGameTestServer` | in-game tests |
| `./gradlew :<version>:runGameTestServer -Pwith=all` | tests with every integrated mod except JEI, REI and EMI; `-Pwith=ae2,jei` picks them one by one (also works with `runClient`) |
| `./gradlew -Ponly=<version> …` | prepares only that version, which makes the first run much shorter |
| `python3 tools/gen_assets.py` | regenerates assets and data (needs Pillow) |

All versions share the code in `src/`; differences are marked with [Stonecutter](https://stonecutter.kikugie.dev/)
comments (`//? if >=26.1 {`), and versions of the game and other mods are in `versions/*/gradle.properties`.

GitHub Actions builds and tests every push; the jars are under **Actions → (latest run) → Artifacts**.
