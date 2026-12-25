#!/usr/bin/env python3
"""Generuje zasoby i dane Patchbay (modele, tekstury, receptury, łupy, tłumaczenia, szablon testów).

Uruchamianie z głównego folderu projektu: python3 tools/gen_assets.py   (wymaga: pip install pillow)
"""
import gzip
import json
import struct
from pathlib import Path

from PIL import Image, ImageDraw

RES = Path(__file__).resolve().parent.parent / "src/main/resources"
ASSETS = RES / "assets/patchbay"
DATA = RES / "data"

DARK, BODY, LIGHT, EDGE = "#2b2f38", "#4a505c", "#6b7382", "#1b1e24"
COPPER, TEAL, RED, OFF = "#c8743c", "#35d0ba", "#ff4b3e", "#5a2622"


def write_json(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


# ---------- łączenie monitorów ----------

MONITOR_FRAME = {"left": (0, 0, 0, 15), "right": (15, 0, 15, 15), "top": (0, 0, 15, 0), "bottom": (0, 15, 15, 15)}


def monitor_joints():
    """Wszystkie zestawy połączonych stron."""
    sides = list(MONITOR_FRAME)
    return [tuple(s for i, s in enumerate(sides) if bits >> i & 1) for bits in range(1 << len(sides))]


def monitor_name(joined):
    return "_".join(("monitor", *joined))


# ---------- tekstury ----------

def save(img, kind, name):
    path = ASSETS / f"textures/{kind}/{name}.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def panel(fill=BODY):
    """Metalowa płyta z jasną krawędzią u góry i ciemną na dole."""
    img = Image.new("RGBA", (16, 16), fill)
    d = ImageDraw.Draw(img)
    d.rectangle((0, 0, 15, 15), outline=EDGE)
    d.line((1, 1, 14, 1), fill=LIGHT)
    d.line((1, 1, 1, 14), fill=LIGHT)
    d.line((2, 14, 14, 14), fill=DARK)
    d.line((14, 2, 14, 14), fill=DARK)
    return img, d


def plate():
    """Mała płytka 8x8 pośrodku tekstury (sonda, przekaźnik)."""
    img = Image.new("RGBA", (16, 16), BODY)
    d = ImageDraw.Draw(img)
    d.rectangle((4, 4, 11, 11), fill=BODY, outline=EDGE)
    d.line((5, 5, 10, 5), fill=LIGHT)
    return img, d


def textures():
    img, d = panel()
    save(img, "block", "cabinet_side")

    img, d = panel()
    for y in (5, 8, 11):
        d.line((4, y, 11, y), fill=EDGE)
    save(img, "block", "cabinet_top")

    img, d = panel()
    d.rectangle((3, 3, 12, 7), fill=EDGE)
    d.line((4, 5, 6, 5), fill=TEAL)
    d.line((7, 4, 8, 4), fill=TEAL)
    d.line((9, 6, 11, 6), fill=TEAL)
    for i, x in enumerate((3, 6, 9, 12)):      # gniazda krosownicy
        d.point((x, 10), fill=COPPER)
        d.point((x, 12), fill=TEAL if i % 2 else COPPER)
    save(img, "block", "cabinet_front")

    img, d = plate()
    d.rectangle((6, 6, 9, 9), fill=EDGE)
    d.rectangle((7, 7, 8, 8), fill=TEAL)
    save(img, "block", "probe")

    for name, color in (("relay", OFF), ("relay_on", RED)):
        img, d = plate()
        d.rectangle((6, 7, 9, 8), fill=color)
        d.point((5, 10), fill=COPPER)
        d.point((10, 10), fill=COPPER)
        save(img, "block", name)

    img, d = panel(DARK)
    d.rectangle((2, 2, 13, 12), fill=EDGE)
    d.line([(3, 10), (5, 8), (7, 9), (9, 5), (12, 4)], fill=TEAL)
    d.point((13, 14), fill=COPPER)
    save(img, "block", "monitor_item")

    img, d = panel(DARK)                       # w świecie treść rysuje MonitorRenderer
    for joined in monitor_joints():            # bez ramki po stronach połączonych z innym monitorem
        d.rectangle((0, 0, 15, 15), fill=EDGE)
        for side, line in MONITOR_FRAME.items():
            if side not in joined:
                d.line(line, fill=BODY)
        save(img, "block", monitor_name(joined))

    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.line((3, 13, 8, 8), fill=EDGE, width=3)      # rękojeść
    d.line((3, 13, 8, 8), fill=COPPER)
    d.rectangle((7, 4, 11, 8), fill=BODY, outline=EDGE)
    d.point((9, 6), fill=TEAL)
    d.line((11, 4, 13, 2), fill=LIGHT)
    d.point((13, 2), fill=TEAL)
    save(img, "item", "linker")


# ---------- modele ----------

# Model leży na podłodze (facing=up), pozostałe kierunki to obroty.
ROTATIONS = {
    "up": {}, "down": {"x": 180}, "north": {"x": 90}, "south": {"x": 90, "y": 180},
    "west": {"x": 90, "y": 270}, "east": {"x": 90, "y": 90},
}


def plate_model(name, inset):
    a, b = inset, 16 - inset
    side = {"texture": "#side", "uv": [a, 14, b, 16]}
    faces = {f: dict(side) for f in ("north", "south", "west", "east")}
    # obrót o 180, żeby na ścianie góra tekstury była na górze
    faces["up"] = {"texture": "#front", "uv": [a, a, b, b], "rotation": 180}
    faces["down"] = {"texture": "#side", "uv": [a, a, b, b], "cullface": "down"}
    write_json(ASSETS / f"models/block/{name}.json", {
        "parent": "minecraft:block/block",
        "textures": {"front": f"patchbay:block/{name}", "side": "patchbay:block/cabinet_side",
                     "particle": "patchbay:block/cabinet_side"},
        "elements": [{"from": [a, 0, a], "to": [b, 2, b], "faces": faces}],
    })


def models():
    for name, inset in (("probe", 4), ("relay", 4), ("relay_on", 4)):
        plate_model(name, inset)
    write_json(ASSETS / "blockstates/probe.json", {"variants": {
        f"facing={d}": {"model": "patchbay:block/probe", **rot} for d, rot in ROTATIONS.items()}})
    variants = {}
    for joined in monitor_joints():
        plate_model(monitor_name(joined), 0)
        for d, rot in ROTATIONS.items():
            # na podłodze i suficie góra tekstury jest po przeciwnej stronie niż góra treści
            turn = {"y": 180} if d in ("up", "down") else {}
            sides = ",".join(f"{side}={str(side in joined).lower()}" for side in MONITOR_FRAME)
            variants[f"facing={d},{sides}"] = {"model": f"patchbay:block/{monitor_name(joined)}", **rot, **turn}
    write_json(ASSETS / "blockstates/monitor.json", {"variants": variants})
    write_json(ASSETS / "blockstates/relay.json", {"variants": {
        f"facing={d},powered={str(on).lower()}": {"model": "patchbay:block/relay" + ("_on" if on else ""), **rot}
        for d, rot in ROTATIONS.items() for on in (False, True)}})

    write_json(ASSETS / "models/block/cabinet.json", {
        "parent": "minecraft:block/orientable",
        "textures": {"front": "patchbay:block/cabinet_front", "side": "patchbay:block/cabinet_side",
                     "top": "patchbay:block/cabinet_top"}})
    write_json(ASSETS / "blockstates/cabinet.json", {"variants": {
        f"facing={d}": {"model": "patchbay:block/cabinet", **({"y": y} if y else {})}
        for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})

    write_json(ASSETS / "models/item/cabinet.json", {"parent": "patchbay:block/cabinet"})
    for name, scale in (("probe", 1.7), ("relay", 1.7), ("monitor", 0.9)):
        write_json(ASSETS / f"models/item/{name}.json", {      # w ekwipunku przodem do gracza
            "parent": f"patchbay:block/{name}",
            **({"textures": {"front": "patchbay:block/monitor_item"}} if name == "monitor" else {}),
            "display": {"gui": {"rotation": [90, 180, 0], "scale": [scale] * 3}}})
    write_json(ASSETS / "models/item/linker.json", {
        "parent": "minecraft:item/handheld", "textures": {"layer0": "patchbay:item/linker"}})


# ---------- dane ----------

def shaped(name, count, pattern, **key):
    write_json(DATA / f"patchbay/recipe/{name}.json", {
        "type": "minecraft:crafting_shaped", "category": "redstone", "pattern": pattern,
        "key": {k: {"tag": v[1:]} if v.startswith("#") else {"item": v} for k, v in key.items()},
        "result": {"id": f"patchbay:{name}", "count": count}})


def data():
    iron, copper, redstone = "#c:ingots/iron", "#c:ingots/copper", "#c:dusts/redstone"
    shaped("cabinet", 1, ["ICI", "RKR", "ICI"], I=iron, C=copper, R=redstone, K="minecraft:comparator")
    shaped("probe", 4, [" Q ", "CRC"], Q="#c:gems/quartz", C=copper, R=redstone)
    shaped("relay", 4, [" T ", "CRC"], T="minecraft:redstone_torch", C=copper, R=redstone)
    shaped("monitor", 1, ["IGI", "GRG", "IGI"], I=iron, G="#c:glass_panes", R=redstone)
    shaped("linker", 1, ["  C", " R ", "I  "], C=copper, R=redstone, I=iron)

    blocks = ("cabinet", "probe", "relay", "monitor")
    for name in blocks:
        write_json(DATA / f"patchbay/loot_table/blocks/{name}.json", {
            "type": "minecraft:block",
            "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"patchbay:{name}"}],
                       "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    write_json(DATA / "minecraft/tags/block/mineable/pickaxe.json",
               {"values": [f"patchbay:{name}" for name in blocks]})


LANG = {
    "itemGroup.patchbay": ("Patchbay", "Patchbay"),
    "block.patchbay.cabinet": ("Control Cabinet", "Szafa sterownicza"),
    "block.patchbay.probe": ("Probe", "Sonda"),
    "block.patchbay.relay": ("Relay", "Przekaźnik"),
    "block.patchbay.monitor": ("Monitor", "Monitor"),
    "item.patchbay.linker": ("Linker", "Łącznik"),
    "tooltip.patchbay.linker.empty": ("Right-click a control cabinet to select it",
                                      "Kliknij prawym szafę sterowniczą, żeby ją wybrać"),
    "tooltip.patchbay.linker.selected": ("Cabinet: %s, %s, %s", "Szafa: %s, %s, %s"),
    "metric.patchbay.items_total": ("All items", "Wszystkie przedmioty"),
    "metric.patchbay.fluids_total": ("All fluids", "Wszystkie płyny"),
    "metric.patchbay.energy": ("Energy", "Energia"),
    "metric.patchbay.energy_production": ("Energy production (FE/t)", "Produkcja energii (FE/t)"),
    "metric.patchbay.create.speed": ("Speed (RPM)", "Prędkość (RPM)"),
    "metric.patchbay.create.stress": ("Network stress (SU)", "Obciążenie sieci (SU)"),
    "metric.patchbay.chemicals_total": ("All chemicals", "Wszystkie chemikalia"),
    "metric.patchbay.temperature": ("Temperature (K)", "Temperatura (K)"),
    "metric.patchbay.induction_matrix.stored": ("Matrix energy (FE)", "Energia macierzy (FE)"),
    "metric.patchbay.induction_matrix.input": ("Matrix input (FE/t)", "Wejście macierzy (FE/t)"),
    "metric.patchbay.induction_matrix.output": ("Matrix output (FE/t)", "Wyjście macierzy (FE/t)"),
    "metric.patchbay.enderio_machine.progress": ("Progress (%)", "Postęp (%)"),
    "metric.patchbay.enderio_machine.active": ("Working (1/0)", "Pracuje (1/0)"),
    "metric.patchbay.enderio_machine.no_power": ("Out of energy (1/0)", "Brak energii (1/0)"),
    "metric.patchbay.enderio_machine.no_capacitor": ("No capacitor (1/0)", "Brak kondensatora (1/0)"),
    "metric.patchbay.enderio_machine.empty_input": ("No fuel (1/0)", "Brak paliwa (1/0)"),
    "metric.patchbay.enderio_machine.full_output": ("Output full (1/0)", "Pełne wyjście (1/0)"),
    "metric.patchbay.enderio_machine.full_power": ("Energy buffer full (1/0)", "Pełny bufor energii (1/0)"),
    "metric.patchbay.enderio_machine.redstone": ("Stopped by redstone (1/0)", "Zatrzymana redstonem (1/0)"),
    "metric.patchbay.smeltery.structure": ("Structure complete (1/0)", "Konstrukcja kompletna (1/0)"),
    "metric.patchbay.smeltery.heating": ("Heating (1/0)", "Grzeje (1/0)"),
    "metric.patchbay.smeltery.temperature": ("Temperature (°C)", "Temperatura (°C)"),
    "metric.patchbay.smeltery.melting": ("Melting progress (%)", "Postęp topienia (%)"),
    "metric.patchbay.smeltery.casting": ("Casting progress (%)", "Postęp odlewania (%)"),
    "metric.patchbay.capacitor_bank": ("Capacitor bank energy (FE)", "Energia banku kondensatorów (FE)"),
    "metric.patchbay.network_energy": ("Network energy", "Energia sieci"),
    "metric.patchbay.in_network": ("%s (network)", "%s (sieć)"),
    "metric.patchbay.item_disks": ("Item disks (network)", "Dyski na przedmioty (sieć)"),
    "metric.patchbay.fluid_disks": ("Fluid disks (network)", "Dyski na płyny (sieć)"),
    "status.patchbay.no_disks": ("the network has no such disks", "w sieci nie ma takich dysków"),
    "status.patchbay.network_offline": ("the network is offline", "sieć nie działa"),
    "status.patchbay.script_no_data": ("the script returned no value", "skrypt nie podał wartości"),
    "jade.patchbay.rules": ("Active rules: %s / %s", "Działające reguły: %s / %s"),
    "jade.patchbay.linked": ("Cabinet: %s", "Szafa: %s"),
    "jade.patchbay.relay_on": ("Signal on", "Sygnał włączony"),
    "jade.patchbay.relay_off": ("Signal off", "Sygnał wyłączony"),
    "config.jade.plugin_patchbay": ("Patchbay", "Patchbay"),
    "config.jade.plugin_patchbay.cabinet": ("Control cabinet", "Szafa sterownicza"),
    "config.jade.plugin_patchbay.device": ("Probes, relays, monitors", "Sondy, przekaźniki, monitory"),
    "gui.patchbay.devices": ("Devices: %s / %s", "Urządzenia: %s / %s"),
    "gui.patchbay.no_devices": ("Link a probe and a relay with the linker first.",
                                "Najpierw podłącz łącznikiem sondę i przekaźnik."),
    "gui.patchbay.no_rules": ("No rules yet. Add the first one below.", "Nie ma jeszcze reguł. Dodaj pierwszą poniżej."),
    "gui.patchbay.add": ("Add rule", "Dodaj regułę"),
    "gui.patchbay.enabled": ("ON", "WŁ"),
    "gui.patchbay.disabled": ("OFF", "WYŁ"),
    "gui.patchbay.toggle.tooltip": ("Enable or disable the rule", "Włącz lub wyłącz regułę"),
    "gui.patchbay.delete.tooltip": ("Delete the rule", "Usuń regułę"),
    "gui.patchbay.up.tooltip": ("Higher rules win", "Wyższe reguły są ważniejsze"),
    "gui.patchbay.new_rule": ("New rule", "Nowa reguła"),
    "gui.patchbay.edit_rule": ("Edit rule", "Edycja reguły"),
    "gui.patchbay.when": ("WHEN", "GDY"),
    "gui.patchbay.is": ("IS", "JEST"),
    "gui.patchbay.then": ("THEN", "TO"),
    "gui.patchbay.stop": ("STOP AT", "STOP PRZY"),
    "gui.patchbay.less": ("below", "poniżej"),
    "gui.patchbay.greater": ("above", "powyżej"),
    "gui.patchbay.amount": ("amount", "ilość"),
    "gui.patchbay.turn_on": ("on", "włącz"),
    "gui.patchbay.turn_off": ("off", "wyłącz"),
    "gui.patchbay.choose_probe": ("Choose a probe", "Wybierz sondę"),
    "gui.patchbay.choose_metric": ("Choose a value", "Wybierz wartość"),
    "gui.patchbay.choose_relay": ("Choose a relay", "Wybierz przekaźnik"),
    "gui.patchbay.enter_threshold": ("Enter a threshold", "Wpisz próg"),
    "gui.patchbay.bad_stop.less": ("STOP cannot be below the threshold", "STOP nie może być niższy niż próg"),
    "gui.patchbay.bad_stop.greater": ("STOP cannot be above the threshold", "STOP nie może być wyższy niż próg"),
    "gui.patchbay.stop.hint": ("same", "tak samo"),
    "gui.patchbay.stop.tooltip": ("The rule keeps working until the value reaches this threshold, "
                                  "so the machine does not flicker on and off.",
                                  "Reguła działa, aż wartość dojdzie do tego progu, "
                                  "dzięki czemu maszyna nie włącza się i wyłącza bez przerwy."),
    "gui.patchbay.now": ("Now: %s", "Teraz: %s"),
    "gui.patchbay.save": ("Save", "Zapisz"),
    "gui.patchbay.search": ("Search...", "Szukaj..."),
    "gui.patchbay.nothing_found": ("Nothing found", "Nic nie znaleziono"),
    "gui.patchbay.no_probes": ("No probes linked", "Brak podłączonych sond"),
    "gui.patchbay.no_relays": ("No relays linked", "Brak podłączonych przekaźników"),
    "gui.patchbay.unknown_device": ("Unavailable device", "Niedostępne urządzenie"),
    "gui.patchbay.monitor.hint": ("With nothing chosen, the monitor shows values from the rules.",
                                  "Gdy nic nie wybierzesz, monitor pokazuje wartości z reguł."),
    "gui.patchbay.monitor.add": ("+ Add value", "+ Dodaj wartość"),
    "gui.patchbay.monitor.remove": ("Remove the value", "Usuń wartość"),
    "monitor.patchbay.not_linked": ("Not linked", "Niepodłączony"),
    "monitor.patchbay.empty": ("No values", "Brak wartości"),
    "monitor.patchbay.no_data": ("no data", "brak danych"),
    "monitor.patchbay.errors": ("Rule errors: %s", "Błędy reguł: %s"),
    "message.patchbay.monitor_not_linked": ("Link the monitor to a cabinet with the linker first",
                                            "Najpierw podłącz monitor do szafy łącznikiem"),
    "gui.patchbay.state.disabled": ("Disabled", "Wyłączona"),
    "gui.patchbay.state.idle": ("Waiting: now %s", "Czeka: teraz %s"),
    "gui.patchbay.state.active": ("Active: now %s", "Aktywna: teraz %s"),
    "gui.patchbay.state.overridden": ("Overridden by a higher rule: now %s", "Decyduje wyższa reguła: teraz %s"),
    "gui.patchbay.state.error": ("No data: %s", "Brak danych: %s"),
    "message.patchbay.cabinet_selected": ("Cabinet selected, now click devices",
                                          "Wybrano szafę, teraz klikaj urządzenia"),
    "message.patchbay.selection_cleared": ("Selection cleared", "Wyczyszczono wybór"),
    "message.patchbay.no_cabinet_selected": ("Select a control cabinet first", "Najpierw wybierz szafę sterowniczą"),
    "message.patchbay.other_dimension": ("The cabinet is in another dimension", "Szafa jest w innym wymiarze"),
    "message.patchbay.linked": ("Device linked", "Podłączono urządzenie"),
    "message.patchbay.unlinked": ("Device unlinked", "Odłączono urządzenie"),
    "message.patchbay.cabinet_full": ("The cabinet has no free slots", "Szafa nie ma wolnych miejsc"),
    "message.patchbay.out_of_range": ("Too far from the cabinet (max 64 blocks)",
                                      "Za daleko od szafy (maks. 64 bloki)"),
    "message.patchbay.cabinet_unavailable": ("The cabinet is gone or not loaded",
                                             "Szafy nie ma albo jej chunk nie jest załadowany"),
    "status.patchbay.not_loaded": ("chunk not loaded", "chunk niezaładowany"),
    "status.patchbay.probe_missing": ("probe missing or not linked", "brak sondy lub nie jest podłączona"),
    "status.patchbay.relay_missing": ("relay missing, not linked or not loaded",
                                      "brak przekaźnika, nie jest podłączony lub załadowany"),
    "status.patchbay.not_supported": ("the machine has no such data on this side",
                                      "maszyna nie udostępnia tych danych z tej strony"),
    "status.patchbay.unknown_metric": ("unknown value: %s", "nieznana wartość: %s"),
    "status.patchbay.no_capacity": ("no capacity, percent cannot be computed",
                                    "brak pojemności, nie da się policzyć procentów"),
    "status.patchbay.adapter_missing": ("missing adapter: %s", "brak adaptera: %s"),
    "status.patchbay.adapter_broken": ("adapter disabled after an error: %s", "adapter wyłączony po błędzie: %s"),
    "message.patchbay.not_a_device": ("This is not a Patchbay device", "To nie jest urządzenie Patchbay"),
}


def lang():
    for i, code in enumerate(("en_us", "pl_pl")):
        write_json(ASSETS / f"lang/{code}.json", {k: v[i] for k, v in LANG.items()})


# ---------- pusty szablon 7x5x7 dla testów w grze ----------

def test_template():
    def name(s):
        raw = s.encode()
        return struct.pack(">H", len(raw)) + raw

    def tag(kind, key, payload):
        return bytes([kind]) + name(key) + payload

    def ints(*values):
        return bytes([3]) + struct.pack(">i", len(values)) + b"".join(struct.pack(">i", v) for v in values)

    size = (7, 5, 7)
    blocks = [tag(9, "pos", ints(x, y, z)) + tag(3, "state", struct.pack(">i", 0)) + b"\0"
              for y in range(size[1]) for z in range(size[2]) for x in range(size[0])]
    root = (bytes([10]) + name("")
            + tag(3, "DataVersion", struct.pack(">i", 3955))
            + tag(9, "size", ints(*size))
            + tag(9, "palette", bytes([10]) + struct.pack(">i", 1) + tag(8, "Name", name("minecraft:air")) + b"\0")
            + tag(9, "blocks", bytes([10]) + struct.pack(">i", len(blocks)) + b"".join(blocks))
            + tag(9, "entities", bytes([10]) + struct.pack(">i", 0))
            + b"\0")
    path = DATA / "patchbay/structure/empty.nbt"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(gzip.compress(root, mtime=0))


if __name__ == "__main__":
    textures()
    models()
    data()
    lang()
    test_template()
