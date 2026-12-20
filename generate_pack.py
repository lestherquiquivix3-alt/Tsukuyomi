import json
import math
import os
import zipfile
from PIL import Image, ImageDraw

ROOT = "build_rp"

def ensure_dir(path):
    os.makedirs(path, exist_ok=True)

def write_json(path, data):
    ensure_dir(os.path.dirname(path))
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2)

def draw_sharingan_eye(img, cx, cy, radius, tomoe_count=3, angle_offset=0.0):
    px = img.load()
    w, h = img.size
    for y in range(max(0, int(cy - radius - 2)), min(h, int(cy + radius + 3))):
        for x in range(max(0, int(cx - radius - 2)), min(w, int(cx + radius + 3))):
            dx = x - cx
            dy = y - cy
            d = math.hypot(dx, dy)
            if d <= radius + 0.6:
                if d >= radius - 0.8:
                    px[x, y] = (15, 3, 6, 255)
                elif d <= radius * 0.28:
                    px[x, y] = (0, 0, 0, 255)
                elif abs(d - radius * 0.58) <= 0.65:
                    px[x, y] = (35, 0, 5, 255)
                else:
                    px[x, y] = (230, 20, 38, 255)
    # Tomoe dots around ring
    ring_r = radius * 0.58
    for i in range(tomoe_count):
        ang = angle_offset + i * (2 * math.pi / tomoe_count)
        tx = int(round(cx + math.cos(ang) * ring_r))
        ty = int(round(cy + math.sin(ang) * ring_r))
        if 0 <= tx < w and 0 <= ty < h:
            px[tx, ty] = (0, 0, 0, 255)
        tx2 = int(round(cx + math.cos(ang + 0.28) * (ring_r + 0.3)))
        ty2 = int(round(cy + math.sin(ang + 0.28) * (ring_r + 0.3)))
        if 0 <= tx2 < w and 0 <= ty2 < h:
            px[tx2, ty2] = (10, 0, 2, 255)

def build_sword_texture(out_path):
    ensure_dir(os.path.dirname(out_path))
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    px = img.load()

    # Handle (bottom-left diagonal)
    for t in range(3, 10):
        x, y = t, 31 - t
        px[x, y] = (24, 10, 14, 255)
        px[x + 1, y] = (145, 16, 32, 255) if t % 2 == 0 else (38, 12, 18, 255)
        px[x, y - 1] = (145, 16, 32, 255) if t % 2 == 1 else (38, 12, 18, 255)

    # Crimson pommel orb
    for dx in range(-1, 2):
        for dy in range(-1, 2):
            if abs(dx) + abs(dy) <= 1:
                px[2 + dx, 29 + dy] = (210, 20, 40, 255)
    px[2, 29] = (255, 110, 120, 255)

    # Winged dark-obsidian & gold-crimson crossguard (tsuba)
    for i in range(-5, 6):
        gx = 10 + i
        gy = 21 + i
        if 0 <= gx < 32 and 0 <= gy < 32:
            px[gx, gy] = (20, 8, 12, 255)
            if 0 <= gx + 1 < 32:
                px[gx + 1, gy] = (180, 22, 42, 255) if abs(i) > 2 else (215, 165, 65, 255)
            if 0 <= gy - 1 < 32:
                px[gx, gy - 1] = (180, 22, 42, 255) if abs(i) > 2 else (215, 165, 65, 255)
        # Flared demon guard tips
        if abs(i) in (4, 5) and 0 <= gx - 1 < 32 and 0 <= gy - 1 < 32:
            px[gx - 1, gy - 1] = (255, 40, 60, 255)

    # Broad unique crimson-obsidian blade
    for t in range(11, 29):
        cx, cy = t, 31 - t
        width = 3 if t < 25 else max(1, 29 - t)
        for off in range(-width, width + 1):
            bx = cx + off
            by = cy + off
            if not (0 <= bx < 32 and 0 <= by < 32):
                continue
            if abs(off) == width:
                # Glowing crimson edge & dark spine
                px[bx, by] = (240, 30, 52, 255) if off > 0 else (30, 12, 18, 255)
            elif abs(off) == width - 1:
                px[bx, by] = (150, 14, 30, 255) if off > 0 else (58, 18, 28, 255)
            else:
                # Dark engraved blade core
                px[bx, by] = (44, 10, 18, 255)

    # Razor tip glow
    px[29, 2] = (255, 85, 100, 255)
    px[30, 1] = (255, 160, 170, 255)

    # 3 Engraved Sharingan eyes along the front center of the blade
    draw_sharingan_eye(img, 14, 17, 2.2, 3, 0.2)
    draw_sharingan_eye(img, 19, 12, 2.2, 3, 1.2)
    draw_sharingan_eye(img, 24, 7, 2.0, 3, 2.2)

    img.save(out_path)

