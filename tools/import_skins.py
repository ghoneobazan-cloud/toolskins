#!/usr/bin/env python3
"""Переносит выбранные модели из распакованных ресурспаков в namespace toolskins
и генерирует SkinCatalog.java и языки. Нужен только если захотите поменять набор скинов.

    python3 tools/import_skins.py <папка, где лежат распакованные паки>   (нужен Pillow)
"""
import json, math, os, re, shutil, sys
from pathlib import Path
from PIL import Image

PACKS = {"A": "ArcaneForge_1_2", "T": "TooManyRenamesV18_10", "V": "Anvil_Tools_v2_0_1"}
PROJECT = Path(__file__).resolve().parent.parent
ASSETS = PROJECT / "src/main/resources/assets/toolskins"
CATALOG = PROJECT / "src/client/java/com/toolskins/client/skin/SkinCatalog.java"
CATEGORIES = ["pickaxe", "sword", "axe", "shovel", "hoe"]

# (пак, модель в руке, название RU, название EN, стиль взмаха, частица)
P, S, X, H, O = [], [], [], [], []


def add(target, pack, ref, ru, en, style, particle):
    target.append((pack, ref, ru, en, style, particle))


def t(folder, name):
    return f"item/{folder}/{name}"


NP, NS, NA, NSH, NH = ("netherite_pickaxe", "netherite_sword", "netherite_axe",
                       "netherite_shovel", "netherite_hoe")
# --- Кирки ---
for name, ru, en, style, fx in [
    ("drill", "Бур", "Drill", "DRILL", "CRIT"),
    ("ellegaard_drill", "Алый бур", "Crimson Drill", "DRILL", "FLAME"),
    ("magnus_drill", "Изумрудный бур", "Emerald Drill", "DRILL", "HAPPY_VILLAGER"),
    ("technodrill", "Царский бур", "Royal Drill", "DRILL", "ELECTRIC_SPARK"),
    ("droid_pickaxe", "Дроид", "Droid", "SLASH", "DAMAGE_INDICATOR"),
    ("robot_pickaxe", "Робот", "Robot", "THRUST", "SCRAPE"),
    ("norroen_hammer", "Рунный молот", "Rune Hammer", "SLAM", "ENCHANT"),
    ("hammer", "Кузнец", "Smith", "SHAKE", "LAVA"),
    ("toothpick", "Жало", "Stinger", "THRUST", "CRIT"),
    ("duck_before_christmas", "Праздничный", "Festive", "CHOP", "FIREWORK"),
    ("pickaxe_of_infinity", "Бесконечность", "Infinity", "WHIRL", "END_ROD"),
    ("redstone_riot_pickaxe", "Редстоун", "Redstone", "SHAKE", "ELECTRIC_SPARK"),
]:
    add(P, "T", t(NP, name), ru, en, style, fx)
for name, ru, en, style, fx in [
    ("amethyst_adventure", "Аметист", "Amethyst", "CHOP", "WITCH"),
    ("ban_hammer", "Бан-молот", "Ban Hammer", "SLAM", "TOTEM_OF_UNDYING"),
    ("bonehead_hammer", "Костяной", "Bonehead", "SHAKE", "SMOKE"),
    ("dev_hammer", "Инженер", "Engineer", "UPPERCUT", "WAX_OFF"),
    ("hammer_of_gravity", "Гравитация", "Gravity", "SLAM", "REVERSE_PORTAL"),
    ("ninja_hammer", "Ниндзя", "Ninja", "SPIN", "CRIT"),
    ("pwnhammer", "Паладин", "Paladin", "CHOP", "GLOW"),
    ("spooky_gourdian_hammer", "Тыква", "Pumpkin", "SWEEP", "SOUL_FIRE_FLAME"),
    ("magical_mallet", "Чародей", "Sorcerer", "WHIRL", "ENCHANT"),
    ("mechanical_bone_cudgel", "Механизм", "Machine", "SHAKE", "SCRAPE"),
    ("stormlander", "Грозовой", "Storm", "SLAM", "ELECTRIC_SPARK"),
    ("smash_hammer", "Наковальня", "Anvil", "SLAM", "LAVA"),
    ("the_breaker", "Крушитель", "Breaker", "UPPERCUT", "PORTAL"),
]:
    add(P, "T", t("mace", name), ru, en, style, fx)

# --- Мечи ---
for name, ru, en, style, fx in [
    ("dimension_rift_greatsword", "Разлом", "Rift", "SWEEP", "PORTAL"),
    ("void_weaver_katana", "Катана Бездны", "Void Katana", "SLASH", "REVERSE_PORTAL"),
    ("dragon_breath_glaive", "Глефа дракона", "Dragon Glaive", "THRUST", "WITCH"),
    ("warden_dagger", "Кинжал Хранителя", "Warden Dagger", "THRUST", "SCULK_SOUL"),
]:
    add(S, "A", t("custom_items", name), ru, en, style, fx)
