#!/usr/bin/env python3
"""Массовый импорт 3D-моделей из ресурспаков в ToolSkins 4.0 (3D: только stdlib; --mode 2d: нужен Pillow).

  python3 tools/import_skins.py --pack Pack.zip [--pack папка ...] [--only list.txt]
      [--per-category N] [--include REGEX] [--exclude REGEX] [--allow-flat] [--dry-run]

Ищет assets/*/models/item/**/*.json и assets/minecraft/optifine/cit/**/*.json.
Повторный запуск добавляет новые скины в конец, старые номера не меняются.
"""
import argparse, itertools, json, math, posixpath, re, sys, zipfile, zlib
from pathlib import Path

JAVA = "src/client/java/com/toolskins/client/skin/ImportedSkins.java"
ASSETS = "src/main/resources/assets/toolskins"
MANIFEST = "tools/imported_skins.json"

SKIP = re.compile(r"(blocking|pulling|_cast|in_hand|_gui|_icon|_inventory|shield|bow|arrow|throwing|_off$|_2d)")
CATEGORIES = [  # порядок важен: pickaxe раньше axe
    ("pickaxe", r"pickaxe|greatpick|warpick|_pick(_|$)|drill"),
    ("shovel", r"shovel|spade"),
    ("hoe", r"(^|_)hoe(_|$)|_hoe|scythe|sickle"),
    ("sword", r"sword|blade|katana|dagger|knife|sabre|saber|claymore|rapier|flamberge|slab|(^|_)sai(_|$)|"
              r"uchigatana|glaive|spear|halberd|partisan|polearm|lance|piercer"),
    ("axe", r"axe|cleaver|mace|hammer|bludgeon|maul|clobberer"),
]

class Pack:
    def __init__(self, path):
        self.path = Path(path)
        self.name = re.sub(r"[^a-z0-9]+", "", self.path.stem.lower())[:10] or "pack"
        if self.path.is_dir():
            self.zip = None
            self.files = {p.relative_to(self.path).as_posix() for p in self.path.rglob("*") if p.is_file()}
        else:
            self.zip = zipfile.ZipFile(self.path)
            self.files = {n for n in self.zip.namelist() if not n.endswith("/")}

    def read(self, name):
        return self.zip.read(name) if self.zip else (self.path / name).read_bytes()

    def json(self, name):
        try:
            text = self.read(name).decode("utf-8-sig", "replace")
            return json.loads(re.sub(r",(\s*[}\]])", r"\1", text), strict=False)
        except (ValueError, KeyError):
            return None

    def find(self, ref, base, kind, ext):
        """ref: 'ns:path', 'path' или './path'; base: папка модели (для OptiFine CIT)."""
        ns, _, path = ref.partition(":") if ":" in ref else ("minecraft", "", ref)
        if path.endswith(ext):
            path = path[:-len(ext)]
        tries = [f"assets/{ns}/{kind}/{path}{ext}"]
        if "optifine/cit" in base and ":" not in ref:
            tries.insert(0, posixpath.normpath(posixpath.join(base, path + ext)))
        return next((t for t in tries if t in self.files), None)

    def models(self):
        for name in sorted(self.files):
            if re.match(r"assets/[^/]+/models/item/.+\.json$", name) or \
               re.match(r"assets/minecraft/optifine/cit/.+\.json$", name):
                yield name

def category_of(name):
    return next((c for c, rx in CATEGORIES if re.search(rx, name)), None)

def resolve(pack, path):
    """Склеивает цепочку parent: textures, elements, display."""
    textures, elements, display, seen = {}, None, {}, set()
    while path and path not in seen:
        seen.add(path)
        model = pack.json(path)
        if not isinstance(model, dict):
            return None
        base = posixpath.dirname(path)
        for key, value in model.get("textures", {}).items():
            if isinstance(value, str):
                textures.setdefault(key, (value, base))
        if elements is None and "elements" in model:
            elements = model["elements"]
        for key, value in model.get("display", {}).items():
            display.setdefault(key, value)
        parent = model.get("parent")
        path = pack.find(parent, base, "models", ".json") if parent else None
    return textures, elements, display

def rotate(v, rot):
    """Как JOML rotationXYZ: сначала Z, потом Y, потом X."""
    x, y, z = v
    for axis, deg in (("z", rot[2]), ("y", rot[1]), ("x", rot[0])):
        c, s = math.cos(math.radians(deg)), math.sin(math.radians(deg))
        if axis == "z":
            x, y = x * c - y * s, x * s + y * c
        elif axis == "y":
            x, z = x * c + z * s, -x * s + z * c
        else:
            y, z = y * c - z * s, y * s + z * c
    return x, y, z

