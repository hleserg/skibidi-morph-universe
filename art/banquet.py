"""Write the banquet's voxel geometry and held-item transforms using vanilla materials."""
from pathlib import Path
import json

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/gman_morph"
DISHES = ("pizza", "burger", "rolls", "cola", "lemonade", "juice")
WHITE, RED, YELLOW = "white_concrete", "red_concrete", "yellow_concrete"
GOLD, BLACK, GREEN = "gold_block", "black_concrete", "lime_concrete"
ORANGE, CREAM, BREAD = "orange_concrete", "sandstone_top", "stripped_oak_log"
elements = []


def box(mat, x, y, z, w, h, d, sides="down up west east north south"):
    def coords(*values):
        return [round(v, 3) for v in values]
    elements.append({"from": coords(x, y, z), "to": coords(x+w, y+h, z+d),
                     "faces": {side: {"texture": "#" + mat} for side in sides.split()}})


def layer(mat, width, y, height, bevel=0, x=8, z=8):
    a, b = x-width/2, z-width/2
    box(mat, a, y, b+bevel, width, height, width-2*bevel)
    if bevel:
        for zz in (b, b+width-bevel):
            box(mat, a+bevel, y, zz, width-2*bevel, height, bevel)


def save(path, data):
    text = json.dumps(data, separators=(",", ":"))
    (ROOT / (path+".json")).write_text(text+"\n", encoding="utf-8")


def finish(name, lift=0, angle=30, scale=.8):
    textures = sorted({face["texture"][1:] for el in elements for face in el["faces"].values()})
    materials = {t: "minecraft:block/"+t for t in textures}
    materials["particle"] = "#" + textures[0]
    parent = "gman_morph:block/" + name
    # Keep one cuboid per line so edits to individual layers are easy to review.
    model = json.dumps({"ambientocclusion": False, "textures": materials, "elements": elements},
                       separators=(",", ":")).replace('{"from":', '\n{"from":')
    (ROOT / f"models/block/{name}.json").write_text(model+"\n", encoding="utf-8")
    elements.clear()
    if name == "palace_table":
        save("blockstates/palace_table", {"variants": {"": {"model": parent}}})
        return
    def transform(rot, offset, size):
        return {"rotation": rot, "translation": offset, "scale": [size]*3}
    display = {"gui": transform([angle, 65, 0], [0, lift, 0], scale),
               "ground": transform([0, 0, 0], [0, 3, 0], .44),
               "fixed": transform([0, 90, 0], [0, lift, 0], .75)}
    for side in ("left", "right"):
        display["firstperson_"+side+"hand"] = transform([0, 65, 0], [1, 2, 0], .48)
        display["thirdperson_"+side+"hand"] = transform([75, 35, 0], [0, 3, 1], .38)
    save("models/item/"+name, {"parent": parent, "display": display})


def table():
    layer("dark_oak_planks", 8, 0, 2)
    layer(GOLD, 6, 2, 1)
    layer("stripped_dark_oak_log", 4, 3, 7)
    layer(GOLD, 6, 10, 1)
    layer("dark_oak_planks", 16, 11, 1)
    layer("red_nether_bricks", 16, 12, 1)
    layer(GOLD, 16, 13, 1)
    layer("red_wool", 16, 14, 2)
    finish("palace_table")


def pizza():
    layer("spruce_planks", 16, 0, .7, 3)
    layer(BREAD, 15, .7, 1.15, 3)
    layer("red_terracotta", 13.7, 1.85, .3, 2.7)
    layer("yellow_wool", 13.2, 2.15, .25, 2.6)
    for x, z in ((3.6, 6), (6.2, 3.6), (10.4, 4.1), (12, 9.5), (9.5, 12.5), (5, 11), (8, 8)):
        layer(RED, 2.35, 2.4, .35, .45, x, z)
        box("red_wool", x-.45, 2.75, z-.45, .55, .08, .55)
    for x, z in ((3, 8), (6, 5), (7.2, 12), (10, 7), (11.8, 5.3)):
        box("green_concrete", x, 2.4, z, .65, .25, 1.05)
    finish("pizza", 3, 48, .81)


