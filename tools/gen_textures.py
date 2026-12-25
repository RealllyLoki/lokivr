#!/usr/bin/env python3
"""
LokiVR procedural texture generator (build-time / CI).

Policy (spec section 2): a texture that cannot be found is NEVER left missing and
NEVER rendered as the magenta/black "missing texture". We generate it here.

Outputs into mc-common/src/main/resources/assets/lokivr/textures/<category>/
plus icon.png and a manifest (textures.json) that the runtime TextureGenerator
validates against.

Every texture is deterministic (seed = hash of the name) so that client and
server, or two players, always see the same pixels.

Usage:  python tools/gen_textures.py
"""
from __future__ import annotations

import hashlib
import json
import math
import os
import random

from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "mc-common", "src", "main", "resources", "assets", "lokivr")
TEX = os.path.join(ASSETS, "textures")

# ---------------------------------------------------------------- theme palettes
# Mirrors dev.lokivr.theme.ThemePalette so the build-time art matches the runtime.
THEMES = {
    "monochrome": {"bg": (0, 0, 0), "fg": (245, 245, 245), "accent": (138, 138, 138)},
    "horizon":    {"bg": (11, 15, 26), "fg": (90, 169, 255), "accent": (169, 107, 255)},
    "amber":      {"bg": (26, 21, 8), "fg": (242, 214, 117), "accent": (201, 162, 39)},
}


def seed_of(name: str) -> int:
    return int(hashlib.sha256(name.encode()).hexdigest()[:8], 16)


def rgba(color, a=255):
    return (color[0], color[1], color[2], a)


def ensure(path: str) -> None:
    os.makedirs(os.path.dirname(path), exist_ok=True)


def save(img: Image.Image, category: str, name: str, manifest: dict) -> None:
    path = os.path.join(TEX, category, name + ".png")
    ensure(path)
    img.save(path, "PNG", optimize=True)
    rel = f"textures/{category}/{name}.png"
    manifest[rel] = {"w": img.width, "h": img.height, "generated": True}


# ------------------------------------------------------------------ generators