def gui_transform(elements, display):
    """Подгоняет 3D-модель под слот инвентаря 16x16."""
    points = [[(e["to"][i] if pick[i] else e["from"][i]) - 8 for i in range(3)]
              for e in elements for pick in itertools.product((0, 1), repeat=3)]

    def bounds(rot):
        r = [rotate(p, rot) for p in points]
        return [min(p[i] for p in r) for i in range(3)], [max(p[i] for p in r) for i in range(3)]

    rot = display.get("gui", {}).get("rotation")
    if rot is None:
        rot = max(([0, 0, 0], [0, -90, 0]), key=lambda q: bounds(q)[1][0] - bounds(q)[0][0])
    low, high = bounds(rot)
    scale = min(4.0, 15.5 / max(high[0] - low[0], high[1] - low[1], 0.01))
    shift = [max(-80.0, min(80.0, -scale * (low[i] + high[i]) / 2)) for i in range(2)] + [0]
    return {"rotation": rot, "translation": [round(s, 3) for s in shift], "scale": [round(scale, 4)] * 3}

def anims(name, category):
    has = lambda rx: re.search(rx, name) is not None
    heavy = has(r"great|hammer|mace|maul|bludgeon|clobber|cleaver|slab|heavy|anvil")
    if category == "sword":
        attack = ("THRUST" if has(r"rapier|spear|lance|halberd|partisan|polearm|pierc|sai") else
                  "HEAVY_SLAM" if heavy else
                  "DOUBLE_SLASH" if has(r"katana|sabre|saber|dagger|knife|uchigatana|short") else
                  "SPIN_360" if has(r"moon|solstice|zenith|vesper|calamity|cyclone|wind") else "UPPERCUT")
    elif category == "axe":
        attack = "HEAVY_SLAM" if heavy or has(r"battle") else "UPPERCUT"
    elif category == "hoe":
        attack = "SPIN_360" if has(r"great|reaper|soul") else "DOUBLE_SLASH"
    else:
        attack = "THRUST" if category == "shovel" else "DEFAULT"

    if has(r"drill|jackhammer|bur"):
        mine = "JACKHAMMER"
    elif has(r"laser|plasma|energy|light|beam"):
        mine = "LASER_CUT"
    elif has(r"(^|_)saw|chainsaw"):
        mine = "CHAINSAW_SAW"
    elif category == "pickaxe" or (category == "axe" and heavy):
        mine = "HEAVY_PICK"
    else:
        mine = "DEFAULT"

    inspect = ("REV_UP" if mine in ("JACKHAMMER", "CHAINSAW_SAW") else
               "TWIRL" if category == "sword" else
               "FLIP_BALANCE" if category == "shovel" or (category == "hoe" and not has("scythe")) else
               "CHECK_EDGE")
    glint = ("FROST_SHIMMER" if has(r"frost|ice|winter|snow|crystal") else
             "FIRE_EMBER" if has(r"fire|flame|lava|crimson|blood|demon|inferno|netherite") else
             "RAINBOW_FLOW" if has(r"prism|rainbow|zenith|solstice") else
             "PULSE" if has(r"rune|runic|soul|void|amethyst|ender|arcane|moon|sculk") else "AUTO")
    return attack, mine, inspect, glint

def rarity(name):
    for level, rx in (("MYTHIC", r"demon|dragon|zenith|calamity|infinity|divine|mythic|netherite|solstice"),
                      ("LEGENDARY", r"great|ancient|heaven|phantom|vengeance|revenant|moon|soul|valhakyra"),
                      ("EPIC", r"diamond|emerald|amethyst|crystal|runic|gloom|azure|crimson|ender"),
                      ("COMMON", r"wood|stone|iron|copper")):
        if re.search(rx, name):
            return level
    return ("COMMON", "RARE", "RARE", "EPIC")[zlib.crc32(name.encode()) % 4]

def aura(mode):
    return {"type": "toolskins:aura", "mode": mode.lower()}

def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, separators=(",", ":")), "utf-8")

