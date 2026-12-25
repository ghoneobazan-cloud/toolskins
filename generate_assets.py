#!/usr/bin/env python3
"""Генерирует 125 текстур 16x16, 125 моделей, 125 item definitions и языки.
Только стандартная библиотека. Запуск из корня проекта: python3 generate_assets.py"""
import json
import struct
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent / "src/main/resources/assets/toolskins"

# (EN, RU, основной цвет, акцент, узор)
SKINS = [
    ("Ruby", "Рубиновый", "d8243c", "ff9aa8", "core"),
    ("Sapphire", "Сапфировый", "2456d8", "8fb4ff", "stripes"),
    ("Emerald", "Изумрудный", "17a84f", "8dffb4", "core"),
    ("Amethyst", "Аметист", "8a3fd1", "e0b3ff", "speckle"),
    ("Topaz", "Топазовый", "f0a81c", "fff0a0", "gradient"),
    ("Obsidian", "Обсидиан", "2b1e44", "8a5cff", "speckle"),
    ("Frost", "Морозный", "7fd4f5", "ffffff", "speckle"),
    ("Magma", "Магма", "7a1c10", "ff8a1c", "speckle"),
    ("Toxic", "Токсичный", "6fd41a", "1d3b0a", "stripes"),
    ("Sakura", "Сакура", "f590b8", "ffffff", "speckle"),
    ("Ocean", "Океан", "0a6c8f", "4ff0d8", "gradient"),
    ("Sunset", "Закатный", "f2552c", "9b2fae", "gradient"),
    ("Galaxy", "Галактика", "241a5e", "f4f0ff", "speckle"),
    ("Gold", "Золотой", "e6b422", "fff6b8", "core"),
    ("Carbon", "Карбон", "33363d", "70757f", "checker"),
    ("Snow", "Снежный", "dfe6ee", "9fb4cc", "checker"),
    ("Crimson", "Багровый", "8f0f2a", "1a0508", "stripes"),
    ("Neon", "Неоновый", "ff2bd0", "2bf5ff", "gradient"),
    ("Bee", "Пчелиный", "f5c518", "1c1a14", "stripes"),
    ("Camo", "Камуфляж", "5a6b32", "2f3a1c", "speckle"),
    ("Candy", "Леденец", "f23b55", "ffffff", "stripes"),
    ("Void", "Бездна", "14121a", "e42cff", "core"),
    ("Copper", "Медный", "c4683a", "57c9a4", "speckle"),
    ("Aurora", "Аврора", "22d39a", "5b4bff", "gradient"),
    ("Solar", "Солнечный", "ff7b00", "ffff66", "core"),
]
HANDLES = ["8a5a2b", "4a2f22", "cfc6ae", "565d6b", "7a2e2e"]


def rect(x0, y0, x1, y1):
    return {(x, y) for x in range(x0, x1 + 1) for y in range(y0, y1 + 1)}


def line(x0, y0, length):
    """Диагональ вверх-вправо толщиной 2 пикселя."""
    cells = set()
    for i in range(length):
        cells |= {(x0 + i, y0 - i), (x0 + i + 1, y0 - i)}
    return cells


def shapes():
    """(голова, рукоять) для каждой категории."""
    pickaxe_head = (rect(4, 2, 10, 3) | rect(9, 4, 12, 4) | rect(11, 3, 12, 6)
                    | rect(12, 5, 13, 11) | rect(3, 3, 5, 3))
    sword_head = line(5, 9, 8) | {(13, 1), (14, 1), (14, 2)}
    sword_head |= {(3, 7), (4, 7), (4, 8), (5, 9), (6, 10), (7, 11), (8, 11), (8, 12)}
    axe_head = (rect(8, 1, 9, 1) | rect(6, 2, 10, 2) | rect(5, 3, 11, 3) | rect(4, 4, 12, 4)
                | rect(4, 5, 7, 5) | rect(10, 5, 13, 5) | rect(5, 6, 6, 6) | rect(11, 6, 13, 6))
    shovel_head = rect(10, 2, 13, 5) | rect(11, 1, 13, 1) | rect(14, 2, 14, 4) | rect(9, 4, 11, 6)
    hoe_head = rect(5, 2, 11, 3) | rect(4, 3, 6, 5) | rect(11, 3, 12, 4)
    return {
        "pickaxe": (pickaxe_head, line(2, 13, 9)),
        "sword": (sword_head, line(1, 14, 4)),
        "axe": (axe_head, line(2, 13, 9)),
        "shovel": (shovel_head, line(2, 13, 8)),
        "hoe": (hoe_head, line(2, 13, 10)),
    }


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def mix(a, b, t):
    return tuple(round(x + (y - x) * t) for x, y in zip(a, b))


