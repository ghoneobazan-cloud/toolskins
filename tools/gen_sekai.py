#!/usr/bin/env python3
"""50 скинов 16x16 (10 матриц x 5 палитр) + модели пиксель-редактора. Запуск из корня: python tools/gen_sekai.py"""
import json
from pathlib import Path
from PIL import Image
import import_skins as imp

def M(s):
    r = s.split()
    assert len(r) == 16 and all(len(x) == 16 for x in r), [len(x) for x in r]
    return r

# o контур, h блик, m металл, d тень, g/G гарда, w/W рукоять, j камень
S = {
"sword": [M("""
.............ooo ............ohho ...........ohmdo ..........ohmdo. .........ohmdo.. ........ohmdo... .......ohmdo.... ..oo..ohmdo.....
..ogoohmdo...... ...oghmdo....... ...ogjgo........ ....owggo....... ...owWoogo...... .owwo...oo...... .oGjo........... .ooo............"""), M("""
..........ooooo. .........ohhhmo. ........ohmmmdo. .......ohmjmdo.. ......ohmjmdo... .....ohmjmdo.... .o..ohmmmdo..... ogoohmmmdo......
.oggommmdo...... ..ogggodo....... ...oGggo........ ...owGogo....... ..owWo.ogo...... .owWo...oo...... ogjo............ .oo.............""")],
"pickaxe": [M("""
................ .....ooooooo.... ....ohhhhhmmoo.. .....oodddmmmho. .........odjmho. ........owwodmho ......oowWo.odmo .......wWoo..odo
......owWo...odo .....owWo....odo ....owWo......o. ...owWo......... ..owWo.......... .owWo........... .oWo............ ..o............."""), M("""
.......oooo..... ....ooohhhhooo.. ...ohhmmmmmmmho. ..ohddooooodmmho .ohdo.....ogjgho .odo.....owGodmo .oo.....owWo.odo .......owWo..odo
......owWo...omo .....owWo.....o. ....owWo........ ...owWo......... ..owWo.......... .ogWo........... .ojo............ ..o.............""")],
"axe": [M("""
................ .......ooo...... ......ohho...... .....ohmmo.oo... ....ohmmmmoWwo.. ...ohmmmmmgWo... ...ohmmmddwgo... ...ohmdooWwdmo..
...ohdo.owWodo.. ....oo.owWo.oo.. ......owWo...... .....owWo....... ....owWo........ ...owWo......... ..oWWo.......... ...oo..........."""), M("""
......oo........ .....ohho....... ....ohmmo...oo.. ...ohmmmmo.ogo.. ..ohmmmmmmogo... ..ohmmjmmmgwo... ..ohmmmmdowgmo.. ..ohmmddoWwmmdo.
..ohddo.owWommdo ...ooo.owWo.oddo ......owWo...oo. .....owWo....... ....owWo........ ..oowWo......... ..ogjo.......... ...oo...........""")],
"shovel": [M("""
................ ..........oooo.. .........ohhhmo. ........ohmmmmdo .......ohmmjmmdo .......ohmmmmmdo ........odmmmdo. .......ogodmdo..
......owWgodo... .....owWo.oo.... ....owWo........ .ooowWo......... .owwWo.......... .oWogo.......... .oWWo........... ..oo............"""), M("""
.............oo. ...........oohho .........oohhmmo ........ohmmmmmo .......ohmmdmmdo .......ohmdjdmdo .......ohdmmmdo. .......ogodmdo..
......owGgooo... .....owWo....... ....owWo........ ...owWo......... .oogWo.......... .ogjgo.......... .oggo........... ..oo............""")],
"hoe": [M("""
................ ......ooooo..... .....ohhhhmoo... ......oddmmmho.. .........odjmo.. ........oowgdo.. ........owWoo... .......owWo.....
......owWo...... .....owWo....... ....owWo........ ...owWo......... ..owWo.......... .owWo........... .oWo............ ..o............."""), M("""
.....ooooooo.... ...oohhhhhhmoo.. ..ohhmmmmmmmmho. .ohmddddddmmmmo. .odooooooogjmdo. .oo......owGodo. ........owWo.o.. .......owWo.....
......owWo...... .....owWo....... ....owWo........ ...owWo......... ..owWo.......... .ogWo........... .ojo............ ..o.............""")],
}
def P(o,h,m,d,g,G,w,W,j): return dict(o=o,h=h,m=m,d=d,g=g,G=G,w=w,W=W,j=j)
PAL = [  # id, редкость, свечение, палитра
 ("sakura","EPIC", P("3a1028","fff0f7","ff86bc","c93d84","ffd86b","c78a2c","7b4a86","4c2a5a","5ee7ff")),
 ("miku",  "RARE", P("06303a","e9fffd","39d8cf","12889a","d9e2ee","8793a8","3c4454","242a36","ff4f9a")),
 ("starry","LEGENDARY", P("14103a","fff7c2","8f7bff","4b39b8","ffcf3f","c2851c","35295e","1f173c","ff6ad5")),
 ("crimson","MYTHIC", P("2b0508","ffd3b0","f0313f","96101f","f4b942","a66a17","3b2320","241412","7dffb0")),
 ("frost", "COMMON", P("123056","ffffff","a8dcff","5a95d8","c6ced8","7a8494","5b4632","3a2c1f","2f6bff")),
]
NAMES = {"sword":(("клинок","катана"),("Blade","Greatsword")),"pickaxe":(("кирка","кайло"),("Pick","War Pick")),
         "axe":(("секира","топор"),("Cleaver","Axe")),"shovel":(("лопата","заступ"),("Shovel","Spade")),
         "hoe":(("мотыга","коса"),("Hoe","Scythe"))}