for name, ru, en, style, fx in [
    ("caliburn", "Калибурн", "Caliburn", "UPPERCUT", "END_ROD"),
    ("cyklopps_sword", "Пламя", "Blaze", "SLASH", "FLAME"),
    ("heartstealer", "Сердцеед", "Heartstealer", "THRUST", "HEART"),
    ("mechanical_breaker_sword", "Механик", "Mechanic", "SHAKE", "SCRAPE"),
    ("obsidian_claymore", "Клеймор", "Claymore", "SLAM", "PORTAL"),
    ("void_sword", "Пустота", "Void", "SPIN", "REVERSE_PORTAL"),
    ("shieldbreaker_sword", "Щитолом", "Shieldbreaker", "CHOP", "ENCHANTED_HIT"),
    ("joyeuse", "Жуайёз", "Joyeuse", "SWEEP", "WAX_ON"),
    ("ninja_blade", "Клинок ниндзя", "Ninja Blade", "SLASH", "CRIT"),
    ("reveal_blade", "Откровение", "Revelation", "WHIRL", "GLOW"),
    ("nameless_blade", "Безымянный", "Nameless", "SWEEP", "COMPOSTER"),
    ("necromancer_blade", "Некромант", "Necromancer", "SHAKE", "SOUL"),
    ("ender_dragon_blade", "Дракон Энда", "Ender Dragon", "UPPERCUT", "PORTAL"),
    ("small_rapier", "Рапира", "Rapier", "THRUST", "CRIT"),
    ("grass_katana", "Травяная катана", "Grass Katana", "SLASH", "CHERRY_LEAVES"),
    ("dolunay_kilici", "Килич", "Kilij", "SPIN", "SMALL_FLAME"),
    ("razor_blade", "Бритва", "Razor", "DRILL", "SCRAPE"),
    ("corrupted_blade", "Порча", "Corruption", "SHAKE", "WITCH"),
    ("the_red_rascal", "Алый сорванец", "Red Rascal", "CHOP", "DAMAGE_INDICATOR"),
    ("beam_sword", "Луч", "Beam", "WHIRL", "ELECTRIC_SPARK"),
    ("sparkler", "Бенгальский", "Sparkler", "SPIN", "FIREWORK"),
]:
    add(S, "T", t(NS, name), ru, en, style, fx)

# --- Топоры ---
add(X, "A", t("custom_items", "warden_mace"), "Молот Хранителя", "Warden Mace", "SLAM", "SCULK_SOUL")
for folder, name, ru, en, style, fx in [
    ("mace", "beenest_hamaxe", "Пасечник", "Beekeeper", "CHOP", "FALLING_HONEY"),
    ("mace", "haemorrhaxe", "Кровавый", "Blood", "SHAKE", "DAMAGE_INDICATOR"),
    ("mace", "hit_of_the_cauldron", "Котёл", "Cauldron", "SLAM", "WITCH"),
    ("mace", "lava_warrior_hamaxe", "Лавовый воин", "Lava Warrior", "CHOP", "LAVA"),
    ("mace", "slapperaxe", "Слизень", "Slime", "UPPERCUT", "COMPOSTER"),
    ("mace", "space_hamaxe", "Космос", "Space", "WHIRL", "END_ROD"),
    ("mace", "tropical_slapperaxe", "Тропик", "Tropical", "SWEEP", "NAUTILUS"),
    ("mace", "vortex_hamaxe", "Вихрь", "Vortex", "SPIN", "PORTAL"),
    ("mace", "ancient_mace", "Древний", "Ancient", "SLAM", "SMOKE"),
    (NA, "axe_of_peace", "Мир", "Peace", "SWEEP", "HEART"),
    (NA, "chainsaw", "Бензопила", "Chainsaw", "SHAKE", "SMOKE"),
    (NA, "shady_chainsaw", "Адская пила", "Hell Saw", "SHAKE", "FLAME"),
    (NA, "crucible", "Горнило", "Crucible", "SLASH", "SMALL_FLAME"),
    (NA, "droid_axe", "Дроид", "Droid", "SLASH", "DAMAGE_INDICATOR"),
    (NA, "robot_axe", "Робот", "Robot", "THRUST", "SCRAPE"),
    (NA, "axe_of_infinity", "Бесконечность", "Infinity", "WHIRL", "END_ROD"),
    (NA, "redstone_riot_axe", "Редстоун", "Redstone", "UPPERCUT", "ELECTRIC_SPARK"),
    (NA, "rock_guitar", "Рок-гитара", "Rock Guitar", "SPIN", "NOTE"),
    (NA, "brite_guitar", "Неон-гитара", "Neon Guitar", "WHIRL", "NOTE"),
    (NA, "idol_guitar", "Гитара айдола", "Idol Guitar", "SWEEP", "NOTE"),
    (NA, "ax_bass", "Бас-секира", "Bass Axe", "CHOP", "NOTE"),
    (NA, "morning_star", "Утренняя звезда", "Morning Star", "SPIN", "ENCHANTED_HIT"),
    (NA, "sun_grace", "Милость солнца", "Sun's Grace", "UPPERCUT", "WAX_ON"),
    (NA, "shieldbreaker_axe", "Щитолом", "Shieldbreaker", "SLAM", "SNOWFLAKE"),
]:
    add(X, "T", t(folder, name), ru, en, style, fx)