def convert(pack, path, skin_id, mode, root, allow_flat, dry):
    """Переносит модель и текстуры. Возвращает текст причины пропуска или None."""
    merged = resolve(pack, path)
    if merged is None:
        return "битый JSON"
    textures, elements, display = merged
    if not elements and not (allow_flat and "layer0" in textures):
        return "нет 3D-элементов"
    files, out_textures = [], {}
    for key, (ref, base) in textures.items():
        if ref.startswith("#"):
            out_textures[key] = ref
            continue
        source = pack.find(ref, base, "textures", ".png")
        if source is None:
            if key == "particle":
                continue
            return f"нет текстуры {ref}"
        stem = re.sub(r"[^a-z0-9_.-]", "_", posixpath.basename(source)[:-4].lower())
        target = f"item/imported/{skin_id}/{stem}_{zlib.crc32(source.encode()):08x}"
        files.append((source, target))
        out_textures[key] = "toolskins:" + target
    if dry:
        return None
    assets = root / ASSETS
    for source, target in files:
        out = assets / "textures" / (target + ".png")
        out.parent.mkdir(parents=True, exist_ok=True)
        out.write_bytes(pack.read(source))
        if source + ".mcmeta" in pack.files:
            Path(str(out) + ".mcmeta").write_bytes(pack.read(source + ".mcmeta"))
    model = {"textures": out_textures, "display": dict(display)}
    tints = [aura(mode)]
    if elements:
        for element in elements:
            for face in element.get("faces", {}).values():
                face["tintindex"] = 0
        model["elements"] = elements
        model["display"]["gui"] = gui_transform(elements, display)
        for hand, side in (("firstperson_righthand", 1), ("thirdperson_righthand", 1)):
            model["display"].setdefault(hand, {"rotation": [0, -90 * side, 25], "scale": [0.7, 0.7, 0.7]})
    else:
        model["parent"] = "minecraft:item/handheld"
        layers = sum(1 for k in out_textures if re.match(r"layer\d+$", k))
        tints = [aura(mode)] * layers
    write(assets / "models/item" / f"{skin_id}.json", model)
    write(assets / "items" / f"{skin_id}.json",
          {"model": {"type": "minecraft:model", "model": f"toolskins:item/{skin_id}", "tints": tints}})
    return None

def write_registry(root, skins):
    rows = "".join('\t\t\t"{category}|{id}|{rarity}|{attack}|{mine}|{inspect}|{glint}",\n'.format(**s) for s in skins)
    java = ("package com.toolskins.client.skin;\n\n"
            "/** СГЕНЕРИРОВАНО tools/import_skins.py, не редактировать вручную. */\n"
            "final class ImportedSkins {\n"
            "\t// category|id|rarity|attack|mine|inspect|glint\n"
            "\tstatic final String[] ROWS = {\n" + rows + "\t};\n\n"
            "\tprivate ImportedSkins() {\n\t}\n}\n")
    out = root / JAVA
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(java, "utf-8")
    for lang in ("ru_ru", "en_us"):
        file = root / ASSETS / "lang" / f"{lang}.json"
        data = json.loads(file.read_text("utf-8")) if file.exists() else {}
        for s in skins:
            data.setdefault("skin.toolskins." + s["id"], s["name"])
        file.parent.mkdir(parents=True, exist_ok=True)
        file.write_text(json.dumps(data, ensure_ascii=False, indent=1), "utf-8")

DISPLAY_2D = {k: {"rotation": r, "translation": t, "scale": [c] * 3} for k, r, t, c in (
    ("thirdperson_righthand", [0, -90, 55], [0, 4, 0.5], 0.85), ("thirdperson_lefthand", [0, 90, -55], [0, 4, 0.5], 0.85),
    ("firstperson_righthand", [0, -90, 25], [1.13, 3.2, 1.13], 0.68), ("firstperson_lefthand", [0, 90, -25], [1.13, 3.2, 1.13], 0.68),
    ("ground", [0, 0, 0], [0, 2, 0], 0.5), ("head", [0, 180, 0], [0, 13, 7], 1), ("fixed", [0, 180, 0], [0, 0, 0], 1))}

def elements_2d(img):
    """Объём толщиной 1 пиксель по непрозрачным пикселям (нужен для превью в меню)."""
    n = img.width
    u = 16 / n
    out = []
    for y in range(n):
        x = 0
        while x < n:
            if img.getpixel((x, y))[3] < 128:
                x += 1
                continue
            a = x
            while x < n and img.getpixel((x, y))[3] >= 128:
                x += 1
            face = lambda x1, x2: {"uv": [x1 * u, y * u, x2 * u, (y + 1) * u], "texture": "#layer0", "tintindex": 0}
            row = face(a, x)
            out.append({"from": [a * u, 16 - (y + 1) * u, 7.5], "to": [x * u, 16 - y * u, 8.5], "faces": {
                "south": row, "north": face(x, a), "up": row, "down": row,
                "west": face(a, a + 1), "east": face(x - 1, x)}})
    return out

