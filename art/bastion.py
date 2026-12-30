"""Generate the Bastion hovering battery, its material atlas and GeckoLib clips."""
import json
import math
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parents[1] / "src/main/resources/assets/gman_morph"
NAME = "astro_bastion"
COLORS = {
    "socket": "0a1322", "armor": "243850", "flank": "415874", "edge": "839ab2",
    "ivory": "e1e9e9", "brass": "a05222", "vents": "28364a", "orange": "ee611a",
    "azure": "08bafa", "ice": "95f8ff", "amber": "ff7907", "sun": "ffdf61",
    "bore": "0088d8", "reactor": "ff5304", "blade": "ff3804", "exhaust": "348eff",
}


def atlas():
    base = Image.new("RGBA", (256, 128))
    glow = Image.new("RGBA", base.size)
    for i, (name, value) in enumerate(COLORS.items()):
        for y in range(32):
            for x in range(32):
                u, v = abs(x - 15.5), abs(y - 15.5)
                rim = min(x, y, 31 - x, 31 - y)
                light = .81 + .31 * (31 - y) / 31 + ((17*x + 7*y) % 13) / 160
                glint = 0
                if i < 8:
                    # Recessed seams, bevels, four bolts and fine wear on machined edges.
                    if rim <= 1:
                        light = .33
                    elif rim == 2:
                        light = 1.4 if y < 16 else .57
                    if 10 <= u <= 12 and 10 <= v <= 12:
                        light = .45
                        if u == v == 11.5:
                            glint = 139
                    if name == "vents" and 3 < x < 28 and 3 < y < 28:
                        light = (.15, .12, .17, .45, 1.6, 1)[y % 6]
                    if name in ("armor", "flank") and 7 < x < 24 and 23 <= y <= 24:
                        light = .36 if y == 23 else 1.28
                    if name == "ivory" and 21 <= x < 25 and rim > 2:
                        light *= .64
                elif name in ("bore", "reactor"):
                    r = math.hypot(u, v)
                    light = .08
                    if r < 8:
                        light = 1.05
                        glint = max(0, 300 - r * 42)
                    if 10 < r < 11.5 or (13 < r < 15 and min(u, v) < 1):
                        light = .92
                        glint = 38
                else:
                    light = 1 - .25 * (u / 16) ** 2
                    glint = max(0, 126 - 20 * u)
                px = tuple(min(255, int(c * light + glint)) for c in bytes.fromhex(value))
                pos = (i % 8 * 32 + x, i // 8 * 32 + y)
                base.putpixel(pos, px + (255,))
                if i >= 8:
                    glow.putpixel(pos, tuple(int(c * .67) for c in px) + (255,))
    for suffix, img in [("", base), ("_glow", glow)]:
        img.save(ASSETS / f"textures/entities/{NAME}{suffix}.png")


def bone(name, pivot, parent="root"):
    part = {"name": name, "pivot": list(pivot), "cubes": []}
    if parent:
        part["parent"] = parent
    return part


def uv(material):
    i = list(COLORS).index(material)
    return {"uv": [i % 8 * 32 + 1, i // 8 * 32 + 1], "uv_size": [30, 30]}


def box(part, mat, x, y, z, w, h, d, *, roll=0, tilt=0, pivot=None, face=None):
    origin = [round(x-w/2, 3), round(y-h/2, 3), round(z-d/2, 3)]
    cube = {"origin": origin, "size": [w, h, d],
            "uv": {f: uv(mat) for f in ("north", "south", "up", "down", "east", "west")}}
    if face:
        cube["uv"]["north"] = uv(face)
    if roll or tilt:
        cube.update(rotation=[tilt, 0, roll], pivot=pivot or [x, y, z])
    part["cubes"].append(cube)


def collar(part, mat, x, y, z, radius, thickness, depth, gap=0):
    # Rotate around the bore axis so the ribs remain tangent on all eight facets.
    for i in range(8):
        box(part, mat, x, y + radius, z, round(.83 * radius - gap, 2),
            thickness, depth, roll=i*45, pivot=[x, y, z])


def chassis():
    b = bone("root", (0, 30, 0), None)
    box(b, "socket", 0, 32, 1, 30, 28, 22)
    box(b, "armor", 0, 39, 0, 38, 17, 24)
    box(b, "flank", 0, 46, 1, 31, 5, 21)
    box(b, "armor", 0, 21, 0, 25, 12, 19)
    box(b, "edge", 0, 18, 0, 26, 2, 20)
    box(b, "socket", 0, 15, 0, 20, 6, 17)
    box(b, "flank", 0, 11, 0, 15, 4, 13)
    for s in (-1, 1):
        # Split ceramic cuirass. Its angled lower plates frame the hot reactor.
        box(b, "flank", s*12, 35, -11, 10, 23, 8, roll=s*16)
        box(b, "ivory", s*11.7, 42, -14, 14, 7, 4, roll=s*19)
        box(b, "orange", s*12, 38.6, -15.6, 12, 1.6, 1.4, roll=s*19)
        box(b, "edge", s*15, 29, -13.1, 2, 12, 3, roll=s*16)
        box(b, "vents", s*8, 24, -12, 6, 7, 3)
        box(b, "azure", s*8, 18, -10.5, 6, 1, 1)
        # Shoulder pivot, guard and swept stabilizer behind it.
        box(b, "socket", s*24, 43, 0, 15, 13, 14)
        box(b, "flank", s*26, 48, 0, 17, 14, 19, roll=-s*13)
        box(b, "ivory", s*26, 53, -1, 19, 6, 20, roll=-s*13)
        box(b, "armor", s*26, 48, -11, 13, 6, 3, roll=-s*13)
        for j in (-1, 0, 1):
            box(b, "amber", s*26 + j*3, 48, -12.8, 1.6, 3, .7, roll=-s*14)
        box(b, "armor", s*19, 50, 11, 5, 23, 9, roll=s*15)
        box(b, "azure", s*22, 59, 6, 2, 5, 1.4, roll=s*15)
    box(b, "socket", 0, 33, -14, 14, 14, 5, face="reactor")
    collar(b, "brass", 0, 33, -16.3, 8, 2.6, 2)
    collar(b, "amber", 0, 33, -17.5, 7, 1.25, 1.1, .6)
    box(b, "armor", 0, 36, 14, 24, 20, 7)
    box(b, "vents", 0, 37, 18, 9, 14, 3)
    return b


def helm():
    h = bone("head", (0, 48, -3))
    box(h, "socket", 0, 54, -5, 15, 15, 15)
    box(h, "armor", 0, 60, -4, 19, 6, 17)
    box(h, "ivory", 0, 62.5, -4, 12, 3, 14)
    box(h, "flank", 0, 59.6, -12, 19, 3, 5)
    box(h, "socket", 0, 54.5, -12.5, 16, 10, 2)
    box(h, "amber", 0, 56, -13.7, 14, 3, 1)
    box(h, "amber", 0, 53, -13.7, 3, 6, 1)
    box(h, "sun", 0, 56, -14.3, 11, 1.1, .45)
    box(h, "sun", 0, 53.8, -14.3, 1, 4.5, .45)
    for s in (-1, 1):
        box(h, "flank", s*8.6, 54.8, -5, 4, 10, 12)
        box(h, "ivory", s*6.2, 51.3, -12, 4.9, 5.2, 4.5, roll=s*21)
        box(h, "azure", s*10.6, 54, -6, .9, 5, 2)
    return h


def engine(s, side):
    b = bone(side+"Jet", (s*12, 31, 10))
    x = s*12
    box(b, "armor", x, 26, 11, 12, 27, 16)
    box(b, "flank", x, 22, 12, 14, 17, 16)
    box(b, "vents", x, 26, 20, 10, 9, 2)
    box(b, "socket", x, 13, 12, 11, 10, 13)
    for y, mat, w, h in [(13, "edge", 13, 2), (10.5, "azure", 12, 2),
                          (8, "armor", 14, 3), (6.2, "brass", 14.5, 1),
                          (5.5, "socket", 12, 1), (4.5, "ice", 10, 1.6),
                          (2.8, "azure", 7, 2), (1, "exhaust", 4, 2)]:
        box(b, mat, x, y, 12, w, h, w)
    return b


def launcher(s, side):
    x = 31*s
    gun = bone(side+"Arm", (x, 43, 0))
    box(gun, "socket", x, 37, 1, 13, 18, 14)
    box(gun, "flank", x, 30, -1, 19, 18, 20)
    box(gun, "vents", x, 30, 10, 16, 14, 3)
    box(gun, "armor", x, 30, -16, 14, 14, 24)
    # Long cooling rails and recessed lighting on all four sides.
    for a in range(0, 360, 90):
        for mat, y, w, h, d in [("flank", 37, 9, 4, 19), ("socket", 39, 5, 1, 13),
                                ("azure", 39.6, 2, .65, 12)]:
            box(gun, mat, x, y, -17, w, h, d, roll=a, pivot=[x, 30, -17])
    collar(gun, "ivory", x, 30, -8, 10, 2.4, 5.2)
    collar(gun, "azure", x, 30, -11.5, 9.7, 2.2, 1.7)
    collar(gun, "brass", x, 30, -25, 9.5, 2.5, 2.5)
    collar(gun, "azure", x, 30, -27.6, 9, 2.4, 2.5)
    # Deep luminous bore, nested octagonal shields, and a segmented muzzle rim.
    box(gun, "socket", x, 30, -30, 16, 16, 7, face="bore")
    collar(gun, "armor", x, 30, -33, 9.5, 5.5, 9)
    collar(gun, "flank", x, 30, -36, 11.6, 2.1, 4)
    collar(gun, "azure", x, 30, -38, 9.6, 2.2, 2.3)
    collar(gun, "edge", x, 30, -38.9, 11.4, 1.7, 2.2, 1)
    collar(gun, "socket", x, 30, -37, 7.6, 1.55, 6)
    return gun


def blade():
    b = bone("blade", (-42, 30, -13), "rightArm")
    box(b, "brass", -42, 30, -14, 6, 10, 13)
    box(b, "armor", -45, 30, -15, 5, 16, 10)
    box(b, "edge", -45, 30, -21, 6, 19, 3, tilt=12)
    box(b, "blade", -45, 31, -34, 3, 10, 26, tilt=7)
    box(b, "amber", -45, 35, -35, 3.8, 3, 28, tilt=7)
    box(b, "sun", -45, 36.3, -35, 4.1, 1, 28, tilt=7)
    for i in range(5):
        box(b, "blade", -45, 33.6+i*.87, -48-i*2.2, 3, 9-i*1.7, 2.3)
        box(b, "amber", -45, 37.4, -48-i*2.2, 3.8, 2-i*.36, 2.32)
    return b


def clips():
    animations = {}
    for key, period, lift in [("idle", 2.6, 1.25), ("walk", 1.2, .65), ("fly", 1.6, .9),
                              ("attack", .75, 0)]:
        motion = {}
        if lift:
            motion["root"] = {"position": {"0.0": [0, 0, 0], str(period/2): [0, lift, 0],
                                           str(period): [0, 0, 0]}}
        for side in ("left", "right"):
            thrust = 0 if key == "idle" else -15
            motion[side+"Jet"] = {"rotation": {"0.0": [thrust, 0, 0], str(period/2): [thrust-4, 0, 0],
                                               str(period): [thrust, 0, 0]}}
            if key == "attack":
                motion[side+"Arm"] = {
                    "position": {"0.0": [0, 0, 0], "0.09": [0, 0, 6], "0.23": [0, 0, 4],
                                 "0.52": [0, 0, -.5], "0.75": [0, 0, 0]},
                    "rotation": {"0.0": [0, 0, 0], "0.1": [-6, 0, 0], "0.5": [0, 0, 0]}}
        animations[key] = {"loop": True, "animation_length": period, "bones": motion}
    return animations


def build():
    bones = [chassis(), helm()]
    for sign, side in [(-1, "right"), (1, "left")]:
        bones.extend([engine(sign, side), launcher(sign, side)])
    bones.append(blade())
    model = {"description": {"identifier": "geometry." + NAME, "texture_width": 256, "texture_height": 128,
                             "visible_bounds_width": 9, "visible_bounds_height": 6,
                             "visible_bounds_offset": [0, 2, 0]}, "bones": bones}
    return {f"geo/{NAME}.geo.json": {"format_version": "1.12.0", "minecraft:geometry": [model]},
            f"animations/{NAME}.animation.json": {"format_version": "1.8.0", "animations": clips()}}


if __name__ == "__main__":
    atlas()
    for path, data in build().items():
        (ASSETS / path).write_text(json.dumps(data, separators=(",", ":")) + "\n", encoding="utf-8")