# --- Лопаты: 11 объёмных + 14 плоских ---
add(H, "A", t("custom_items", "warden_spear"), "Копьё Хранителя", "Warden Spear", "THRUST", "SCULK_SOUL")
for folder, name, ru, en, style, fx in [
    ("mace", "market_gardener", "Сапёрная", "Trench", "CHOP", "CRIT"),
    (NSH, "droid_shovel", "Дроид", "Droid", "SLASH", "DAMAGE_INDICATOR"),
    (NSH, "robot_shovel", "Робот", "Robot", "THRUST", "SCRAPE"),
    (NSH, "redstone_riot_shovel", "Редстоун", "Redstone", "SHAKE", "ELECTRIC_SPARK"),
    (NSH, "shovel_of_infinity", "Бесконечность", "Infinity", "WHIRL", "END_ROD"),
    ("mace", "frying_pan", "Сковорода", "Frying Pan", "SLAM", "SMOKE"),
    ("mace", "the_first_frying_pan", "Золотая сковорода", "Golden Pan", "UPPERCUT", "WAX_ON"),
    ("mace", "magic_brush", "Волшебная кисть", "Magic Brush", "SWEEP", "ENCHANT"),
    ("mace", "swatter", "Мухобойка", "Swatter", "SLASH", "HAPPY_VILLAGER"),
    ("trident", "liftfork", "Вилы", "Pitchfork", "THRUST", "COMPOSTER"),
]:
    add(H, "T", t(folder, name), ru, en, style, fx)
for name, ru, en, style, fx in [
    ("amethyst", "Аметист", "Amethyst", "CHOP", "WITCH"),
    ("shovel_of_honor", "Почёт", "Honor", "UPPERCUT", "GLOW"),
    ("blaze", "Ифрит", "Ifrit", "SPIN", "FLAME"),
    ("bone", "Кость", "Bone", "SHAKE", "SOUL"),
    ("ender", "Эндер", "Ender", "WHIRL", "PORTAL"),
    ("glass", "Стекло", "Glass", "SWEEP", "WAX_OFF"),
    ("heavy_core", "Тяжёлое ядро", "Heavy Core", "SLAM", "SMOKE"),
    ("honey", "Мёд", "Honey", "CHOP", "FALLING_HONEY"),
    ("ice", "Лёд", "Ice", "SLASH", "SNOWFLAKE"),
    ("sculk", "Скалк", "Sculk", "SHAKE", "SCULK_SOUL"),
    ("ruby", "Рубин", "Ruby", "UPPERCUT", "DAMAGE_INDICATOR"),
    ("blossom", "Цветение", "Blossom", "SWEEP", "CHERRY_LEAVES"),
    ("emerald", "Изумруд", "Emerald", "CHOP", "HAPPY_VILLAGER"),
    ("overgrown", "Заросли", "Overgrown", "DRILL", "COMPOSTER"),
]:
    full = name if name.startswith("shovel") else name + "_shovel"
    add(H, "V", t("shovels", full), ru, en, style, fx)

# --- Мотыги: 6 объёмных + 19 плоских ---
add(O, "A", t("custom_items", "warden_scythe"), "Коса Хранителя", "Warden Scythe", "SWEEP", "SCULK_SOUL")
for folder, name, ru, en, style, fx in [
    (NH, "hoe_of_infinity", "Бесконечность", "Infinity", "WHIRL", "END_ROD"),
    (NH, "redstone_riot_hoe", "Редстоун", "Redstone", "SHAKE", "ELECTRIC_SPARK"),
    ("mace", "ender_dragon_mace", "Коготь дракона", "Dragon Claw", "SLASH", "WITCH"),
    ("mace", "lip_stick", "Цветок", "Flower", "SWEEP", "CHERRY_LEAVES"),
    ("trident", "spore_javelin", "Споровое копьё", "Spore Spear", "THRUST", "COMPOSTER"),
    (NH, "golden_scythe_of_quakes", "Коса землетрясений", "Quake Scythe", "SLAM", "WAX_ON"),
    (NH, "frost_scythe", "Ледяная коса", "Frost Scythe", "SWEEP", "SNOWFLAKE"),
]:
    add(O, "T", t(folder, name), ru, en, style, fx)
