"""Build the heavy fighter on the existing 256px fleet atlas. Front is -Z, up is +Y."""
import json
import math
from pathlib import Path

ASSETS = Path(__file__).resolve().parents[1] / "src/main/resources/assets/gman_morph"
NAME = "astro_obliterator"
# Cropped swatches keep porcelain and metal free of the rivets on the hull.
TILES = {
    "black": (0, 0, 32, 32), "plate": (32, 0, 32, 32), "steel": (64, 0, 32, 32),
    "shadow": (5, 6, 21, 6), "chrome": (68, 5, 22, 8), "bronze": (132, 6, 22, 8),
    "copper": (164, 6, 23, 8), "hot": (224, 0, 32, 32), "lamp": (231, 7, 18, 18),
    "skin": (1, 33, 30, 30), "chin": (2, 45, 28, 17), "dark": (36, 44, 24, 16),
    "muzzle": (128, 32, 32, 32), "porcelain": (197, 37, 22, 9),
    "white": (195, 35, 25, 4), "vent": (0, 64, 32, 32), "panel": (96, 64, 32, 32)
}


def uv(material):
    x, y, w, h = TILES[material]
    return {"uv": [x, y], "uv_size": [w, h]}


def box(part, mat, x, y, z, w, h, d, *, roll=0, pitch=0, yaw=0, front=None):
    cube = {"origin": [round(x-w/2, 3), round(y-h/2, 3), round(z-d/2, 3)],
            "size": [w, h, d], "uv": {f: uv(mat) for f in ("north", "south", "up", "down", "east", "west")}}
    if front:
        cube["uv"]["north"] = uv(front)
    if roll or pitch or yaw:
        cube.update(rotation=[pitch, yaw, roll], pivot=[round(x, 3), round(y, 3), z])
    part["cubes"].append(cube)


def part(name, pivot=(0, 0, 0)):
    bone = {"name": name, "pivot": list(pivot), "cubes": []}
    if name != "root":
        bone["parent"] = "root"
    return bone


def hull():
    body = part("root")
    # Stepped lower bowl, seat and recessed intake in the upper rim.
    box(body, "black", 0, 4, 0, 16, 8, 21)
    box(body, "plate", 0, 9, 0, 23, 11, 28)
    box(body, "black", 0, 16, 0, 29, 13, 33)
    box(body, "plate", 0, 22, -1, 34, 5, 36)
    box(body, "chrome", 0, 24.7, -1, 35, 1, 37)
    box(body, "shadow", 0, 26.1, -1, 36, 2, 38)
    box(body, "dark", 0, 27.1, -2, 27, 1, 29)
    for s in (-1, 1):
        box(body, "panel", s*13, 13, -2, 5, 13, 28, roll=-s*13)
        box(body, "vent", s*10.5, 20.8, -18.9, 7, 4, 1.4)
        box(body, "black", s*8.6, 5.2, 1, 3, 10, 23, roll=-s*21)
        box(body, "chrome", s*14, 14, 11, 3, 14, 6, roll=-s*16)
    return body


def hatch():
    # An opaque layered blast door. Only the small perimeter indicators emit light.
    door = part("sealed_core", (0, 13, -19))
    box(door, "shadow", 0, 13, -16, 17, 17, 6)
    box(door, "dark", 0, 13, -19, 14, 14, 2)
    for i in range(8):
        a = i * math.pi / 4
        for radius, mat, width, length, z in ((9, "black", 3, 7.6, -19.3),
                                               (7.5, "chrome", 1.3, 6.25, -20.6)):
            box(door, mat, radius*math.cos(a), 13+radius*math.sin(a), z, width, length, 2, roll=-i*45)
        box(door, "bronze", 8.7*math.cos(a), 13+8.7*math.sin(a), -21.2, 2.5, 2.7, 1.45, roll=-i*45)
        if i % 2:
            box(door, "hot", 8.7*math.cos(a), 13+8.7*math.sin(a), -22, .85, 1.9, .4, roll=-i*45)
    for s in (-1, 1):
        box(door, "plate", s*2.88, 13, -20.5, 5.56, 10, 1.3)
        box(door, "shadow", s*3, 13, -21.25, 5.3, 1.4, .55)
    box(door, "black", 0, 13, -21.9, 6, 6, 1.5, roll=45)
    box(door, "bronze", 0, 13, -22.8, 3, 3, .65, roll=45)
    box(door, "shadow", 0, 13, -23.2, 1.9, 1.9, .5, roll=45)
    return door


