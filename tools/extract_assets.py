#!/usr/bin/env python3
"""由 6 張參考 JPG 裁切出 App 資產（唔重繪）。

用法: python3 tools/extract_assets.py
輸出: app/src/main/res/drawable-nodpi/
"""
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "app/src/main/res/drawable-nodpi"
OUT.mkdir(parents=True, exist_ok=True)

HOME = ROOT / "103964035_1796708524675225.jpg"
BATTLE = ROOT / "13215655_1796708551251397.jpg"
STATUS = ROOT / "539947173_1796708537195638.jpg"
TRAIN = ROOT / "564262584_1796708541819716.jpg"
FEED = ROOT / "597959426_1796708532681050.jpg"
CARE = ROOT / "852256673_1796708529184087.jpg"

ICON_TR = [(139, 319, 216, 396), (270, 319, 359, 396), (403, 319, 507, 396), (551, 319, 628, 396)]
ICON_BR = [(144, 788, 214, 867), (276, 788, 356, 867), (413, 788, 492, 867), (555, 788, 621, 867)]


def load(path: Path) -> Image.Image:
    return Image.open(path).convert("RGB")


def luminance(im: Image.Image) -> np.ndarray:
    a = np.asarray(im).astype(np.int32)
    return a[:, :, 0] * 0.299 + a[:, :, 1] * 0.587 + a[:, :, 2] * 0.114


def bbox(im: Image.Image, box, threshold=70):
    region = luminance(im.crop(box))
    ys, xs = np.where(region < threshold)
    return (int(xs.min() + box[0]), int(ys.min() + box[1]),
            int(xs.max() + box[0]), int(ys.max() + box[1]))


def cut(im: Image.Image, box, name, soft=True):
    crop = im.crop(box).convert("RGBA")
    arr = np.asarray(crop).astype(np.int32)
    lum = arr[:, :, 0] * 0.299 + arr[:, :, 1] * 0.587 + arr[:, :, 2] * 0.114
    if soft:
        arr[:, :, 3] = np.clip((118 - lum) * 5, 0, 255).astype(np.uint8)
    else:
        arr[:, :, 3] = np.where(lum < 110, 255, 0).astype(np.uint8)
    Image.fromarray(arr.astype(np.uint8)).save(OUT / name)
    print("wrote", name, crop.size)


def main():
    home = load(HOME)

    for i, box in enumerate(ICON_TR):
        cut(home, box, f"icon_{i}.png")
    for i, box in enumerate(ICON_BR):
        cut(home, box, f"icon_{i + 4}.png")

    home.save(OUT / "shell_bg.png")
    home.crop((560, 420, 600, 460)).save(OUT / "lcd_patch.png")

    sprites = {
        "sprite_idle.png": (HOME, (250, 455, 545, 782)),
        "sprite_eating.png": (FEED, (250, 455, 545, 782)),
        "sprite_punching.png": (TRAIN, (250, 470, 545, 782)),
        "sprite_healing.png": (CARE, (250, 420, 545, 782)),
    }
    for name, (src, box) in sprites.items():
        b = bbox(src, box)
        cut(src, (b[0] - 2, b[1] - 2, b[2] + 2, b[3] + 2), name)

    battle = load(BATTLE)
    left = bbox(battle, (80, 480, 380, 790))
    right = bbox(battle, (430, 480, 720, 790))
    cut(battle, (left[0] - 2, left[1] - 2, left[2] + 2, left[3] + 2), "sprite_battle_left.png")
    cut(battle, (right[0] - 2, right[1] - 2, right[2] + 2, right[3] + 2), "sprite_battle_right.png")

    cut(load(STATUS), (404, 610, 450, 650), "heart.png")

    for name, src in (
        ("deck_a_pressed.png", STATUS),
        ("deck_b_pressed.png", FEED),
        ("deck_c_pressed.png", CARE),
    ):
        load(src).crop((0, 1070, 768, 1340)).save(OUT / name)
        print("wrote", name)


if __name__ == "__main__":
    main()