for name, ru, en, style, fx in [
    ("amethyst", "Аметист", "Amethyst", "CHOP", "WITCH"),
    ("hoe_of_honor", "Почёт", "Honor", "UPPERCUT", "GLOW"),
    ("blaze", "Ифрит", "Ifrit", "SPIN", "FLAME"),
    ("bone", "Кость", "Bone", "SHAKE", "SOUL"),
    ("banana", "Банан", "Banana", "WHIRL", "NOTE"),
    ("ender", "Эндер", "Ender", "WHIRL", "PORTAL"),
    ("glass", "Стекло", "Glass", "SWEEP", "WAX_OFF"),
    ("heavy_core", "Тяжёлое ядро", "Heavy Core", "SLAM", "SMOKE"),
    ("honey", "Мёд", "Honey", "CHOP", "FALLING_HONEY"),
    ("ice", "Лёд", "Ice", "SLASH", "SNOWFLAKE"),
    ("minty", "Мята", "Mint", "THRUST", "NAUTILUS"),
    ("overgrown", "Заросли", "Overgrown", "DRILL", "HAPPY_VILLAGER"),
    ("ruby", "Рубин", "Ruby", "UPPERCUT", "DAMAGE_INDICATOR"),
    ("sculk", "Скалк", "Sculk", "SHAKE", "SCULK_SOUL"),
    ("skull", "Череп", "Skull", "SPIN", "SOUL_FIRE_FLAME"),
    ("blossom", "Цветение", "Blossom", "SWEEP", "CHERRY_LEAVES"),
    ("emerald", "Изумруд", "Emerald", "CHOP", "HAPPY_VILLAGER"),
]:
    full = name if name.startswith("hoe") else name + "_hoe"
    add(O, "V", t("hoes", full), ru, en, style, fx)

SKINS = {"pickaxe": P, "sword": S, "axe": X, "shovel": H, "hoe": O}
STYLES = {"CHOP": ("Рубка", "Chop"), "SLASH": ("Разрез", "Slash"), "THRUST": ("Выпад", "Thrust"),
          "SPIN": ("Сальто", "Flip"), "WHIRL": ("Вихрь", "Whirl"), "SHAKE": ("Тряска", "Shake"),
          "UPPERCUT": ("Апперкот", "Uppercut"), "DRILL": ("Бурение", "Drill"),
          "SWEEP": ("Плавный замах", "Sweep"), "SLAM": ("Обрушение", "Slam")}
STRENGTHS = [1.0, 0.75, 1.3, 0.6, 1.5, 0.9, 1.15]
CONTEXTS = ["thirdperson_righthand", "thirdperson_lefthand", "firstperson_righthand",
            "firstperson_lefthand", "gui", "ground", "fixed", "head", "on_shelf"]


# ---------------------------------------------------------------- чтение паков
def load(path):
    try:
        text = path.read_text(encoding="utf-8-sig")
    except OSError:
        return None
    try:
        return json.loads(text, strict=False)
    except ValueError:
        return json.loads(re.sub(r",(\s*[}\]])", r"\1", text), strict=False)


def bare(value):
    return value[10:] if value.startswith("minecraft:") else value


def asset(pack, ref, kind, ext):
    ns, path = ref.split(":", 1) if ":" in ref else ("minecraft", ref)
    return pack / "assets" / ns / kind / (path + ext)


def flatten(pack, ref):
    """Собирает модель вместе со всеми родителями из пака в один словарь."""
    out = {"elements": None, "textures": {}, "display": {}, "parent": None, "gui_light": None}
    seen = set()
    while ref and ref not in seen:
        data = load(asset(pack, ref, "models", ".json"))
        if data is None:
            break
        seen.add(ref)
        if out["elements"] is None and data.get("elements"):
            out["elements"] = data["elements"]
        for section in ("textures", "display"):
            for key, value in data.get(section, {}).items():
                out[section].setdefault(key, value)
        out["gui_light"] = out["gui_light"] or data.get("gui_light")
        ref = data.get("parent")
    out["parent"] = ref
    if not seen:
        raise SystemExit(f"нет модели {ref} в {pack.name}")
    return out


