#!/usr/bin/env python3
"""Generate crisp Google Play Store assets (512x512 icon, 1024x500 feature graphic, and framed 1080x1920 screenshots)."""

import math
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent
APP_ROOT = ROOT.parent
RAW = ROOT / "raw"
OUT = ROOT / "play"
OUT.mkdir(parents=True, exist_ok=True)

FONT_DISPLAY = str(APP_ROOT / "app/src/main/res/font/playfair_display.ttf")
FONT_UI = str(APP_ROOT / "app/src/main/res/font/jakarta_sans.ttf")

SLATE = (26, 30, 41, 255)
SLATE_LIGHT = (39, 45, 62, 255)
PARCHMENT = (243, 235, 221, 255)
IVORY = (251, 247, 238, 255)
INK = (30, 27, 24, 255)
MUTED = (102, 93, 82, 255)
CRIMSON = (180, 40, 46, 255)
CRIMSON_DARK = (138, 28, 34, 255)
BRASS = (194, 135, 37, 255)
BRASS_LIGHT = (241, 217, 164, 255)
EMERALD = (33, 91, 72, 255)


def f_disp(size: int) -> ImageFont.FreeTypeFont:
    font = ImageFont.truetype(FONT_DISPLAY, size=size)
    try:
        font.set_variation_by_axes([700])
    except Exception:
        pass
    return font


def f_ui(size: int, weight: int = 600) -> ImageFont.FreeTypeFont:
    font = ImageFont.truetype(FONT_UI, size=size)
    try:
        font.set_variation_by_axes([weight])
    except Exception:
        pass
    return font