def burger():
    layer(WHITE, 15, 0, .65, 3)
    layer(BREAD, 11, .65, 1.55, 1)
    layer("green_concrete", 12, 2.2, .7, 1.2)
    for i in range(3):
        box(GREEN, 1, 2.1, 3+i*3.5, 2, .95, 2.4)
        box(GREEN, 3+i*3.5, 2.1, 1, 2.4, .95, 2)
    layer("brown_terracotta", 11.6, 2.9, 1.9, 1)
    layer(YELLOW, 12.1, 4.8, .55)
    for z in (2, 10):
        box(YELLOW, 1.95, 4.2, z, .55, .65, 2.5)
    layer(RED, 10.8, 5.35, 1, .9)
    layer(CREAM, 10, 6.35, .5, 1)
    layer("stripped_spruce_log", 11.7, 6.85, .75, 1)
    layer(BREAD, 11.7, 7.6, 1.65, 1)
    layer(BREAD, 9.4, 9.25, 1.3, 1.3)
    for x, z in ((5, 5), (9, 4.5), (6, 8), (10, 8.5), (7, 11), (4.4, 10)):
        box("white_wool", x, 10.55, z, .65, .18, 1.1)
    finish("burger", 1.45, 26, .79)


def rolls():
    layer("polished_blackstone", 16, 0, .5, 1)
    layer(GOLD, 15.6, .5, .2, 1)
    layer("gray_concrete", 15.2, .7, .3, 1)
    for x in (4.8, 10.5):
        for z in (4, 9.4):
            layer("black_wool", 5, 1, 3.7, .8, x, z)
            layer("white_wool", 4, 4.7, .18, .5, x, z)
            box(ORANGE, x-1.1, 4.88, z-1.25, 2.2, .22, 1.6)
            box(GREEN, x-1.1, 4.88, z+.35, 1, .22, .9)
            box(CREAM, x-.1, 4.88, z+.35, 1.2, .22, .9)
    for z in (12.65, 13.8):
        box("stripped_birch_log", 1, 1, z, 14, .45, .55)
        box("crimson_planks", 11.5, 1, z-.04, 3.5, .52, .63)
    finish("rolls", 2.35, 41, .73)

def cola():
    layer("iron_block", 7.6, 0, .6, 1)
    layer("red_wool", 8.6, .6, .7, 1)
    layer(RED, 9.5, 1.3, 10.1, 1)
    layer("red_wool", 8.6, 11.4, .8, 1)
    layer("iron_block", 7.6, 12.2, .5, 1)
    layer(BLACK, 2.4, 12.7, .07, .45, 6, 8)
    box("light_gray_concrete", 7.2, 12.7, 7.2, 3, .25, 1.6)
    # Pixel lettering on the front, facing the rug.
    glyphs = ("111 111 100 111", "100 101 100 101", "100 101 100 111",
              "100 101 100 101", "111 111 111 101")
    for row, line in enumerate(glyphs):
        for col, bit in enumerate(line):
            if bit == "1":
                box(WHITE, 3.19, 7.8-row*.72, 4.4+col*.48, .06, .72, .48, "west")
    for i, y in enumerate((2.3, 2.7, 3.1, 2.75, 2.35)):
        box(WHITE, 3.18, y, 4.25+i*1.5, .07, .64, 1.5, "west")
    finish("cola", 1.45, 17, 1.02)


def glass(name, drink, rind, inside, straw):
    layer("light_blue_terracotta" if name == "juice" else "cyan_terracotta", 7, 0, .65, .9)
    layer(WHITE, 7.4, .65, .45, .8)
    layer(drink, 7.4, 1.1, 4.3, .8)
    layer(drink, 8.3, 5.4, 4.6, 1)
    layer(WHITE, 8.7, 10, .45, 1)
    layer(inside, 7.6, 10.45, .13, 1)
    for x, z in ((5.5, 5.4), (7.5, 8), (9, 6.25)):
        box("snow", x, 10.6, z, 1.4, .68, 1.4)
    for i in range(6):
        box(straw if i % 2 else WHITE, 8.6, 10.58+i*.88, 5.3, .78, .88, .78)
    # Citrus wheel attached to the rim.
    box(rind, 6.5, 8.7, 10, 1.25, 5.8, 3.7)
    box(rind, 6.5, 9.75, 8.95, 1.25, 3.7, 5.8)
    box(inside, 6.4, 9.25, 10.55, 1.45, 4.7, 2.6)
    box(inside, 6.35, 10.3, 9.5, 1.55, 2.6, 4.7)
    box(CREAM, 6.3, 11.4, 9.6, 1.65, .33, 4.5)
    box(CREAM, 6.25, 9.3, 11.65, 1.75, 4.5, .35)
    finish(name, 0, 20, .92)


if __name__ == "__main__":
    save("blockstates/banquet", {"variants": {
        "dish="+dish: {"model": "gman_morph:block/"+dish} for dish in DISHES}})
    table()
    pizza()
    burger()
    rolls()
    cola()
    glass("lemonade", "lime_wool", "green_concrete", YELLOW, "blue_concrete")
    glass("juice", "orange_wool", ORANGE, "yellow_wool", RED)