def evaluate(node, context):
    """Какие модели покажет item definition в данном контексте (без зажатых клавиш)."""
    if not isinstance(node, dict):
        return []
    kind = bare(node.get("type", ""))
    if kind == "model":
        return [node["model"]]
    if kind == "composite":
        return [m for child in node.get("models", []) for m in evaluate(child, context)]
    if kind == "condition":
        return evaluate(node.get("on_false"), context)
    if kind == "select" and bare(node.get("property", "")) == "display_context":
        for case in node.get("cases", []):
            when = case["when"] if isinstance(case["when"], list) else [case["when"]]
            if context in when:
                return evaluate(case["model"], context)
    if kind in ("select", "range_dispatch"):
        if node.get("fallback"):
            return evaluate(node["fallback"], context)
        options = node.get("cases") or node.get("entries") or []
        return evaluate(options[0]["model"], context) if options else []
    return []


def rename_cases(node, out):
    if isinstance(node, dict):
        if bare(node.get("type", "")) == "select" and bare(node.get("component", "")) == "custom_name":
            out.extend(case["model"] for case in node.get("cases", []))
        for value in node.values():
            rename_cases(value, out)
    elif isinstance(node, list):
        for value in node:
            rename_cases(value, out)


def contexts_for(pack, ref, cache):
    if pack not in cache:
        cases = []
        for path in sorted((pack / "assets/minecraft/items").glob("*.json")):
            rename_cases(load(path), cases)
        cache[pack] = cases
    for node in cache[pack]:
        if [bare(m) for m in evaluate(node, "firstperson_righthand")] == [ref]:
            found = {c: evaluate(node, c) for c in CONTEXTS}
            if all(asset(pack, m, "models", ".json").exists() for ms in found.values() for m in ms):
                return {c: [bare(m) for m in ms] or [ref] for c, ms in found.items()}
    return {c: [ref] for c in CONTEXTS}


# ---------------------------------------------------------------- конвертация
def resolve_texture(textures, key):
    seen = set()
    while isinstance(key, str) and key.startswith("#") and key not in seen:
        seen.add(key)
        key = textures.get(key[1:])
    if isinstance(key, dict):
        key = key.get("sprite")
    return key


def copy_texture(pack_key, pack, ref, done):
    """Копирует PNG в textures/item/... (атлас items). Анимация -> первый кадр."""
    ref = bare(ref)
    if (pack_key, ref) not in done:
        source = asset(pack, ref, "textures", ".png")
        relative = re.sub(r"[^a-z0-9/._-]", "_", ref.replace(":", "/").removeprefix("item/").lower())
        target = f"item/{pack_key.lower()}/{relative}"
        image = Image.open(source).convert("RGBA")
        meta = load(source.with_name(source.name + ".mcmeta")) if source.with_name(source.name + ".mcmeta").exists() else None
        animation = (meta or {}).get("animation")
        if animation is not None:
            width, height = animation.get("width"), animation.get("height")
            if not width and not height:
                width = height = min(image.size)
            width, height = width or image.width, height or image.height
            frames = animation.get("frames") or [0]
            first = frames[0] if isinstance(frames[0], int) else frames[0]["index"]
            columns = image.width // width
            x, y = first % columns * width, first // columns * height
            image = image.crop((x, y, x + width, y + height))
        path = ASSETS / f"textures/{target}.png"
        path.parent.mkdir(parents=True, exist_ok=True)
        image.save(path, optimize=True)
        done[(pack_key, ref)] = "toolskins:" + target
    return done[(pack_key, ref)]


def rotation_matrix(axis, degrees):
    c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
    return {"x": ((1, 0, 0), (0, c, -s), (0, s, c)), "y": ((c, 0, s), (0, 1, 0), (-s, 0, c)),
            "z": ((c, -s, 0), (s, c, 0), (0, 0, 1))}[axis]


def apply(matrix, v):
    return [sum(matrix[i][j] * v[j] for j in range(3)) for i in range(3)]