def rounded_panel(size, radius, fill, border, border_w=2, alpha=235):
    """Glass panel used by the Quest shell, dock tiles and the tablet."""
    img = Image.new("RGBA", (size[0], size[1]), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([0, 0, size[0] - 1, size[1] - 1], radius=radius,
                        fill=rgba(fill, alpha), outline=rgba(border), width=border_w)
    # subtle top highlight -> "glass" feel
    d.line([radius, 2, size[0] - radius, 2], fill=(255, 255, 255, 26), width=1)
    return img


def noise_tile(size, base, variance, seed, blotch=0):
    rnd = random.Random(seed)
    img = Image.new("RGB", (size, size))
    px = img.load()
    for y in range(size):
        for x in range(size):
            n = rnd.randint(-variance, variance)
            px[x, y] = (max(0, min(255, base[0] + n)),
                        max(0, min(255, base[1] + n)),
                        max(0, min(255, base[2] + n)))
    if blotch:
        d = ImageDraw.Draw(img)
        for _ in range(blotch):
            cx, cy = rnd.randrange(size), rnd.randrange(size)
            r = rnd.randrange(2, max(3, size // 8))
            shade = rnd.randint(-10, 10)
            d.ellipse([cx - r, cy - r, cx + r, cy + r],
                      fill=(max(0, min(255, base[0] + shade)),
                            max(0, min(255, base[1] + shade)),
                            max(0, min(255, base[2] + shade))))
        img = img.filter(ImageFilter.GaussianBlur(0.4))
    return img


def badge(theme_key):
    """VR badge: rounded dark chip with a bright 'VR' glyph + glow."""
    t = THEMES[theme_key]
    s = 32
    img = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([1, 1, s - 2, s - 2], radius=7,
                        fill=rgba(t["bg"], 220), outline=rgba(t["fg"]), width=2)
    # glyph 'V'
    d.line([7, 8, 11, 23], fill=rgba(t["fg"]), width=3)
    d.line([11, 23, 15, 8], fill=rgba(t["fg"]), width=3)
    # glyph 'R'
    d.line([18, 8, 18, 23], fill=rgba(t["fg"]), width=3)
    d.arc([17, 7, 27, 17], start=-90, end=90, fill=rgba(t["fg"]), width=3)
    d.line([23, 16, 27, 23], fill=rgba(t["fg"]), width=3)
    return img


def dock_icon(kind, theme_key):
    """One 32x32 icon per dock tile: youtube, google, mc, tennis, boxing,
    photo, friends, theme, settings."""
    t = THEMES[theme_key]
    s = 32
    img = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([0, 0, s - 1, s - 1], radius=8,
                        fill=rgba(t["bg"], 235), outline=rgba(t["accent"]), width=1)
    fg = rgba(t["fg"])
    if kind == "youtube":
        d.rounded_rectangle([5, 9, 27, 23], radius=6, fill=fg)
        d.polygon([(13, 12), (13, 20), (21, 16)], fill=rgba(t["bg"]))
    elif kind == "google":
        d.ellipse([7, 7, 25, 25], outline=fg, width=3)
        d.line([16, 16, 24, 16], fill=fg, width=3)
        d.line([16, 16, 16, 9], fill=fg, width=3)
    elif kind == "mc":
        # isometric cube
        d.polygon([(16, 5), (27, 11), (16, 17), (5, 11)], fill=fg)
        d.polygon([(5, 11), (16, 17), (16, 27), (5, 21)], fill=rgba(t["accent"]))
        d.polygon([(27, 11), (16, 17), (16, 27), (27, 21)], fill=rgba(t["fg"], 170))
    elif kind == "tennis":
        d.ellipse([6, 6, 26, 26], outline=fg, width=2)
        d.arc([6, 6, 26, 26], start=210, end=330, fill=fg, width=2)
        d.arc([6, 6, 26, 26], start=30, end=150, fill=fg, width=2)
    elif kind == "boxing":
        d.ellipse([6, 8, 20, 22], fill=fg)
        d.rounded_rectangle([14, 10, 26, 20], radius=5, fill=fg)
        d.line([10, 18, 10, 26], fill=rgba(t["accent"]), width=3)
    elif kind == "photo":
        d.rounded_rectangle([5, 8, 27, 24], radius=3, outline=fg, width=2)
        d.ellipse([9, 12, 14, 17], fill=fg)
        d.polygon([(8, 23), (16, 15), (22, 23)], fill=fg)
    elif kind == "friends":
        d.ellipse([8, 8, 16, 16], fill=fg)
        d.ellipse([16, 10, 23, 17], fill=rgba(t["accent"]))
        d.pieslice([5, 15, 19, 29], start=180, end=360, fill=fg)
        d.pieslice([14, 17, 26, 29], start=180, end=360, fill=rgba(t["accent"]))
    elif kind == "theme":
        d.ellipse([6, 6, 26, 26], fill=fg)
        d.pieslice([6, 6, 26, 26], start=90, end=270, fill=rgba(t["accent"]))
    elif kind == "settings":
        d.ellipse([12, 12, 20, 20], outline=fg, width=2)
        for i in range(8):
            a = i * math.pi / 4
            x1, y1 = 16 + 9 * math.cos(a), 16 + 9 * math.sin(a)
            x2, y2 = 16 + 13 * math.cos(a), 16 + 13 * math.sin(a)
            d.line([x1, y1, x2, y2], fill=fg, width=3)
    return img


def tablet_frame(theme_key):
    t = THEMES[theme_key]
    w, h = 256, 160
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([0, 0, w - 1, h - 1], radius=18, fill=rgba(t["bg"], 240))
    d.rounded_rectangle([6, 6, w - 7, h - 7], radius=14, outline=rgba(t["fg"], 200), width=2)
    # camera notch
    d.rounded_rectangle([w // 2 - 14, 2, w // 2 + 14, 8], radius=3, fill=rgba(t["accent"]))
    # home indicator
    d.rounded_rectangle([w // 2 - 26, h - 10, w // 2 + 26, h - 6], radius=2, fill=rgba(t["fg"], 140))
    return img


def mirror_frame():
    w, h = 64, 96
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([0, 0, w - 1, h - 1], radius=10, fill=(0, 0, 0, 160),
                        outline=(255, 255, 255, 200), width=2)
    d.line([8, h - 6, w - 8, h - 6], fill=(255, 255, 255, 90), width=1)
    return img


def backrooms_wall():
    return noise_tile(64, (196, 173, 94), 12, seed_of("backrooms_wall"), blotch=40)


def backrooms_floor():
    img = noise_tile(64, (128, 118, 96), 16, seed_of("backrooms_floor"), blotch=25)
    d = ImageDraw.Draw(img)
    for i in range(0, 64, 16):                      # carpet tile seams
        d.line([i, 0, i, 63], fill=(112, 104, 84), width=1)
        d.line([0, i, 63, i], fill=(112, 104, 84), width=1)
    return img


def chaser_skin():
    """The chaser: tall, featureless, wrong. Dark silhouette with two hot eyes."""
    s = 64
    img = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse([18, 4, 46, 34], fill=(18, 16, 14, 255))      # head
    d.rectangle([22, 30, 42, 62], fill=(18, 16, 14, 255))   # body
    d.ellipse([24, 16, 30, 22], fill=(255, 236, 160, 255))  # eyes
    d.ellipse([34, 16, 40, 22], fill=(255, 236, 160, 255))
    return img


def skeleton_joint():
    s = 8
    img = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse([0, 0, s - 1, s - 1], fill=(90, 220, 255, 255))
    return img


def skeleton_bone():
    w, h = 16, 4
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([0, 1, w - 1, h - 2], fill=(90, 220, 255, 210))
    return img


def icon_512():
    """Mod icon: Quest-ish dark glass, glowing 'L' + VR ring."""
    s = 512
    img = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # background gradient
    for y in range(s):
        k = y / s
        c = (int(8 + 14 * k), int(12 + 20 * k), int(26 + 44 * k), 255)
        d.line([0, y, s, y], fill=c)
    d.rounded_rectangle([8, 8, s - 9, s - 9], radius=96, outline=(90, 169, 255, 255), width=10)
    d.rounded_rectangle([40, 40, s - 41, s - 41], radius=72, outline=(169, 107, 255, 160), width=4)
    # 'L'
    d.rounded_rectangle([150, 130, 200, 360], radius=18, fill=(245, 245, 245, 255))
    d.rounded_rectangle([150, 310, 330, 360], radius=18, fill=(245, 245, 245, 255))
    # VR ring
    d.arc([250, 200, 420, 370], start=-60, end=140, fill=(90, 169, 255, 255), width=14)
    d.ellipse([356, 118, 404, 166], fill=(169, 107, 255, 255))
    return img


def main():
    manifest: dict = {}

    # ---- GUI panels, one per theme
    for key in THEMES:
        save(rounded_panel((256, 180), 14, THEMES[key]["bg"], THEMES[key]["fg"]),
             "gui", f"panel_{key}", manifest)
        save(rounded_panel((64, 64), 12, THEMES[key]["bg"], THEMES[key]["accent"], alpha=220),
             "gui", f"tile_{key}", manifest)
        save(badge(key), "gui", f"vr_badge_{key}", manifest)
        save(tablet_frame(key), "gui", f"tablet_{key}", manifest)
        for kind in ("youtube", "google", "mc", "tennis", "boxing",
                     "photo", "friends", "theme", "settings"):
            save(dock_icon(kind, key), "gui", f"icon_{kind}_{key}", manifest)

    save(mirror_frame(), "gui", "mirror_frame", manifest)
    save(skeleton_joint(), "gui", "skeleton_joint", manifest)
    save(skeleton_bone(), "gui", "skeleton_bone", manifest)

    # ---- world / entity
    save(backrooms_wall(), "block", "backrooms_wall", manifest)
    save(backrooms_floor(), "block", "backrooms_floor", manifest)
    save(chaser_skin(), "entity", "chaser", manifest)
    save(badge("horizon"), "item", "vr_badge", manifest)   # canonical default badge

    # ---- mod icon
    icon_path = os.path.join(ASSETS, "icon.png")
    ensure(icon_path)
    icon_512().save(icon_path, "PNG", optimize=True)
    manifest["icon.png"] = {"w": 512, "h": 512, "generated": True}

    # ---- manifest (runtime validation + Modrinth checklist)
    mpath = os.path.join(TEX, "textures.json")
    ensure(mpath)
    with open(mpath, "w", encoding="utf-8") as f:
        json.dump({"generated_by": "tools/gen_textures.py",
                   "themes": list(THEMES), "files": manifest}, f, indent=2)

    print(f"wrote {len(manifest)} textures -> {TEX}")


if __name__ == "__main__":
    main()