def build_sharingan_moon(out_path):
    ensure_dir(os.path.dirname(out_path))
    size = 64
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = img.load()
    cx = cy = 31.5
    max_r = 29.0

    for y in range(size):
        for x in range(size):
            dx, dy = x - cx, y - cy
            d = math.hypot(dx, dy)
            if d <= max_r:
                # Soft glowing rim + blood moon shading
                fade = d / max_r
                crater = (math.sin(x * 0.45) * math.cos(y * 0.45)) * 18
                r = int(max(90, min(255, 245 - fade * 85 + crater)))
                g = int(max(0, 18 - fade * 12))
                b = int(max(0, 28 - fade * 15))
                alpha = 255 if d <= max_r - 1.5 else int(255 * (max_r - d) / 1.5)
                px[x, y] = (r, g, b, max(0, alpha))

                # Dark outer eye ring, inner tomoe ring, pupil
                if 24.5 <= d <= 26.5:
                    px[x, y] = (20, 0, 4, 255)
                elif 15.2 <= d <= 16.5:
                    px[x, y] = (30, 0, 5, 255)
                elif d <= 5.2:
                    px[x, y] = (5, 0, 2, 255)

    # 3 curved comma tomoe on the inner ring
    draw = ImageDraw.Draw(img)
    for i in range(3):
        ang = i * (2 * math.pi / 3) - math.pi / 2
        tx = cx + math.cos(ang) * 15.8
        ty = cy + math.sin(ang) * 15.8
        draw.ellipse((tx - 3.6, ty - 3.6, tx + 3.6, ty + 3.6), fill=(5, 0, 2, 255))
        # Comma tail
        tail_ang = ang + 0.42
        mx = cx + math.cos(tail_ang) * 17.5
        my = cy + math.sin(tail_ang) * 17.5
        draw.polygon([
            (tx + math.cos(ang) * 2.2, ty + math.sin(ang) * 2.2),
            (tx - math.cos(ang) * 2.2, ty - math.sin(ang) * 2.2),
            (mx, my)
        ], fill=(5, 0, 2, 255))

    img.save(out_path)

def build_mangekyo(out_path):
    ensure_dir(os.path.dirname(out_path))
    size = 64
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = img.load()
    cx = cy = 31.5
    max_r = 29.0

    for y in range(size):
        for x in range(size):
            dx, dy = x - cx, y - cy
            d = math.hypot(dx, dy)
            if d > max_r:
                continue
            ang = math.atan2(dy, dx)
            # Base crimson eye
            r = int(235 - (d / max_r) * 70)
            px[x, y] = (r, 12, 24, 255)

            # Outer dark rim
            if d >= max_r - 2.3:
                px[x, y] = (12, 0, 4, 255)
                continue

            # Itachi-style 3 curved blades
            blade = False
            for k in range(3):
                base_a = k * (2 * math.pi / 3) - math.pi / 2
                # Spiral curve offset with radius
                curve_a = base_a + (d / max_r) * 0.95
                diff = math.atan2(math.sin(ang - curve_a), math.cos(ang - curve_a))
                width_rad = 0.42 * (1.0 - 0.35 * (d / max_r))
                if abs(diff) < width_rad and 3.5 <= d <= max_r - 2.0:
                    blade = True
            if blade:
                px[x, y] = (8, 0, 3, 255)

            # Red center pupil ring + black dot
            if 2.2 < d <= 4.6:
                px[x, y] = (230, 20, 35, 255)
            elif d <= 2.2:
                px[x, y] = (8, 0, 3, 255)

    img.save(out_path)