def fit_gui(model):
    """Подгоняет display.gui, чтобы 3D-модель не обрезалась слотом 16x16."""
    gui = dict(model["display"].get("gui", {}))
    scale = [min(4, v) for v in gui.get("scale", [1, 1, 1])]
    shift = [max(-80, min(80, v)) for v in gui.get("translation", [0, 0, 0])]
    rotation = gui.get("rotation", [0, 0, 0])
    xs, ys = [], []
    for element in model["elements"]:
        low, high, turn = element["from"], element["to"], element.get("rotation")
        for corner in range(8):
            point = [high[i] if corner >> i & 1 else low[i] for i in range(3)]
            if turn and "axis" in turn:
                origin = turn.get("origin", [8, 8, 8])
                local = [point[i] - origin[i] for i in range(3)]
                if turn.get("rescale"):
                    factor = 1 / math.cos(math.radians(turn["angle"]))
                    local = [v if "xyz"[i] == turn["axis"] else v * factor for i, v in enumerate(local)]
                local = apply(rotation_matrix(turn["axis"], turn["angle"]), local)
                point = [local[i] + origin[i] for i in range(3)]
            v = [(point[i] / 16 - 0.5) * scale[i] for i in range(3)]
            for axis, degrees in (("z", rotation[2]), ("y", rotation[1]), ("x", rotation[0])):
                v = apply(rotation_matrix(axis, degrees), v)
            xs.append(v[0] + shift[0] / 16)
            ys.append(v[1] + shift[1] / 16)
    if min(xs) >= -0.5 and max(xs) <= 0.5 and min(ys) >= -0.5 and max(ys) <= 0.5:
        return
    factor = 0.98 / max(max(xs) - min(xs), max(ys) - min(ys))
    factor = min(1.0, factor)
    center_x = (max(xs) + min(xs)) / 2 - shift[0] / 16
    center_y = (max(ys) + min(ys)) / 2 - shift[1] / 16
    gui["scale"] = [round(v * factor, 4) for v in scale]
    gui["translation"] = [round(-center_x * factor * 16, 3), round(-center_y * factor * 16, 3), shift[2]]
    gui["rotation"] = rotation
    model["display"]["gui"] = gui


def convert(pack_key, pack, ref, name, fit, done):
    source = flatten(pack, ref)
    textures, out = {}, {}

    def key_for(path):
        for key, value in textures.items():
            if value == path:
                return key
        key = str(len(textures))
        textures[key] = path
        return key

    if source["elements"]:
        elements = []
        for element in source["elements"]:
            faces = {}
            for side, face in element.get("faces", {}).items():
                path = resolve_texture(source["textures"], face.get("texture", "#missing"))
                if not path:
                    continue  # #missing дал бы розово-чёрную грань
                new_face = {k: v for k, v in face.items() if k in ("uv", "rotation", "cullface")}
                new_face["texture"] = "#" + key_for(copy_texture(pack_key, pack, path, done))
                faces[side] = new_face
            if not faces:
                continue
            clean = {k: element[k] for k in ("from", "to", "rotation", "shade", "light_emission") if k in element}
            assert all(-16 <= v <= 32 for v in clean["from"] + clean["to"]), (ref, clean)
            clean["faces"] = faces
            elements.append(clean)
        textures["particle"] = textures["0"]
        display = json.loads(json.dumps(source["display"]))
        model = {"elements": elements, "display": display}
        if fit:
            fit_gui(model)
        parent = bare(source["parent"] or "")
        if parent in ("item/handheld", "item/handheld_rod", "item/generated", "block/block"):
            out["parent"] = "minecraft:" + parent
        if source["gui_light"]:
            out["gui_light"] = source["gui_light"]
        out.update(textures=textures, elements=elements, display=model["display"])
    else:
        for key in sorted(k for k in source["textures"] if k.startswith("layer")):
            path = resolve_texture(source["textures"], "#" + key)
            textures[key] = copy_texture(pack_key, pack, path, done)
        assert textures, ref
        out = {"parent": "minecraft:" + bare(source["parent"] or "item/handheld"), "textures": textures}
        if source["display"]:
            out["display"] = source["display"]
    path = ASSETS / f"models/item/{name}.json"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(out, separators=(",", ":")), encoding="utf-8")
    return "toolskins:item/" + name


def drop_duplicate(made, earlier):
    path = lambda ref: ASSETS / f"models/item/{ref.rsplit('/', 1)[1]}.json"
    for other in earlier:
        if other != made and path(other).read_bytes() == path(made).read_bytes():
            path(made).unlink()
            return other
    return made


def write_json(path, data, indent=None):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=indent), encoding="utf-8")


