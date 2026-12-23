# Patchbay (NeoForge 1.21.1)

*[Polska wersja: README.pl.md](README.pl.md)*

One control system for factories built from many tech mods: probes read machines, a control cabinet applies rules,
relays switch machines on and off. All code and art are original.

> **Made with AI.** This mod was created with the help of artificial intelligence (Claude by Anthropic),
> under the direction of the author.

> **Early development.** Blocks and linking work. Probes do not read anything yet, and there are no rules,
> so relays are never switched on and monitors stay blank.

## Content

| Item | Role |
|---|---|
| **Control Cabinet** | keeps up to 32 linked devices; right-click shows how many are linked |
| **Probe** | plate on a machine, will read items, fluids and energy |
| **Relay** | plate on a machine, gives a redstone signal to that machine only |
| **Monitor** | plate that will show values and warnings |
| **Linker** | links devices to a cabinet |

### Linking
1. Right-click a cabinet with the linker to select it.
2. Right-click a device to link it; click it again to unlink it.
3. Shift + right-click in the air clears the selection.

Links are wireless, up to 64 blocks within one dimension. A device belongs to one cabinet at a time.
Patchbay never loads chunks by itself.

## Roadmap
- [x] Blocks, linker, links
- [ ] Reading items, fluids and energy, rule engine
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