def add_2d(root, skin_id, img):
    assets = root / ASSETS
    tex = assets / "textures/item" / f"{skin_id}.png"
    tex.parent.mkdir(parents=True, exist_ok=True)
    img.save(tex)
    ref = f"toolskins:item/{skin_id}"
    write(assets / "models/item" / f"{skin_id}.json", {
        "parent": "minecraft:item/handheld", "gui_light": "front",
        "textures": {"layer0": ref, "particle": ref}, "display": DISPLAY_2D, "elements": elements_2d(img)})
    write(assets / "items" / f"{skin_id}.json",
          {"model": {"type": "minecraft:model", "model": ref, "tints": [aura("auto")]}})

def import_2d(pack, root, known, dry):
    import io
    from PIL import Image  # pip install pillow
    added = []
    for name in sorted(pack.files):
        match = re.match(r"assets/[^/]+/textures/item/(.+)\.png$", name)
        if not match:
            continue
        stem = re.sub(r"[^a-z0-9_]", "_", match.group(1).lower())
        category = category_of(stem)
        skin_id = f"x_2d_{pack.name}_{stem}"
        if not category or SKIP.search(stem) or skin_id in known:
            continue
        img = Image.open(io.BytesIO(pack.read(name))).convert("RGBA")
        if img.width != img.height or img.width not in (16, 32):
            print(f"  пропуск (нужно 16x16 или 32x32): {name}")
            continue
        if not dry:
            add_2d(root, skin_id, img)
        attack, mine, inspect, glint = anims(stem, category)
        known.add(skin_id)
        added.append(dict(id=skin_id, category=category, rarity=rarity(stem), attack=attack, mine=mine,
                          inspect=inspect, glint="AUTO", name=stem.replace("_", " ").title()))
    return added

def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--pack", action="append", default=[], help="zip или папка ресурспака")
    ap.add_argument("--project", default=str(Path(__file__).resolve().parent.parent))
    ap.add_argument("--only", help="файл: по одному имени модели на строку, можно имя=категория")
    ap.add_argument("--include")
    ap.add_argument("--exclude")
    ap.add_argument("--per-category", type=int, default=0, help="максимум новых на категорию из каждого пака")
    ap.add_argument("--allow-flat", action="store_true", help="брать и плоские (2D) модели")
    ap.add_argument("--dry-run", action="store_true")
    ap.add_argument("--mode", choices=("3d", "2d"), default="3d", help="2d: PNG из textures/item (нужен Pillow)")
    args = ap.parse_args()
    root = Path(args.project)
    manifest = root / MANIFEST
    skins = json.loads(manifest.read_text("utf-8")) if manifest.exists() else []
    known = {s["id"] for s in skins}
    only = {}
    if args.only:
        for line in Path(args.only).read_text("utf-8").splitlines():
            line = line.split("#")[0].strip()
            if line:
                name, _, cat = line.partition("=")
                only[name.strip()] = cat.strip()
    added, skipped = [], {}
    for pack in map(Pack, args.pack):
        if args.mode == "2d":
            added += import_2d(pack, root, known, args.dry_run)
            continue
        counts = {}
        for path in pack.models():
            stem = posixpath.basename(path)[:-5]
            ns = path.split("/")[1]
            name = re.sub(r"[^a-z0-9_]", "_", stem.lower())
            full = f"{ns}:{name}"
            forced = only.get(full, only.get(name))
            if only and forced is None:
                continue
            if args.include and not re.search(args.include, full):
                continue
            if (args.exclude and re.search(args.exclude, full)) or (not only and SKIP.search(name)):
                continue
            category = forced or category_of(name)
            if category not in dict(CATEGORIES):
                continue
            skin_id = f"x_{pack.name}_{name}" if ns == "minecraft" else f"x_{pack.name}_{ns}_{name}"
            if skin_id in known or (args.per_category and counts.get(category, 0) >= args.per_category):
                continue
            attack, mine, inspect, glint = anims(name, category)
            reason = convert(pack, path, skin_id, glint, root, args.allow_flat, args.dry_run)
            if reason:
                skipped[full] = reason
                continue
            known.add(skin_id)
            counts[category] = counts.get(category, 0) + 1
            added.append(dict(id=skin_id, category=category, rarity=rarity(name), attack=attack, mine=mine,
                              inspect=inspect, glint=glint, name=name.replace("_", " ").title()))
    for s in added:
        print(f"+ {s['category']:8} {s['id']:45} {s['attack']:12} {s['mine']:12} {s['inspect']:12} {s['glint']}")
    if not args.dry_run:
        skins += added
        write(manifest, skins)
        write_registry(root, skins)
    print(f"Добавлено: {len(added)}, пропущено: {len(skipped)}, всего импортированных: {len(skins)}")
    for name, reason in list(skipped.items())[:15]:
        print(f"  - {name}: {reason}")

if __name__ == "__main__":
    sys.exit(main())