RU = {"sakura":"Сакура","miku":"Бирюза","starry":"Звёздная ночь","crimson":"Багрянец","frost":"Иней"}
ANIM = {"sword":("DOUBLE_SLASH","DEFAULT","TWIRL"),"pickaxe":("DEFAULT","HEAVY_PICK","FLIP_BALANCE"),
        "axe":("HEAVY_SLAM","HEAVY_PICK","FLIP_BALANCE"),"shovel":("THRUST","DEFAULT","FLIP_BALANCE"),
        "hoe":("DOUBLE_SLASH","DEFAULT","FLIP_BALANCE")}

def custom_models(assets):
    """Пиксель-редактор: каждый пиксель - кубик, видимость и цвет берутся из CustomModelData."""
    ref = "toolskins:item/canvas_white"
    Image.new("RGBA", (16, 16), (255, 255, 255, 255)).save(assets / "textures/item/canvas_white.png")
    for n in (16, 32):
        u, parts = 16 / n, []
        for i in range(n * n):
            x, y = i % n, i // n
            face = {"uv": [0, 0, 1, 1], "texture": "#layer0", "tintindex": 0}
            imp.write(assets / f"models/item/px{n}/{i}.json", {
                "parent": "minecraft:item/handheld", "gui_light": "front",
                "textures": {"layer0": ref, "particle": ref}, "display": imp.DISPLAY_2D,
                "elements": [{"from": [x * u, 16 - (y + 1) * u, 7.5], "to": [(x + 1) * u, 16 - y * u, 8.5],
                              "faces": {f: face for f in ("north", "south", "east", "west", "up", "down")}}]})
            parts.append({"type": "minecraft:condition", "property": "minecraft:custom_model_data", "index": i,
                          "on_true": {"type": "minecraft:model", "model": f"toolskins:item/px{n}/{i}",
                                      "tints": [{"type": "minecraft:custom_model_data", "index": i, "default": -1}]},
                          "on_false": {"type": "minecraft:empty"}})
        imp.write(assets / f"items/custom{n}.json", {"model": {"type": "minecraft:composite", "models": parts}})
    for cat in S:  # запасной вид, если PNG удалён
        imp.write(assets / f"items/custom_{cat}.json",
                  {"model": {"type": "minecraft:model", "model": f"minecraft:item/diamond_{cat}"}})

def main():
    root = Path(__file__).resolve().parent.parent
    assets = root / imp.ASSETS
    manifest = root / imp.MANIFEST
    skins = json.loads(manifest.read_text("utf-8"))
    known = {s["id"] for s in skins}
    for cat, shapes in S.items():
        for si, shape in enumerate(shapes):
            for pid, rarity, pal in PAL:
                img = Image.new("RGBA", (16, 16))
                for y, line in enumerate(shape):
                    for x, c in enumerate(line):
                        if c != ".":
                            img.putpixel((x, y), tuple(bytes.fromhex(pal[c])) + (255,))
                sid = f"x_sekai_{cat}_{pid}_{si + 1}"
                imp.add_2d(root, sid, img)
                if sid not in known:
                    attack, mine, inspect = ANIM[cat]
                    if cat == "sword":
                        attack = {"sakura": "DOUBLE_SLASH", "miku": "THRUST", "starry": "SPIN_360",
                                  "crimson": "HEAVY_SLAM", "frost": "UPPERCUT"}[pid]
                    skins.append(dict(id=sid, category=cat, rarity=rarity, attack=attack, mine=mine,
                                      inspect=inspect, glint="AUTO", name=f"{RU[pid]}: {NAMES[cat][0][si]}"))
    custom_models(assets)
    imp.write(manifest, skins)
    imp.write_registry(root, skins)

if __name__ == "__main__":
    main()