def main():
    root = Path(sys.argv[1])
    shutil.rmtree(ASSETS, ignore_errors=True)
    done, cache, rows = {}, {}, []
    languages = {"ru_ru": {}, "en_us": {}}
    for category in CATEGORIES:
        skins = SKINS[category]
        assert len(skins) == 25, (category, len(skins))
        used = {}
        for number, (pack_key, ref, ru, en, style, particle) in enumerate(skins, 1):
            pack = root / PACKS[pack_key]
            skin = f"{category}_{number:02d}"
            refs = contexts_for(pack, ref, cache)
            # Одинаковые наборы моделей объединяются: (в GUI?, модели) -> контексты
            groups = {}
            for context, models in refs.items():
                groups.setdefault((context == "gui", tuple(models)), []).append(context)
            main_group = (False, tuple(refs["firstperson_righthand"]))
            names, nodes = {}, {}
            for index, key in enumerate(sorted(groups, key=lambda k: k != main_group)):
                is_gui, models = key
                parts = []
                for model_ref in models:
                    cache_key = (model_ref, is_gui)
                    if cache_key not in names:
                        suffix = "" if not names else f"_{len(set(names.values()))}"
                        made = convert(pack_key, pack, model_ref, skin + suffix, is_gui, done)
                        names[cache_key] = drop_duplicate(made, names.values())
                    parts.append({"type": "minecraft:model", "model": names[cache_key]})
                nodes[key] = parts[0] if len(parts) == 1 else {"type": "minecraft:composite", "models": parts}
            cases = [{"when": groups[k], "model": node} for k, node in nodes.items()
                     if k != main_group and node != nodes[main_group]]
            definition = nodes[main_group]
            if cases:
                definition = {"type": "minecraft:select", "property": "minecraft:display_context",
                              "cases": cases, "fallback": definition}
            write_json(ASSETS / f"items/{skin}.json", {"model": definition})
            # Сила взмаха: пара (стиль, сила) не повторяется внутри категории
            strength = STRENGTHS[used.get(style, 0)]
            used[style] = used.get(style, 0) + 1
            rows.append((category, style, strength, particle))
            languages["ru_ru"][f"skin.toolskins.{skin}"] = ru
            languages["en_us"][f"skin.toolskins.{skin}"] = en

    ui = {
        "screen.toolskins.title": ("ToolSkins", "ToolSkins"),
        "screen.toolskins.hands": ("Положение в руке", "Hand position"),
        "tab.toolskins.pickaxe": ("Кирки", "Pickaxes"),
        "tab.toolskins.sword": ("Мечи", "Swords"),
        "tab.toolskins.axe": ("Топоры", "Axes"),
        "tab.toolskins.shovel": ("Лопаты", "Shovels"),
        "tab.toolskins.hoe": ("Мотыги", "Hoes"),
        "material.toolskins.all": ("Все", "All"),
        "rarity.toolskins.common": ("Обычный", "Common"),
        "rarity.toolskins.rare": ("Редкий", "Rare"),
        "rarity.toolskins.epic": ("Эпический", "Epic"),
        "rarity.toolskins.legendary": ("Легендарный", "Legendary"),
        "rarity.toolskins.mythic": ("Мифический", "Mythic"),
        "button.toolskins.random": ("Случайный скин", "Random skin"),
        "button.toolskins.default": ("Обычный", "Vanilla"),
        "button.toolskins.inherit": ("Как все", "As all"),
        "button.toolskins.profile": ("Пр. %s", "P %s"),
        "button.toolskins.done": ("Готово", "Done"),
        "button.toolskins.hands": ("Рука...", "Hands..."),
        "button.toolskins.glint.auto": ("Блеск:авто", "Glint:auto"),
        "button.toolskins.glint.on": ("Блеск:вкл", "Glint:on"),
        "button.toolskins.glint.off": ("Блеск:выкл", "Glint:off"),
        "button.toolskins.animations.on": ("Аним:вкл", "Anim:on"),
        "button.toolskins.animations.off": ("Аним:выкл", "Anim:off"),
        "button.toolskins.particles.on": ("Эфф:вкл", "FX:on"),
        "button.toolskins.particles.off": ("Эфф:выкл", "FX:off"),
        "button.toolskins.sounds.on": ("Звуки:вкл", "Sound:on"),
        "button.toolskins.sounds.off": ("Звуки:выкл", "Sound:off"),
        "button.toolskins.hand.main": ("Главная", "Main"),
        "button.toolskins.hand.off": ("Вторая", "Off"),
        "button.toolskins.preset.standard": ("Станд.", "Default"),
        "button.toolskins.preset.pvp": ("PvP", "PvP"),
        "button.toolskins.preset.rpg": ("RPG", "RPG"),
        "hands.toolskins.scale": ("Масштаб", "Scale"),
        "hands.toolskins.x": ("X от центра", "X outward"),
        "hands.toolskins.y": ("Y вверх", "Y up"),
        "hands.toolskins.z": ("Z ближе", "Z closer"),
        "hands.toolskins.rotation": ("Поворот Z", "Roll Z"),
        "status.toolskins.default": ("Обычный вид", "Vanilla look"),
        "status.toolskins.inherited": ("как у всех тиров", "from all tiers"),
        "status.toolskins.rarity_inherited": ("%s · у всех", "%s · all"),
        "status.toolskins.swing": ("Взмах: %s", "Swing: %s"),
        "status.toolskins.particle": ("Частицы: %s", "Particles: %s"),
        "hud.toolskins.durability": ("Прочность %s%%", "Durability %s%%"),
        "key.toolskins.open": ("Открыть меню ToolSkins", "Open ToolSkins menu"),
        "key.toolskins.inspect": ("Осмотреть оружие", "Inspect item"),
        "key.category.toolskins.main": ("ToolSkins", "ToolSkins"),
        "particle.toolskins.crit": ("крит", "crit"),
        "particle.toolskins.flame": ("пламя", "flame"),
        "particle.toolskins.happy_villager": ("изумрудные искры", "green sparks"),
        "particle.toolskins.electric_spark": ("электричество", "electric"),
        "particle.toolskins.damage_indicator": ("удар", "damage"),
        "particle.toolskins.scrape": ("скрежет", "scrape"),
        "particle.toolskins.enchant": ("чары", "enchant"),
        "particle.toolskins.lava": ("лава", "lava"),
        "particle.toolskins.firework": ("фейерверк", "firework"),
        "particle.toolskins.end_rod": ("свет Энда", "end rod"),
        "particle.toolskins.witch": ("ведьмина магия", "witch"),
        "particle.toolskins.totem_of_undying": ("тотем", "totem"),
        "particle.toolskins.smoke": ("дым", "smoke"),
        "particle.toolskins.wax_off": ("белые искры", "white sparks"),
        "particle.toolskins.reverse_portal": ("бездна", "void"),
        "particle.toolskins.glow": ("сияние", "glow"),
        "particle.toolskins.soul_fire_flame": ("пламя душ", "soul flame"),
        "particle.toolskins.portal": ("портал", "portal"),
        "particle.toolskins.sculk_soul": ("душа скалка", "sculk soul"),
        "particle.toolskins.heart": ("сердца", "hearts"),
        "particle.toolskins.enchanted_hit": ("чаро-крит", "magic crit"),
        "particle.toolskins.wax_on": ("золотые искры", "gold sparks"),
        "particle.toolskins.composter": ("зелень", "compost"),
        "particle.toolskins.soul": ("души", "souls"),
        "particle.toolskins.cherry_leaves": ("лепестки", "petals"),
        "particle.toolskins.small_flame": ("огоньки", "small flame"),
        "particle.toolskins.falling_honey": ("мёд", "honey"),
        "particle.toolskins.nautilus": ("наутилус", "nautilus"),
        "particle.toolskins.snowflake": ("снежинки", "snowflakes"),
        "particle.toolskins.note": ("ноты", "notes"),
    }
    for key, (ru, en) in ui.items():
        languages["ru_ru"][key], languages["en_us"][key] = ru, en
    for style, (ru, en) in STYLES.items():
        languages["ru_ru"][f"swing.toolskins.{style.lower()}"] = ru
        languages["en_us"][f"swing.toolskins.{style.lower()}"] = en
    for language, entries in languages.items():
        write_json(ASSETS / f"lang/{language}.json", entries, indent=1)

    java = ["// src/client/java/com/toolskins/client/skin/SkinCatalog.java",
            "// Сгенерировано tools/import_skins.py. Стиль, силу и частицы можно менять руками.",
            "package com.toolskins.client.skin;", "",
            "import static com.toolskins.client.skin.SwingStyle.*;",
            "import static net.minecraft.particle.ParticleTypes.*;", "",
            "import net.minecraft.particle.ParticleEffect;", "",
            "final class SkinCatalog {",
            "    record Entry(SwingStyle swing, float strength, ParticleEffect particle) {", "    }", ""]
    for category in CATEGORIES:
        entries = [r for r in rows if r[0] == category]
        java.append(f"    private static final Entry[] {category.upper()} = {{")
        java += [f"            e({s}, {k}f, {p})," for _, s, k, p in entries]
        java.append("    };\n")
    java += ["    static Entry[] of(ToolCategory category) {", "        return switch (category) {"]
    java += [f"            case {c.upper()} -> {c.upper()};" for c in CATEGORIES]
    java += ["        };", "    }", "",
             "    private static Entry e(SwingStyle swing, float strength, ParticleEffect particle) {",
             "        return new Entry(swing, strength, particle);", "    }", "",
             "    private SkinCatalog() {", "    }", "}", ""]
    CATALOG.write_text("\n".join(java), encoding="utf-8")

    credits = """ToolSkins использует модели и текстуры из ресурспаков (анимированные текстуры заменены
первым кадром, гуи-трансформации подогнаны под слот):
- Anvil Tools, автор kaufmo. Условия пака: личное использование; распространять изменённые
  текстуры без согласия автора нельзя.
- ArcaneForge, автор HanzZEmporium.
- TooManyRenames (Mickey Joe's Barely Default), автор MushirMickeyJoe.
Сборка только для личного пользования: не выкладывайте jar и эти файлы в открытый доступ.
"""
    (PROJECT / "src/main/resources/CREDITS.txt").write_text(credits, encoding="utf-8")
    print(f"125 скинов, {len(done)} текстур")


if __name__ == "__main__":
    main()