def pilot():
    head = part("head", (0, 27, -5))
    box(head, "dark", 0, 32, -4, 14, 12, 14)
    box(head, "skin", 0, 35, -7, 15, 14, 14)
    box(head, "chin", 0, 30.2, -11.2, 12, 5.4, 7)
    box(head, "chin", 0, 34.3, -14.6, 2.6, 3, 2)
    box(head, "dark", 0, 31.3, -14.95, 8.5, 1.5, .65)
    box(head, "white", 0, 31.4, -15.36, 7, .9, .35)
    for x in (-1.9, 0, 1.9):
        box(head, "chrome", x, 31.4, -15.56, .19, .9, .1)
    # A low flight helmet with ear protectors and a split amber visor.
    box(head, "black", 0, 41.5, -6, 18, 8, 17)
    box(head, "shadow", 0, 46, -5, 15, 3, 15)
    box(head, "plate", 0, 47.5, -5, 8, 1, 13)
    box(head, "shadow", 0, 39.5, -14.4, 18.5, 2, 4)
    for s in (-1, 1):
        box(head, "dark", s*4.4, 36.9, -14.4, 7.9, 3.9, 1.3, roll=-s*13)
        box(head, "hot", s*4.2, 36.8, -15.2, 5.3, .95, .5, roll=-s*13)
        box(head, "plate", s*8.6, 36.3, -5, 3.4, 10, 10)
        box(head, "vent", s*10.3, 36.5, -5, 1.5, 6, 6)
        box(head, "shadow", s*7, 32.5, -10.6, 1.8, 8.4, 5, roll=-s*9)
        box(head, "chrome", s*6.8, 42.8, -14.7, .8, 4, .55)
    return head


def cistern():
    tank = part("cistern", (0, 22, 17))
    # Separate foot, ceramic tank, shadow gap, overhanging lid, push button and lever.
    box(tank, "black", 0, 21.5, 17, 27, 5, 12)
    box(tank, "porcelain", 0, 25, 18.5, 21, 3, 10)
    box(tank, "porcelain", 0, 33, 18.5, 23, 14, 11)
    box(tank, "chrome", 0, 40.1, 18.5, 23.2, .5, 11.2)
    box(tank, "white", 0, 41.1, 18.5, 24.5, 1.6, 12.5)
    box(tank, "shadow", 0, 42, 18.5, 4.6, .35, 3.5)
    box(tank, "chrome", 0, 42.4, 18.5, 3.9, .7, 2.9)
    box(tank, "chrome", 8, 36.8, 24.4, 2.4, 2.4, 1.4)
    box(tank, "shadow", 6.1, 36.6, 25.3, 5, 1.1, 1, roll=7)
    box(tank, "chrome", 5.8, 36.7, 25.85, 4.7, .75, .45, roll=7)
    # The drain runs from the underside back into the bowl.
    box(tank, "chrome", 0, 23.4, 22.7, 6, 2, 5)
    box(tank, "porcelain", 0, 17, 22.7, 4, 12, 4)
    box(tank, "chrome", 0, 12.9, 22.7, 4.7, 1.3, 4.7)
    box(tank, "porcelain", 0, 10, 18, 4, 4, 9, pitch=-9)
    box(tank, "porcelain", 0, 10.5, 22.5, 4, 4, 4)
    box(tank, "chrome", 0, 9.5, 14.5, 6, 6, 2)
    return tank