def pattern(kind, x, y, index, main, accent, head):
    if kind == "stripes":
        return accent if (x + y * 2 + index) % 5 < 2 else main
    if kind == "speckle":
        return accent if (x * 7 + y * 13 + x * y + index) % 6 == 0 else main
    if kind == "checker":
        return accent if (x // 2 + y // 2) % 2 else main
    if kind == "gradient":
        return mix(main, accent, max(0.0, min(1.0, (x - y + 12) / 22)))
    inner = all(p in head for p in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)))
    return accent if inner else main


def draw(head, handle, index, skin):
    _, _, main_hex, accent_hex, kind = skin
    main, accent = rgb(main_hex), rgb(accent_hex)
    wood = rgb(HANDLES[index % len(HANDLES)])
    filled = head | handle
    pixels = {}
    for x, y in filled:
        base = pattern(kind, x, y, index, main, accent, head) if (x, y) in head else wood
        if (x, y - 1) not in filled or (x - 1, y) not in filled:
            base = mix(base, (255, 255, 255), 0.28)
        elif (x, y + 1) not in filled or (x + 1, y) not in filled:
            base = mix(base, (0, 0, 0), 0.28)
        pixels[(x, y)] = base
    for x, y in filled:  # тёмный контур вокруг силуэта
        for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
            if (nx, ny) not in filled and 0 <= nx < 16 and 0 <= ny < 16:
                source = main if (x, y) in head else wood
                pixels[(nx, ny)] = mix(source, (0, 0, 0), 0.65)
    return pixels


def png(pixels):
    raw = b"".join(
        b"\x00" + b"".join(
            bytes(pixels[(x, y)]) + b"\xff" if (x, y) in pixels else b"\x00\x00\x00\x00"
            for x in range(16))
        for y in range(16))

    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data))

    return (b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", 16, 16, 8, 6, 0, 0, 0))
            + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def main():
    textures = ROOT / "textures/item"
    textures.mkdir(parents=True, exist_ok=True)
    seen = set()
    for tool, (head, handle) in shapes().items():
        for i, skin in enumerate(SKINS):
            name = f"{tool}_{i + 1:02d}"
            data = png(draw(head, handle, i, skin))
            seen.add(data)
            (textures / f"{name}.png").write_bytes(data)
            write_json(ROOT / f"models/item/{name}.json", {
                "parent": "minecraft:item/handheld",
                "textures": {"layer0": f"toolskins:item/{name}"}})
            write_json(ROOT / f"items/{name}.json", {
                "model": {"type": "minecraft:model", "model": f"toolskins:item/{name}"}})
    assert len(seen) == 125, "есть одинаковые текстуры"

    common = {
        "en_us": ["ToolSkins", "Pickaxes", "Swords", "Axes", "Shovels", "Hoes",
                  "Reset (Default)", "Done", "Default", "Selected: %s", "Open ToolSkins menu", "ToolSkins"],
        "ru_ru": ["ToolSkins", "Кирки", "Мечи", "Топоры", "Лопаты", "Мотыги",
                  "Сбросить (Default)", "Готово", "Стандартный", "Выбрано: %s", "Открыть меню ToolSkins", "ToolSkins"],
    }
    keys = ["screen.toolskins.title", "tab.toolskins.pickaxe", "tab.toolskins.sword", "tab.toolskins.axe",
            "tab.toolskins.shovel", "tab.toolskins.hoe", "button.toolskins.reset", "button.toolskins.done",
            "status.toolskins.default", "status.toolskins.selected", "key.toolskins.open",
            "key.category.toolskins.main"]
    for column, (lang, values) in enumerate(common.items()):
        entries = dict(zip(keys, values))
        for i, skin in enumerate(SKINS):
            entries[f"skin.toolskins.{i + 1:02d}"] = skin[column]
        write_json(ROOT / f"lang/{lang}.json", entries)
    print("Готово: 125 текстур, 125 моделей, 125 item definitions, 2 языка ->", ROOT)


if __name__ == "__main__":
    main()
