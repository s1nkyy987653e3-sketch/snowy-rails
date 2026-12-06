"""Procedural texture generator for Snowy Rails.

Everything is derived from the two style anchors of the brief:
  A) the warm carriage (tungsten 3200K: #d9822b, #3d2618, dark wood, brass, red plaid)
  B) the deadly blizzard (#1b2632, #7da0b8, cyan-blue, frost, icicles)
Materials: rusted riveted steel, cracked paint, frost and icicles on every edge.
"""
import math
import os
import random

from PIL import Image, ImageDraw, ImageFilter

OUT = "src/main/resources/assets/snowyrails/textures"
WARM = (217, 130, 43)
WARM_DARK = (61, 38, 24)
COLD = (27, 38, 50)
COLD_LIGHT = (125, 160, 184)
BRASS = (176, 132, 60)
RUST = (112, 62, 34)
STEEL = (58, 62, 66)


def mk(size):
    return Image.new("RGBA", (size, size), (0, 0, 0, 0))


def ensure(path):
    os.makedirs(os.path.dirname(path), exist_ok=True)


def save(img, rel):
    p = os.path.join(OUT, rel)
    ensure(p)
    img.save(p)
    return p


def noise(img, amount=10, seed=0):
    rnd = random.Random(seed)
    px = img.load()
    w, h = img.size
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            n = rnd.randint(-amount, amount)
            px[x, y] = (max(0, min(255, r + n)), max(0, min(255, g + n)), max(0, min(255, b + n)), a)
    return img