def build_crimson_aura(out_path):
    ensure_dir(os.path.dirname(out_path))
    size = 32
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = img.load()
    cx = cy = 15.5
    for y in range(size):
        for x in range(size):
            dx, dy = x - cx, y - cy
            d = math.hypot(dx, dy)
            ang = math.atan2(dy, dx)
            wave = math.sin(ang * 3 + d * 0.55)
            if 4.0 <= d <= 14.0 and wave > 0.05:
                intensity = int(170 + 85 * wave)
                px[x, y] = (min(255, intensity), 15, 35, int(230 * (1.0 - abs(d - 9.0) / 7.0)))
    draw_sharingan_eye(img, 15.5, 15.5, 4.2, 3, 0.4)
    img.save(out_path)

def main():
    ns = "tsukuyomi"
    write_json(f"{ROOT}/pack.mcmeta", {
        "pack": {
            "pack_format": 75,
            "min_format": 75,
            "max_format": 75,
            "description": "Tsukuyomi Weapon & Sharingan Textures (1.21.11)"
        }
    })

    textures_dir = f"{ROOT}/assets/{ns}/textures/item"
    build_sword_texture(f"{textures_dir}/tsukuyomi_sword.png")
    build_sharingan_moon(f"{textures_dir}/sharingan_moon.png")
    build_mangekyo(f"{textures_dir}/mangekyo_sharingan.png")
    build_crimson_aura(f"{textures_dir}/crimson_aura.png")

    # 1.21.4+ / 1.21.11 item definitions + models
    write_json(f"{ROOT}/assets/{ns}/items/tsukuyomi_sword.json", {
        "model": {"type": "minecraft:model", "model": f"{ns}:item/tsukuyomi_sword"}
    })
    write_json(f"{ROOT}/assets/{ns}/models/item/tsukuyomi_sword.json", {
        "parent": "minecraft:item/handheld",
        "textures": {"layer0": f"{ns}:item/tsukuyomi_sword"},
        "display": {
            "thirdperson_righthand": {
                "rotation": [0, -90, 55],
                "translation": [0, 5.2, 0.5],
                "scale": [1.18, 1.18, 1.0]
            },
            "thirdperson_lefthand": {
                "rotation": [0, 90, -55],
                "translation": [0, 5.2, 0.5],
                "scale": [1.18, 1.18, 1.0]
            },
            "firstperson_righthand": {
                "rotation": [0, -90, 25],
                "translation": [1.13, 3.6, 1.13],
                "scale": [0.92, 0.92, 0.92]
            },
            "firstperson_lefthand": {
                "rotation": [0, 90, -25],
                "translation": [1.13, 3.6, 1.13],
                "scale": [0.92, 0.92, 0.92]
            }
        }
    })

    for item_name in ("sharingan_moon", "mangekyo_sharingan", "crimson_aura"):
        write_json(f"{ROOT}/assets/{ns}/items/{item_name}.json", {
            "model": {"type": "minecraft:model", "model": f"{ns}:item/{item_name}"}
        })
        write_json(f"{ROOT}/assets/{ns}/models/item/{item_name}.json", {
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"{ns}:item/{item_name}"}
        })

    # Zip pack
    zip_name = "Tsukuyomi-ResourcePack-1.21.11.zip"
    with zipfile.ZipFile(zip_name, "w", zipfile.ZIP_DEFLATED) as zf:
        for folder, _, files in os.walk(ROOT):
            for fn in files:
                full = os.path.join(folder, fn)
                rel = os.path.relpath(full, ROOT)
                zf.write(full, rel)
    print(f"Generated {zip_name} successfully.")

if __name__ == "__main__":
    main()