def draw_wax_seal(draw: ImageDraw.ImageDraw, cx: int, cy: int, r: int, color=CRIMSON):
    pts = []
    lobes = 16
    for i in range(lobes * 4):
        a = 2 * math.pi * i / (lobes * 4)
        rad = r * (0.93 + 0.07 * math.sin(a * lobes))
        pts.append((cx + math.cos(a) * rad, cy + math.sin(a) * rad))
    draw.polygon(pts, fill=color, outline=CRIMSON_DARK)
    draw.ellipse((cx - int(r * 0.72), cy - int(r * 0.72), cx + int(r * 0.72), cy + int(r * 0.72)),
                 outline=BRASS_LIGHT, width=max(2, r // 18))


def make_icon() -> None:
    size = 512
    img = Image.new("RGBA", (size, size), SLATE)
    draw = ImageDraw.Draw(img)

    # Diagonal midnight desk sheen
    draw.polygon([(0, 0), (size, 0), (size, 250), (0, 155)], fill=SLATE_LIGHT)

    # Soft crimson + brass glow behind case card
    glow = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse((70, 70, 442, 442), fill=(194, 135, 37, 70))
    glow = glow.filter(ImageFilter.GaussianBlur(42))
    img.alpha_composite(glow)
    draw = ImageDraw.Draw(img)

    # Ivory grid card (3x3 mystery floorplan)
    pad = 84
    draw.rounded_rectangle((pad + 6, pad + 10, size - pad + 6, size - pad + 10), radius=34, fill=(12, 14, 20, 180))
    draw.rounded_rectangle((pad, pad, size - pad, size - pad), radius=34, fill=IVORY, outline=INK, width=8)

    # Colored room quads inside grid
    gx0, gy0, gx1, gy1 = pad + 26, pad + 26, size - pad - 26, size - pad - 26
    gw = (gx1 - gx0) // 3
    room_cols = [
        (226, 236, 228, 255), (242, 225, 225, 255), (242, 225, 225, 255),
        (226, 236, 228, 255), (243, 232, 208, 255), (223, 234, 238, 255),
        (234, 227, 240, 255), (243, 232, 208, 255), (223, 234, 238, 255),
    ]
    for r in range(3):
        for c in range(3):
            x0, y0 = gx0 + c * gw, gy0 + r * gw
            draw.rectangle((x0, y0, x0 + gw, y0 + gw), fill=room_cols[r * 3 + c])

    # Hairline grid
    for i in range(1, 3):
        draw.line((gx0 + i * gw, gy0, gx0 + i * gw, gy1), fill=(208, 196, 176, 255), width=3)
        draw.line((gx0, gy0 + i * gw, gx1, gy0 + i * gw), fill=(208, 196, 176, 255), width=3)

    # Thick room walls
    draw.rectangle((gx0, gy0, gx1, gy1), outline=INK, width=6)
    draw.line((gx0 + gw, gy0, gx0 + gw, gy0 + 2 * gw), fill=INK, width=7)
    draw.line((gx0, gy0 + 2 * gw, gx0 + gw, gy0 + 2 * gw), fill=INK, width=7)
    draw.line((gx0 + gw, gy0 + gw, gx1, gy0 + gw), fill=INK, width=7)
    draw.line((gx0 + 2 * gw, gy0 + gw, gx0 + 2 * gw, gy1), fill=INK, width=7)

    # Elimination X marks
    def draw_x(rc, cc):
        cx = gx0 + cc * gw + gw // 2
        cy = gy0 + rc * gw + gw // 2
        d = 20
        draw.line((cx - d, cy - d, cx + d, cy + d), fill=MUTED, width=7)
        draw.line((cx + d, cy - d, cx - d, cy + d), fill=MUTED, width=7)

    draw_x(0, 0)
    draw_x(1, 2)
    draw_x(2, 0)

    # Emerald suspect token (top-left room row 1 col 0)
    sx, sy = gx0 + gw // 2, gy0 + gw + gw // 2
    draw.ellipse((sx - 30, sy - 30, sx + 30, sy + 30), fill=EMERALD, outline=INK, width=4)
    draw.text((sx - 12, sy - 19), "V", font=f_disp(32), fill=IVORY)

    # Crimson wax seal / magnifying glass badge on bottom-right
    draw_wax_seal(draw, 358, 358, 76, color=CRIMSON)
    # Magnifying glass inside seal
    draw.ellipse((324, 322, 376, 374), outline=IVORY, width=10)
    draw.line((369, 367, 396, 394), fill=BRASS_LIGHT, width=12)

    out_path = OUT / "icon_512.png"
    img.convert("RGB").save(out_path, "PNG")
    print("Wrote", out_path)


def make_feature_graphic() -> None:
    w, h = 1024, 500
    img = Image.new("RGBA", (w, h), SLATE)
    draw = ImageDraw.Draw(img)

    draw.polygon([(0, 0), (w, 0), (w, 220), (0, 360)], fill=SLATE_LIGHT)
    draw.rectangle((0, 0, w, 10), fill=CRIMSON)

    glow = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse((610, 40, 1040, 470), fill=(194, 135, 37, 72))
    glow = glow.filter(ImageFilter.GaussianBlur(55))
    img.alpha_composite(glow)
    draw = ImageDraw.Draw(img)

    draw.text((64, 72), "MURDER SUDOKU · LOGIC PUZZLES", font=f_ui(22, 700), fill=BRASS_LIGHT)
    draw.text((64, 108), "CLUE FILES", font=f_disp(92), fill=IVORY)
    draw.text((64, 224), "Read the Clues · Place the Suspects", font=f_ui(28, 600), fill=PARCHMENT)
    draw.text((64, 264), "Unmask the Killer with Pure Deduction", font=f_ui(24, 500), fill=(196, 188, 174, 255))

    pills = ["125 MYSTERIES", "DAILY CASE", "100% AD-FREE", "OFFLINE"]
    px = 64
    for p in pills:
        bbox = draw.textbbox((0, 0), p, font=f_ui(17, 700))
        pw = (bbox[2] - bbox[0]) + 26
        draw.rounded_rectangle((px, 344, px + pw, 386), radius=10, fill=(39, 45, 62, 255), outline=BRASS, width=2)
        draw.text((px + 13, 354), p, font=f_ui(17, 700), fill=IVORY)
        px += pw + 10

    # Mini parchment case card on the right
    rx0, ry0, rx1, ry1 = 650, 60, 966, 440
    draw.rounded_rectangle((rx0, ry0, rx1, ry1), radius=22, fill=IVORY, outline=BRASS, width=3)
    draw.text((rx0 + 24, ry0 + 18), "CASE 01 · ASHFORD", font=f_ui(16, 700), fill=CRIMSON)
    gx0, gy0 = rx0 + 28, ry0 + 56
    gw = 65
    tints = [(226, 236, 228, 255), (242, 225, 225, 255), (243, 232, 208, 255), (223, 234, 238, 255)]
    for r in range(4):
        for c in range(4):
            x0, y0 = gx0 + c * gw, gy0 + r * gw
            draw.rectangle((x0, y0, x0 + gw, y0 + gw), fill=tints[(r // 2) * 2 + (c // 2)])
            draw.rectangle((x0, y0, x0 + gw, y0 + gw), outline=(216, 204, 182, 255), width=2)
    draw.rectangle((gx0, gy0, gx0 + 4 * gw, gy0 + 4 * gw), outline=INK, width=4)
    draw.line((gx0 + 2 * gw, gy0, gx0 + 2 * gw, gy0 + 4 * gw), fill=INK, width=5)
    draw.line((gx0, gy0 + 2 * gw, gx0 + 4 * gw, gy0 + 2 * gw), fill=INK, width=5)

    # Suspect tokens + wax seal
    for (r, c, col, ch) in [(0, 1, EMERALD, "V"), (1, 3, BRASS, "B"), (2, 0, SLATE, "E"), (3, 2, CRIMSON, "M")]:
        cx = gx0 + c * gw + gw // 2
        cy = gy0 + r * gw + gw // 2
        draw.ellipse((cx - 21, cy - 21, cx + 21, cy + 21), fill=col, outline=INK, width=3)
        draw.text((cx - 9, cy - 15), ch, font=f_disp(24), fill=IVORY)

    draw_wax_seal(draw, rx1 - 36, ry1 - 36, 46, color=CRIMSON)
    draw.text((rx1 - 63, ry1 - 46), "SOLVED", font=f_ui(14, 700), fill=IVORY)

    out_path = OUT / "feature_1024x500.png"
    img.convert("RGB").save(out_path, "PNG")
    print("Wrote", out_path)


def make_framed_screenshots() -> None:
    specs = [
        ("01_home.png", "DAILY MYSTERY & 5 PACKS", "125 Logic Mysteries", "Daily streaks · 100% ad-free · Offline"),
        ("02_game_board.png", "PURE DEDUCTION", "Place Every Suspect", "1 per row, column & room — zero guessing"),
        ("03_game_clues.png", "INTERACTIVE EVIDENCE", "Tap Clues as You Solve", "Smart hints · Notes · Auto-mark ×"),
        ("04_pack_cases.png", "5 THEMED CASE PACKS", "Rookie to Inspector", "4×4, 5×5 & 6×6 crime-scene floor plans"),
        ("05_shop.png", "NO SUBSCRIPTIONS", "One-Time Unlocks Only", "Start free with 25 Ashford Manor cases"),
    ]
    w, h = 1080, 1920
    for raw_name, kicker, headline, sub in specs:
        src = RAW / raw_name
        if not src.exists():
            print("Skipping missing", src)
            continue
        canvas = Image.new("RGBA", (w, h), SLATE)
        draw = ImageDraw.Draw(canvas)
        draw.polygon([(0, 0), (w, 0), (w, 460), (0, 620)], fill=SLATE_LIGHT)
        draw.rectangle((0, 0, w, 12), fill=CRIMSON)

        # Centered header text
        for text, font, col, y in [
            (kicker, f_ui(26, 700), BRASS_LIGHT, 74),
            (headline, f_disp(68), IVORY, 120),
            (sub, f_ui(30, 500), PARCHMENT, 214),
        ]:
            bb = draw.textbbox((0, 0), text, font=font)
            tw = bb[2] - bb[0]
            draw.text(((w - tw) // 2, y), text, font=font, fill=col)

        # Phone bezel frame
        shot = Image.open(src).convert("RGBA")
        target_w = 820
        target_h = int(shot.height * (target_w / shot.width))
        if target_h > 1540:
            target_h = 1540
            target_w = int(shot.width * (target_h / shot.height))
        shot = shot.resize((target_w, target_h), Image.Resampling.LANCZOS)

        fx0 = (w - target_w) // 2
        fy0 = 310
        bezel = 16
        draw.rounded_rectangle(
            (fx0 - bezel, fy0 - bezel, fx0 + target_w + bezel, fy0 + target_h + bezel),
            radius=44,
            fill=INK,
            outline=BRASS,
            width=4,
        )
        mask = Image.new("L", (target_w, target_h), 0)
        ImageDraw.Draw(mask).rounded_rectangle((0, 0, target_w, target_h), radius=30, fill=255)
        canvas.paste(shot, (fx0, fy0), mask)

        out_path = OUT / f"shot_{raw_name}"
        canvas.convert("RGB").save(out_path, "PNG")
        print("Wrote", out_path)


if __name__ == "__main__":
    make_icon()
    make_feature_graphic()
    make_framed_screenshots()