def wing(s, side):
    b = part("wing_" + side, (s*15, 23, 0))
    # Swept plates overlap around the engine mount. Leading edges carry running lights.
    box(b, "black", s*25, 23, 1, 23, 7, 28, yaw=s*9)
    box(b, "plate", s*40, 23, 4, 25, 5, 23, yaw=s*12)
    box(b, "black", s*53, 23.2, 8, 13, 3.8, 17, yaw=s*14)
    box(b, "chrome", s*39, 24, -8, 27, 1.4, 2, yaw=s*12)
    box(b, "shadow", s*45, 26, 6, 18, 1.7, 12, yaw=s*13)
    box(b, "shadow", s*56, 23.4, 1, 7, 2.8, 6, yaw=s*14)
    box(b, "hot", s*56, 23.4, -1.95, 4.5, .8, 1.3, yaw=s*14)
    # Wing fences on both sides of the helmet.
    box(b, "plate", s*19, 30, 2, 4, 17, 25, roll=s*32)
    box(b, "shadow", s*19, 30, -10.5, 5, 17.5, 2, roll=s*32)
    box(b, "bronze", s*19, 30, -11.65, 1, 13, .6, roll=s*32)
    box(b, "vent", s*32, 27, 2, 8, 2.4, 17)
    box(b, "shadow", s*51, 29, 11, 3, 10, 10, roll=s*20)
    box(b, "chrome", s*51, 33, 12, 1.1, 12, 1.2)
    box(b, "hot", s*51, 39, 12, 1.4, 1.6, 1.5)
    # Exhausts either side of the plumbing.
    box(b, "black", s*20, 17.5, 11, 10, 12, 24)
    box(b, "plate", s*20, 17.5, 22, 11, 10, 5)
    box(b, "dark", s*20, 17.5, 24.7, 9.5, 8.5, 1.6)
    for y in (15.1, 17.5, 19.9):
        box(b, "hot", s*20, y, 25.6, 7, 1.2, .4)
    return b


def cannon(s, side, outer):
    x, y, z = (s*45, 14, -24) if outer else (s*28, 13, -29)
    gun = part(("outer_" if outer else "inner_") + side, (x, y, 0))
    box(gun, "black", x, y+5, -2, 7, 10, 14)
    box(gun, "plate", x, y, 0, 12, 12, 19, front="shadow")
    box(gun, "vent", x, y, 10, 9, 8, 2)
    box(gun, "shadow", x, y, z/2, 9, 9, -z-2)
    box(gun, "chrome", x, y, -10, 10.3, 10.3, 3)
    box(gun, "copper", x, y, z+6, 11.6, 11.6, 1.5)
    box(gun, "black", x, y, z+2.55, 12, 12, 5.1, front="muzzle")
    for a in range(4):
        dx, dy = [(1, 0), (0, 1), (-1, 0), (0, -1)][a]
        box(gun, "lamp", x+dx*4.55, y+dy*4.55, (z-5)/2, 1, 1, -z-17)
        box(gun, "steel", x+dx*5.95, y+dy*5.95, z+2.7, 2 if dy else 1, 2 if dx else 1, 6)
    return gun


def build():
    bones = [hull(), hatch(), pilot(), cistern()]
    for s, side in [(-1, "left"), (1, "right")]:
        bones.extend([wing(s, side), cannon(s, side, False), cannon(s, side, True)])
    model = {"description": {"identifier": "geometry." + NAME, "texture_width": 256, "texture_height": 256,
                             "visible_bounds_width": 9, "visible_bounds_height": 5, "visible_bounds_offset": [0, 1.5, 0]},
             "bones": bones}
    clips = {}
    for clip, length, lift in [("idle", 3, 1.1), ("walk", 1.6, .6), ("attack", .8, 0)]:
        motion = {"head": {"rotation": {"0.0": [0, 0, 0], str(length/2): [2, 0, 0], str(length): [0, 0, 0]}}}
        if lift:
            motion["root"] = {"position": {"0.0": [0, 0, 0], str(length/2): [0, lift, 0], str(length): [0, 0, 0]}}
        else:
            for side in ("left", "right"):
                for pair, start in (("inner_", 0), ("outer_", .4)):
                    motion[pair + side] = {"position": {str(float(start)): [0, 0, 0],
                                                        str(round(start+.08, 2)): [0, 0, 2],
                                                        str(start+.4): [0, 0, 0]}}
        clips[clip] = {"loop": True, "animation_length": length, "bones": motion}
    return {f"geo/{NAME}.geo.json": {"format_version": "1.12.0", "minecraft:geometry": [model]},
            f"animations/{NAME}.animation.json": {"format_version": "1.8.0", "animations": clips}}


if __name__ == "__main__":
    for path, data in build().items():
        (ASSETS / path).write_text(json.dumps(data, separators=(",", ":")) + "\n", encoding="utf-8")