def rivets(img, step=8, radius=1, color=(96, 88, 76), shadow=(20, 20, 22)):
    d = ImageDraw.Draw(img)
    w, h = img.size
    for y in range(step // 2, h, step):
        for x in range(step // 2, w, step):
            d.ellipse([x - radius, y - radius, x + radius, y + radius], fill=color + (255,))
            d.point((x, y + radius + 1), fill=shadow + (200,))
    return img


def frost_edges(img, depth=5, seed=1, strength=200):
    """Blue-white ice crystals crawling in from all four edges."""
    rnd = random.Random(seed)
    d = ImageDraw.Draw(img)
    w, h = img.size
    for i in range(depth * 30):
        edge = rnd.randint(0, 3)
        if edge == 0:
            x, y = rnd.randint(0, w - 1), rnd.randint(0, depth)
        elif edge == 1:
            x, y = rnd.randint(0, w - 1), rnd.randint(h - depth - 1, h - 1)
        elif edge == 2:
            x, y = rnd.randint(0, depth), rnd.randint(0, h - 1)
        else:
            x, y = rnd.randint(w - depth - 1, w - 1), rnd.randint(0, h - 1)
        ln = rnd.randint(1, max(2, depth))
        ang = rnd.uniform(0, math.pi)
        x2 = max(0, min(w - 1, x + math.cos(ang) * ln))
        y2 = max(0, min(h - 1, y + math.sin(ang) * ln))
        a = int(strength * rnd.uniform(0.35, 1.0))
        d.line([x, y, x2, y2], fill=(206, 231, 247, a))
    return img


def rust_spots(img, count=18, seed=2, color=RUST):
    rnd = random.Random(seed)
    d = ImageDraw.Draw(img)
    w, h = img.size
    for _ in range(count):
        x, y = rnd.randint(0, w - 1), rnd.randint(0, h - 1)
        r = rnd.randint(1, 4)
        a = rnd.randint(90, 200)
        d.ellipse([x - r, y - r, x + r, y + r], fill=color + (a,))
    return img


def wood(img, base=(74, 48, 28), grain=(96, 64, 38), dark=(40, 24, 14), seed=3):
    rnd = random.Random(seed)
    d = ImageDraw.Draw(img)
    w, h = img.size
    d.rectangle([0, 0, w, h], fill=base + (255,))
    for y in range(h):
        shade = 1.0 + 0.12 * math.sin(y * 1.7 + rnd.random())
        c = tuple(min(255, int(v * shade)) for v in grain)
        if rnd.random() < 0.35:
            d.line([0, y, w, y], fill=c + (120,))
    for _ in range(w // 4):
        x = rnd.randint(0, w - 1)
        d.line([x, 0, x + rnd.randint(-2, 2), h], fill=dark + (rnd.randint(40, 90),))
    return img


def steel_plate(name, base=STEEL, with_frost=True, with_rust=True):
    img = mk(32)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 31, 31], fill=base + (255,))
    d.rectangle([0, 0, 31, 2], fill=tuple(min(255, c + 22) for c in base) + (255,))
    d.rectangle([0, 29, 31, 31], fill=tuple(max(0, c - 18) for c in base) + (255,))
    d.rectangle([0, 0, 1, 31], fill=tuple(min(255, c + 12) for c in base) + (255,))
    d.rectangle([30, 0, 31, 31], fill=tuple(max(0, c - 12) for c in base) + (255,))
    noise(img, 8, seed=hash(name) % 1000)
    if with_rust:
        rust_spots(img, 26, seed=hash(name) % 999)
    rivets(img, step=8, radius=1, color=(104, 96, 82), shadow=(18, 18, 20))
    if with_frost:
        frost_edges(img, 5, seed=hash(name) % 77)
    save(img, f"block/{name}.png")


def main():
    # ---------------------------------------------------------------- steel / body
    steel_plate("steel_plate", (60, 63, 66))
    steel_plate("snow_cut_steel", (74, 82, 88))
    steel_plate("train_roof", (46, 48, 52))

    # ---------------------------------------------------------------- train wall (painted riveted wood + steel band)
    img = mk(32)
    wood(img, base=(66, 42, 25), grain=(88, 58, 34), dark=(34, 20, 11), seed=11)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 31, 3], fill=(52, 54, 58, 255))
    d.rectangle([0, 28, 31, 31], fill=(48, 50, 54, 255))
    d.rectangle([0, 4, 31, 5], fill=(120, 74, 32, 200))
    rivets(img, step=8, radius=1, color=(112, 102, 86), shadow=(18, 18, 20))
    frost_edges(img, 4, seed=13)
    save(img, "block/train_wall.png")

    # ---------------------------------------------------------------- train floor (worn planks)
    img = mk(32)
    wood(img, base=(58, 38, 24), grain=(82, 54, 32), dark=(28, 16, 9), seed=21)
    d = ImageDraw.Draw(img)
    for y in (8, 16, 24):
        d.line([0, y, 31, y], fill=(24, 14, 8, 220))
    noise(img, 6, seed=22)
    rust_spots(img, 12, seed=23)
    save(img, "block/train_floor.png")

    # ---------------------------------------------------------------- frosted glass (photo 3: broken panes + frost)
    img = mk(32)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 31, 31], fill=(126, 160, 184, 120))
    for y in range(32):
        for x in range(32):
            a = 90 + int(40 * math.sin(x * 0.6 + y * 0.4))
            d.point((x, y), fill=(150, 184, 206, a))
    d.rectangle([0, 0, 31, 31], outline=(70, 82, 92, 240))
    d.rectangle([1, 1, 30, 30], outline=(188, 220, 240, 120))
    # crack
    pts = [(6, 2), (10, 12), (8, 22), (14, 30)]
    d.line(pts, fill=(236, 248, 255, 220), width=1)
    d.line([(10, 12), (3, 18)], fill=(236, 248, 255, 180))
    frost_edges(img, 7, seed=31, strength=230)
    save(img, "block/frosted_glass.png")

    # ---------------------------------------------------------------- depot wood
    for name, base, grain, dark in (
        ("depot_plank", (72, 46, 26), (96, 62, 34), (36, 22, 12)),
        ("depot_beam", (58, 36, 20), (80, 50, 26), (28, 16, 9)),
        ("depot_roof", (46, 30, 18), (64, 42, 24), (22, 13, 7)),
    ):
        img = mk(32)
        wood(img, base=base, grain=grain, dark=dark, seed=hash(name) % 100)
        if name == "depot_beam":
            d = ImageDraw.Draw(img)
            d.rectangle([0, 0, 31, 4], fill=(40, 40, 44, 255))
            rivets(img, step=10, radius=1, color=(108, 98, 80), shadow=(16, 16, 18))
        frost_edges(img, 4 if name != "depot_roof" else 8, seed=hash(name) % 55)
        save(img, f"block/{name}.png")

    # ---------------------------------------------------------------- block item placeholders for BE blocks
    for name, base in (("gauge_panel", (54, 84, 62)), ("levers", (74, 52, 30)),
                       ("engine_block", (40, 42, 44)), ("sofa", (140, 42, 42)),
                       ("kitchen", (66, 42, 24)), ("bed_block", (196, 190, 178)),
                       ("cargo", (96, 60, 36))):
        img = mk(32)
        d = ImageDraw.Draw(img)
        d.rectangle([0, 0, 31, 31], fill=base + (255,))
        noise(img, 10, seed=hash(name) % 500)
        rivets(img, step=8, radius=1, color=(150, 130, 92), shadow=(18, 18, 20))
        if name == "cargo":
            d.rectangle([8, 8, 23, 23], fill=(70, 150, 210, 255))
            d.rectangle([11, 11, 20, 20], fill=(180, 226, 255, 255))
        if name == "gauge_panel":
            d.ellipse([4, 4, 14, 14], fill=(226, 190, 110, 255))
            d.ellipse([17, 4, 27, 14], fill=(214, 214, 206, 255))
        if name == "sofa":
            d.rectangle([2, 10, 29, 20], fill=(112, 32, 32, 255))
        if name == "bed_block":
            d.rectangle([2, 8, 29, 26], fill=(120, 40, 38, 255))
        frost_edges(img, 5, seed=hash(name) % 31)
        save(img, f"block/{name}.png")

    # ---------------------------------------------------------------- items (16x16 pixel art, photo palette)
    def item(name, painter):
        img = mk(16)
        painter(ImageDraw.Draw(img), img)
        save(img, f"item/{name}.png")

    def pistol(d, img):
        d.rectangle([2, 6, 13, 8], fill=(56, 58, 62, 255))
        d.rectangle([12, 6, 14, 7], fill=(30, 30, 32, 255))
        d.rectangle([5, 9, 8, 13], fill=(72, 48, 28, 255))
        d.rectangle([5, 8, 9, 9], fill=(92, 92, 96, 255))
        d.rectangle([6, 10, 7, 12], fill=(40, 26, 14, 255))
        d.point((13, 7), fill=(190, 190, 200, 255))

    def rifle(d, img):
        d.rectangle([0, 7, 13, 8], fill=(46, 48, 52, 255))
        d.rectangle([13, 7, 15, 8], fill=(28, 28, 30, 255))
        d.rectangle([2, 9, 6, 11], fill=(76, 50, 28, 255))
        d.rectangle([7, 9, 9, 10], fill=(52, 54, 58, 255))
        d.rectangle([0, 6, 3, 7], fill=(82, 56, 32, 255))
        d.rectangle([6, 5, 9, 6], fill=(70, 72, 76, 255))

    def ammo(d, img):
        d.rectangle([5, 2, 10, 13], fill=(158, 112, 40, 255))
        d.polygon([(5, 2), (10, 2), (7, 0)], fill=(196, 156, 74, 255))
        d.rectangle([4, 11, 11, 13], fill=(120, 84, 32, 255))
        d.point((8, 12), fill=(226, 200, 140, 255))

    def medkit(d, img):
        d.rectangle([2, 4, 13, 13], fill=(226, 226, 218, 255))
        d.rectangle([2, 4, 13, 5], fill=(178, 178, 172, 255))
        d.rectangle([6, 6, 9, 12], fill=(182, 34, 34, 255))
        d.rectangle([4, 8, 11, 10], fill=(182, 34, 34, 255))
        d.rectangle([6, 2, 9, 4], fill=(90, 90, 94, 255))

    def beef(d, img):
        d.rectangle([2, 4, 13, 12], fill=(150, 44, 32, 255))
        d.rectangle([2, 4, 13, 5], fill=(196, 196, 190, 255))
        d.rectangle([2, 11, 13, 12], fill=(196, 196, 190, 255))
        d.rectangle([4, 6, 11, 9], fill=(216, 190, 120, 255))
        d.point((5, 7), fill=(140, 42, 30, 255))

    def sprats(d, img):
        d.rectangle([2, 5, 13, 12], fill=(38, 54, 48, 255))
        d.rectangle([2, 5, 13, 6], fill=(150, 156, 148, 255))
        d.rectangle([4, 7, 11, 10], fill=(176, 148, 88, 255))
        d.line([4, 9, 11, 9], fill=(112, 92, 52, 255))

    item("pistol", pistol)
    item("rifle", rifle)
    item("ammo", ammo)
    item("medkit", medkit)
    item("canned_beef", beef)
    item("canned_sprats", sprats)

    def armour(name, base, accent, hat=False):
        img = mk(16)
        d = ImageDraw.Draw(img)
        d.rectangle([3, 4, 12, 13], fill=base + (255,))
        d.rectangle([3, 4, 12, 5], fill=accent + (255,))
        d.rectangle([3, 12, 12, 13], fill=tuple(max(0, c - 20) for c in base) + (255,))
        noise(img, 8, seed=hash(name) % 300)
        frost_edges(img, 3, seed=hash(name) % 41, strength=160)
        save(img, f"item/{name}.png")

    tiers = {1: ((74, 62, 48), (118, 96, 66)), 2: ((92, 74, 54), (176, 146, 96)), 3: ((50, 60, 70), (210, 226, 240))}
    for t, (base, accent) in tiers.items():
        for piece in ("helmet", "chest", "legs", "boots"):
            img = mk(16)
            d = ImageDraw.Draw(img)
            if piece == "helmet":
                d.rectangle([3, 3, 12, 10], fill=base + (255,))
                d.rectangle([2, 9, 13, 12], fill=accent + (255,))
            elif piece == "chest":
                d.rectangle([3, 2, 12, 13], fill=base + (255,))
                d.rectangle([1, 3, 3, 8], fill=base + (255,))
                d.rectangle([12, 3, 14, 8], fill=base + (255,))
                d.rectangle([7, 2, 8, 13], fill=accent + (255,))
            elif piece == "legs":
                d.rectangle([3, 2, 12, 6], fill=base + (255,))
                d.rectangle([3, 6, 6, 13], fill=base + (255,))
                d.rectangle([9, 6, 12, 13], fill=base + (255,))
                d.line([3, 6, 12, 6], fill=accent + (255,))
            else:
                d.rectangle([2, 4, 7, 13], fill=base + (255,))
                d.rectangle([9, 4, 14, 13], fill=base + (255,))
                d.rectangle([2, 11, 7, 13], fill=accent + (255,))
                d.rectangle([9, 11, 14, 13], fill=accent + (255,))
            noise(img, 6, seed=hash(piece + str(t)) % 200)
            frost_edges(img, 3, seed=t * 7 + len(piece), strength=140)
            save(img, f"item/cloth_t{t}_{piece}.png")

    # ---------------------------------------------------------------- GUI: buttons 256x256 sheet (photo 9)
    gui = mk(256)
    g = ImageDraw.Draw(gui)
    # wooden plate with steel frame + icicles
    for (x0, y0, x1, y1) in ((0, 0, 200, 50), (0, 60, 200, 110), (0, 120, 200, 170)):
        wood(gui, base=(40, 26, 15), grain=(58, 38, 22), dark=(20, 12, 7), seed=x0 + y0)
        g.rectangle([x0, y0, x1, y1], fill=(44, 30, 18, 255))
        wood_in = wood(mk(32), base=(52, 34, 20), grain=(70, 46, 26), dark=(22, 13, 7), seed=7).resize((x1 - x0 - 8, y1 - y0 - 8))
        gui.paste(wood_in, (x0 + 4, y0 + 4))
        g.rectangle([x0, y0, x1, y1], outline=(58, 60, 64, 255), width=3)
        g.rectangle([x0 + 3, y0 + 3, x1 - 3, y1 - 3], outline=(120, 96, 56, 200), width=1)
        for cx in range(x0 + 8, x1, 24):
            g.ellipse([cx - 2, y0 + 1, cx + 2, y0 + 5], fill=(140, 132, 116, 255))
            g.ellipse([cx - 2, y1 - 5, cx + 2, y1 - 1], fill=(140, 132, 116, 255))
        for cx in range(x0 + 10, x1, 18):
            ln = 6 + (cx * 7) % 10
            g.polygon([(cx, y1), (cx + 4, y1), (cx + 2, y1 + ln)], fill=(196, 228, 246, 220))
    # slider: rails + wheel
    g.rectangle([0, 180, 200, 200], fill=(48, 50, 54, 255))
    g.rectangle([4, 186, 196, 194], fill=(30, 32, 34, 255))
    for x in range(6, 196, 10):
        g.rectangle([x, 183, x + 5, 197], fill=(92, 96, 100, 255))
    g.rectangle([0, 210, 200, 232], fill=(52, 54, 58, 255))
    g.rectangle([4, 216, 196, 226], fill=(130, 96, 40, 255))
    g.ellipse([160, 205, 196, 241], fill=(150, 112, 48, 255))
    g.ellipse([168, 213, 188, 233], fill=(70, 52, 24, 255))
    # slot 18x18 (photo 9: dark slate + frost corners)
    g.rectangle([208, 0, 254, 46], fill=(34, 36, 40, 255))
    g.rectangle([210, 2, 252, 44], fill=(26, 28, 32, 255))
    g.rectangle([208, 0, 254, 46], outline=(96, 98, 102, 255), width=2)
    for (cx, cy) in ((212, 4), (250, 4), (212, 42), (250, 42)):
        g.ellipse([cx - 4, cy - 4, cx + 4, cy + 4], fill=(198, 230, 248, 210))
    g.rectangle([208, 50, 254, 60], fill=(46, 48, 52, 255))
    g.rectangle([212, 54, 250, 57], fill=(170, 176, 186, 255))
    noise(gui, 4, seed=99)
    save(gui, "gui/gui_atlas.png")

    # ---------------------------------------------------------------- HUD: thermometer body + snowflake badge
    hud = mk(64)
    h = ImageDraw.Draw(hud)
    h.rounded_rectangle([0, 0, 11, 55], 4, fill=(26, 28, 32, 235), outline=(96, 98, 102, 255))
    h.rounded_rectangle([2, 2, 9, 53], 3, fill=(14, 20, 26, 255))
    h.ellipse([24, 36, 43, 55], fill=(26, 30, 36, 240), outline=(150, 112, 48, 255))
    # snowflake emblem
    cx, cy, r = 33, 45, 7
    for i in range(6):
        a = math.radians(i * 60)
        h.line([cx, cy, cx + math.cos(a) * r, cy + math.sin(a) * r], fill=(196, 230, 250, 255), width=1)
        h.line([cx + math.cos(a) * r * 0.55, cy + math.sin(a) * r * 0.55,
                cx + math.cos(a) * r * 0.55 + math.cos(a + 0.8) * 3,
                cy + math.sin(a) * r * 0.55 + math.sin(a + 0.8) * 3], fill=(196, 230, 250, 220))
    # cold bar frame
    h.rectangle([16, 0, 23, 55], fill=(30, 34, 40, 235), outline=(110, 140, 160, 255))
    save(hud, "gui/hud.png")

    # ---------------------------------------------------------------- frost vignette 512x288 (photo 6) - black frame + ice
    small = Image.new("RGBA", (128, 72), (0, 0, 0, 0))
    v = ImageDraw.Draw(small)
    rnd = random.Random(5)
    for _ in range(900):
        edge = rnd.randint(0, 3)
        if edge == 0:
            x, y = rnd.randint(0, 127), rnd.randint(0, 12)
            dx, dy = rnd.uniform(-1, 1), rnd.uniform(0.2, 1)
        elif edge == 1:
            x, y = rnd.randint(0, 127), rnd.randint(59, 71)
            dx, dy = rnd.uniform(-1, 1), rnd.uniform(-1, -0.2)
        elif edge == 2:
            x, y = rnd.randint(0, 12), rnd.randint(0, 71)
            dx, dy = rnd.uniform(0.2, 1), rnd.uniform(-1, 1)
        else:
            x, y = rnd.randint(115, 127), rnd.randint(0, 71)
            dx, dy = rnd.uniform(-1, -0.2), rnd.uniform(-1, 1)
        ln = rnd.uniform(4, 22)
        v.line([x, y, x + dx * ln, y + dy * ln], fill=(186, 226, 250, rnd.randint(50, 150)), width=1)
    small = small.filter(ImageFilter.GaussianBlur(0.6))
    small = small.resize((512, 288), Image.BILINEAR)
    save(small, "gui/frost_vignette.png")

    # ---------------------------------------------------------------- entity sheets (used as the cutout tint)
    for name, base in (("black_cat", (26, 24, 30)), ("raider", (58, 52, 46)),
                       ("yeti", (226, 232, 238)), ("survivor", (70, 84, 56)), ("boulder", (176, 214, 238))):
        img = mk(64)
        d = ImageDraw.Draw(img)
        d.rectangle([0, 0, 63, 63], fill=base + (255,))
        noise(img, 14, seed=hash(name) % 600)
        for _ in range(60):
            x, y = random.randint(0, 63), random.randint(0, 63)
            d.point((x, y), fill=tuple(min(255, c + 26) for c in base) + (255,))
        save(img, f"entity/{name}.png")

    # ---------------------------------------------------------------- armour layers (humanoid 64x32)
    for t, (base, accent) in tiers.items():
        for layer in (1, 2):
            img = mk(64)
            d = ImageDraw.Draw(img)
            d.rectangle([0, 0, 63, 31], fill=base + (255,))
            d.rectangle([0, 0, 63, 3], fill=accent + (255,))
            for x in range(0, 64, 6):
                d.line([x, 0, x, 31], fill=tuple(max(0, c - 18) for c in base) + (200,))
            noise(img, 10, seed=t * 13 + layer)
            frost_edges(img, 4, seed=t * 17 + layer, strength=120)
            save(img, f"models/armor/cloth_t{t}_layer_{layer}.png")

    # ---------------------------------------------------------------- particle sheets
    for name in ("steam", "aurora_glow", "frost_mote"):
        img = mk(8)
        d = ImageDraw.Draw(img)
        if name == "steam":
            d.ellipse([0, 0, 7, 7], fill=(226, 236, 242, 190))
        elif name == "aurora_glow":
            d.ellipse([0, 0, 7, 7], fill=(96, 176, 240, 210))
            d.ellipse([2, 2, 5, 5], fill=(206, 238, 255, 255))
        else:
            d.point((3, 3), fill=(220, 240, 255, 255))
            d.point((4, 4), fill=(220, 240, 255, 200))
        save(img, f"particle/{name}.png")

    print("textures generated")


if __name__ == "__main__":
    main()
