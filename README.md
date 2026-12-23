# Patchbay (NeoForge 1.21.1)

*[Polska wersja: README.pl.md](README.pl.md)*

One control system for factories built from many tech mods: probes read machines, a control cabinet applies rules,
relays switch machines on and off. All code and art are original.

> **Made with AI.** This mod was created with the help of artificial intelligence (Claude by Anthropic),
> under the direction of the author.

> **Early development.** Blocks, linking, probe readings and the rule engine work, but there is no rule editor yet,
> so rules cannot be created in game. Monitors stay blank.

## Content

| Item | Role |
|---|---|
| **Control Cabinet** | keeps up to 32 linked devices; right-click shows how many are linked |
| **Probe** | plate on a machine, reads items, fluids and energy through the face it hangs on |
| **Relay** | plate on a machine, gives a redstone signal to that machine only |
| **Monitor** | plate that will show values and warnings |
| **Linker** | links devices to a cabinet |

### Linking
1. Right-click a cabinet with the linker to select it.
2. Right-click a device to link it; click it again to unlink it.
3. Shift + right-click in the air clears the selection.

Links are wireless, up to 64 blocks within one dimension. A device belongs to one cabinet at a time.
Patchbay never loads chunks by itself.

### Rules
A cabinet runs up to 16 rules, once per second: *when a value is below/above a threshold, switch a relay on or off;
stop at a second threshold*. Values can be amounts or percent of capacity.
- The topmost rule that is met decides about a relay. If no rule is met, the relay is off.
- When a rule has no data (probe removed, chunk not loaded), its relay is switched off, unless a higher rule decides.
- If the cabinet's own chunk is unloaded, relays keep their last state.

### Adapters for other mods
Every mod that exposes the standard NeoForge item, fluid or energy capabilities works without an adapter.
For other data implement `ProbeAdapter` from `pl.geesio.patchbay.api` and register it with `ProbeAdapters.register`
in your mod constructor. An adapter that throws is logged and disabled until restart; the others keep working.

## Roadmap
- [x] Blocks, linker, links
- [x] Reading items, fluids and energy, rule engine
- [ ] Rule editor
- [ ] Monitor
- [ ] Create adapter, first alpha

## Building
Requires **JDK 21**.

| Command | Result |
|---|---|
| `./gradlew build` | jar in `build/libs/` |
| `./gradlew runClient` | game with the mod |
| `./gradlew runGameTestServer` | in-game tests |
| `python3 tools/gen_assets.py` | regenerates assets and data (needs Pillow) |

GitHub Actions builds and tests every push; the jar is under **Actions → (latest run) → Artifacts**.
