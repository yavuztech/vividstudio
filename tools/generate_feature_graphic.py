from __future__ import annotations

import os
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont


def _load_font(size: int) -> ImageFont.FreeTypeFont | ImageFont.ImageFont:
    candidates = [
        "/System/Library/Fonts/SFNSDisplay.ttf",
        "/System/Library/Fonts/Supplemental/Arial Bold.ttf",
        "/System/Library/Fonts/Supplemental/Arial.ttf",
    ]
    for path in candidates:
        try:
            return ImageFont.truetype(path, size=size)
        except Exception:
            continue
    return ImageFont.load_default()


def main() -> None:
    width, height = 1024, 500

    img = Image.new("RGB", (width, height), (10, 14, 24))
    draw = ImageDraw.Draw(img)

    # Background gradient
    for y in range(height):
        t = y / (height - 1)
        r = int(10 + (26 - 10) * t)
        g = int(14 + (33 - 14) * t)
        b = int(24 + (60 - 24) * t)
        draw.line([(0, y), (width, y)], fill=(r, g, b))

    # Radial glow
    base = img.convert("RGBA")
    glow = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    glow_draw = ImageDraw.Draw(glow)

    center = (int(width * 0.82), int(height * 0.25))
    max_radius = int(min(width, height) * 0.75)
    for radius in range(max_radius, 0, -6):
        alpha = int(120 * (1 - radius / max_radius) ** 1.8)
        glow_draw.ellipse(
            [
                center[0] - radius,
                center[1] - radius,
                center[0] + radius,
                center[1] + radius,
            ],
            fill=(88, 180, 255, alpha),
        )

    img = Image.alpha_composite(base, glow).convert("RGB")
    draw = ImageDraw.Draw(img)

    # Diagonal subtle stripes
    stripe = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    stripe_draw = ImageDraw.Draw(stripe)
    for x in range(-height, width, 44):
        stripe_draw.polygon(
            [(x, 0), (x + 18, 0), (x + height + 18, height), (x + height, height)],
            fill=(255, 255, 255, 18),
        )

    img = Image.alpha_composite(img.convert("RGBA"), stripe).convert("RGB")
    draw = ImageDraw.Draw(img)

    # Fonts
    title_font = _load_font(56)
    sub_font = _load_font(26)
    chip_font = _load_font(20)

    # Right-side card
    card_x0, card_y0 = 610, 95
    card_x1, card_y1 = 980, 405
    card_radius = 32

    shadow = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    shadow_draw = ImageDraw.Draw(shadow)
    shadow_draw.rounded_rectangle(
        [card_x0 + 10, card_y0 + 14, card_x1 + 10, card_y1 + 14],
        radius=card_radius,
        fill=(0, 0, 0, 70),
    )
    img = Image.alpha_composite(img.convert("RGBA"), shadow).convert("RGB")
    draw = ImageDraw.Draw(img)

    card = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    card_draw = ImageDraw.Draw(card)
    card_draw.rounded_rectangle(
        [card_x0, card_y0, card_x1, card_y1],
        radius=card_radius,
        fill=(18, 24, 40, 220),
        outline=(255, 255, 255, 36),
        width=2,
    )
    img = Image.alpha_composite(img.convert("RGBA"), card).convert("RGB")
    draw = ImageDraw.Draw(img)

    # Camera illustration
    cx, cy = 795, 250
    body_w, body_h = 260, 150
    body = [cx - body_w // 2, cy - body_h // 2, cx + body_w // 2, cy + body_h // 2]
    draw.rounded_rectangle(body, radius=24, outline=(220, 238, 255), width=6)

    bump = [cx - 70, body[1] - 32, cx + 70, body[1] + 10]
    draw.rounded_rectangle(bump, radius=16, outline=(220, 238, 255), width=6)

    lens_r = 56
    draw.ellipse([cx - lens_r, cy - lens_r, cx + lens_r, cy + lens_r], outline=(88, 180, 255), width=8)
    inner_r = 34
    draw.ellipse([cx - inner_r, cy - inner_r, cx + inner_r, cy + inner_r], outline=(88, 180, 255), width=4)

    v_points = [(cx - 22, cy - 6), (cx, cy + 20), (cx + 22, cy - 6)]
    draw.line(v_points, fill=(255, 255, 255), width=8, joint="curve")

    for sx, sy in [(920, 155), (940, 175), (910, 190)]:
        draw.ellipse([sx - 3, sy - 3, sx + 3, sy + 3], fill=(255, 255, 255))

    # Left text
    margin_x = 70
    x, y = margin_x, 140

    title = "VividStudio"
    subtitle = "Photo Editor"
    tagline = "Filters • Crop/Rotate • Collage • Export"

    draw.text((x + 2, y + 3), title, fill=(0, 0, 0, 120), font=title_font)
    draw.text((x, y), title, fill=(255, 255, 255), font=title_font)

    y2 = y + 66
    draw.text((x, y2), subtitle, fill=(190, 220, 255), font=sub_font)

    y3 = y2 + 46
    draw.text((x, y3), tagline, fill=(220, 238, 255), font=chip_font)

    out_dir = Path("store-assets")
    out_dir.mkdir(parents=True, exist_ok=True)
    out_path = out_dir / "feature-graphic-1024x500.png"

    img.save(out_path, format="PNG", optimize=True)

    size = os.path.getsize(out_path)
    print(f"Wrote {out_path} ({size} bytes)")


if __name__ == "__main__":
    main()
