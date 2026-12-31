"""生成 STO 课件预置背景（1920x1080 JPEG）。

运行时只读取生成好的图片，不依赖 Python；需要重新调整配色或质感时再运行本脚本：

    python scripts/backgrounds/generate_backgrounds.py

输出：Code/Back/src/main/resources/backgrounds/<theme>-<cover|content>.jpg
"""
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

W, H = 1920, 1080
OUT_DIR = Path(__file__).resolve().parents[2] / "Code" / "Back" / "src" / "main" / "resources" / "backgrounds"

# 与 PptxSlideWriter.THEMES 的顺序一致；只取生成背景需要的颜色。
THEMES = [
    {
        "key": "mist-purple",
        "dark": False,
        "bgFrom": "#EFEAFC",
        "bgTo": "#FFFFFF",
        "ring": "#C9BFE9",
        "glow": "#A78BFA",
        "primary": "#7C6BB0",
        "primarySoft": "#A78BFA",
    },
    {
        "key": "ocean-blue",
        "dark": False,
        "bgFrom": "#E8F0FB",
        "bgTo": "#FFFFFF",
        "ring": "#BBD2EC",
        "glow": "#8FBBE8",
        "primary": "#3F6EA5",
        "primarySoft": "#78A9DA",
    },
    {
        "key": "warm-sand",
        "dark": False,
        "bgFrom": "#FCF1E6",
        "bgTo": "#FFFFFF",
        "ring": "#ECD3BC",
        "glow": "#E8B48F",
        "primary": "#A9633A",
        "primarySoft": "#D99A63",
    },
    {
        "key": "deep-purple",
        "dark": True,
        "bgFrom": "#1B1630",
        "bgTo": "#2B2344",
        "ring": "#4A3C74",
        "glow": "#7B5CE0",
        "primary": "#B9A6FF",
        "primarySoft": "#D0C4FF",
    },
    {
        "key": "deep-blue",
        "dark": True,
        "bgFrom": "#121B2B",
        "bgTo": "#1E2B40",
        "ring": "#2F4767",
        "glow": "#5B8CFF",
        "primary": "#8FB6FF",
        "primarySoft": "#B3CEFF",
    },
    {
        "key": "deep-green",
        "dark": True,
        "bgFrom": "#121E1B",
        "bgTo": "#1C2E29",
        "ring": "#2F4B43",
        "glow": "#4FC0A0",
        "primary": "#8FE0C6",
        "primarySoft": "#B6EFDC",
    },
]


def rgb(value: str) -> np.ndarray:
    value = value.lstrip("#")
    return np.array([int(value[i:i + 2], 16) for i in (0, 2, 4)], dtype=np.float32)


def grid():
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
    return xx / (W - 1), yy / (H - 1)


def linear_base(c1: np.ndarray, c2: np.ndarray, weight_y: float = 0.5) -> np.ndarray:
    """左上到右下的线性渐变；weight_y=1 为纯竖向。"""
    xn, yn = grid()
    t = (xn + yn * weight_y) / (1.0 + weight_y)
    return c1[None, None, :] * (1 - t[..., None]) + c2[None, None, :] * t[..., None]


def blob(img, cx, cy, rx, ry, color, strength, dark=False, rotate_deg=0.0):
    """柔和椭圆光斑：dark 主题用滤色提亮，亮色主题用正常混合染色。"""
    xn, yn = grid()
    dx = xn - cx
    dy = yn - cy
    if rotate_deg:
        rad = np.deg2rad(rotate_deg)
        rx_, ry_ = dx * np.cos(rad) + dy * np.sin(rad), -dx * np.sin(rad) + dy * np.cos(rad)
    else:
        rx_, ry_ = dx, dy
    d = (rx_ / rx) ** 2 + (ry_ / ry) ** 2
    a = (np.exp(-2.2 * d) * strength).astype(np.float32)[..., None]
    c = color[None, None, :]
    if dark:
        return img + (255.0 - img) * (c / 255.0) * a
    return img * (1 - a) + c * a


def dot_grid(img, color, spacing, radius, strength, corner=(1.0, 1.0), dark=False):
    """极淡的点阵纹理，只在一个角落渐显，避免影响正文区域。"""
    mask = Image.new("L", (W, H), 0)
    draw = ImageDraw.Draw(mask)
    r = radius
    for y in range(spacing // 2, H, spacing):
        for x in range(spacing // 2, W, spacing):
            draw.ellipse([x - r, y - r, x + r, y + r], fill=255)
    dots = np.asarray(mask, dtype=np.float32)[..., None] / 255.0
    xn, yn = grid()
    fade = np.clip(1.0 - ((xn - corner[0]) ** 2 + (yn - corner[1]) ** 2) * 1.6, 0.0, 1.0) ** 2
    a = dots * fade[..., None] * strength
    c = color[None, None, :]
    if dark:
        return img + (255.0 - img) * (c / 255.0) * a
    return img * (1 - a) + c * a


def blend_mask(img, mask, color, strength, dark):
    a = mask[..., None] * strength
    c = color[None, None, :]
    if dark:
        return img + (255.0 - img) * (c / 255.0) * a
    return img * (1 - a) + c * a


def corner_rings(img, color, dark, strength=0.10, corner="top-right",
                 radii=(320, 460, 620, 800, 1000, 1220), width=2):
    """角落里的同心弧线，靠近角落清晰、向中心淡出，给大片渐变一点层次。"""
    mask = Image.new("L", (W, H), 0)
    draw = ImageDraw.Draw(mask)
    if corner == "top-right":
        cx, cy = W + 60, -80
    elif corner == "bottom-right":
        cx, cy = W + 60, H + 80
    else:
        cx, cy = -60, H + 80
    for r in radii:
        draw.ellipse([cx - r, cy - r, cx + r, cy + r], outline=255, width=width)
    arr = np.asarray(mask, dtype=np.float32) / 255.0
    xn, yn = grid()
    anchor = {"top-right": (1.0, 0.0), "bottom-right": (1.0, 1.0), "bottom-left": (0.0, 1.0)}[corner]
    dist = np.sqrt((xn - anchor[0]) ** 2 + (yn - anchor[1]) ** 2)
    fade = np.clip(1.0 - dist / 1.15, 0.0, 1.0) ** 1.4
    return blend_mask(img, arr * fade, color, strength, dark)


def wave_lines(img, color, dark, strength=0.06, base=1.0, amplitude=22.0,
               wavelength=430.0, spacing=24, count=7, x_limit=0.62):
    """左下/底部的几条缓波线，像等高线或流线，只作为角落纹理。"""
    mask = Image.new("L", (W, H), 0)
    draw = ImageDraw.Draw(mask)
    right = int(W * x_limit)
    for k in range(count):
        y0 = H * base - k * spacing
        points = []
        for x in range(0, right + 4, 6):
            y = y0 + amplitude * np.sin(2 * np.pi * x / wavelength + k * 0.55)
            points.append((x, int(y)))
        draw.line(points, fill=255, width=2)
    arr = np.asarray(mask, dtype=np.float32) / 255.0
    xn, yn = grid()
    fade_x = np.clip(1.0 - xn / x_limit, 0.0, 1.0) ** 1.25
    fade_y = np.clip((yn - 0.55) / 0.45, 0.0, 1.0) ** 1.1
    return blend_mask(img, arr * fade_x * fade_y, color, strength, dark)


def corner_hatch(img, color, dark, strength=0.04, corner="bottom-left",
                 spacing=30, spread=0.52):
    """角落里的细斜纹，只画在角落附近，避免满屏线条干扰正文。"""
    mask = Image.new("L", (W, H), 0)
    draw = ImageDraw.Draw(mask)
    for x in range(-H, W, spacing):
        draw.line([(x, 0), (x + H, H)], fill=255, width=1)
    arr = np.asarray(mask, dtype=np.float32) / 255.0
    xn, yn = grid()
    anchor = {"top-right": (1.0, 0.0), "bottom-left": (0.0, 1.0),
              "bottom-right": (1.0, 1.0)}[corner]
    dist = np.sqrt((xn - anchor[0]) ** 2 + (yn - anchor[1]) ** 2)
    fade = np.clip(1.0 - dist / spread, 0.0, 1.0) ** 1.6
    return blend_mask(img, arr * fade, color, strength, dark)


def top_bar(img, primary, soft, thickness=8):
    xn, _ = grid()
    bar = xn[..., None]
    c = primary[None, None, :] * (1 - bar) + soft[None, None, :] * bar
    img = img.copy()
    img[:thickness, :, :] = c[:thickness, :, :]
    return img


def vignette(img, strength=0.18):
    xn, yn = grid()
    dist = ((xn - 0.5) ** 2 + (yn - 0.5) ** 2) * 2.2
    factor = 1.0 - np.clip(dist, 0.0, 1.0) * strength
    return img * factor[..., None]


def finish(img, seed):
    img = np.clip(img, 0, 255)
    rng = np.random.default_rng(seed)
    # 轻微颗粒，避免大面积渐变出现 JPEG 色带
    img = img + rng.normal(0.0, 1.25, (H, W, 1)).astype(np.float32)
    return Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGB")


def make_content(theme):
    dark = theme["dark"]
    c_from, c_to = rgb(theme["bgFrom"]), rgb(theme["bgTo"])
    ring, glow = rgb(theme["ring"]), rgb(theme["glow"])
    primary, soft = rgb(theme["primary"]), rgb(theme["primarySoft"])

    if dark:
        img = linear_base(c_from, c_to, 0.6)
        img = blob(img, 0.92, 0.04, 0.62, 0.55, glow, 0.22, dark=True)
        img = blob(img, 0.06, 0.98, 0.55, 0.48, soft, 0.10, dark=True)
        img = blob(img, 0.75, 0.55, 0.50, 0.16, primary, 0.07, dark=True, rotate_deg=-28)
        img = corner_rings(img, primary, True, 0.10, corner="top-right")
        img = wave_lines(img, primary, True, 0.075)
        img = corner_hatch(img, primary, True, 0.035, corner="bottom-left")
        img = dot_grid(img, primary, 54, 1.7, 0.07, corner=(0.95, 0.06), dark=True)
        img = vignette(img, 0.22)
    else:
        img = linear_base(c_from, c_to, 0.85)
        img = blob(img, 0.92, 0.04, 0.68, 0.58, glow, 0.24)
        img = blob(img, 0.05, 1.0, 0.55, 0.46, ring, 0.42)
        img = blob(img, 0.62, 0.02, 0.55, 0.16, soft, 0.10, rotate_deg=-24)
        img = blob(img, 0.25, 0.30, 0.55, 0.45, c_to, 0.72)  # 中间压白，保证卡片/文字干净
        img = corner_rings(img, primary, False, 0.12, corner="top-right")
        img = wave_lines(img, primary, False, 0.06)
        img = corner_hatch(img, primary, False, 0.035, corner="bottom-left")
        img = dot_grid(img, primary, 54, 1.6, 0.10, corner=(0.95, 0.92))
    return top_bar(img, primary, soft, 8)


def make_cover(theme):
    dark = theme["dark"]
    c_from, c_to = rgb(theme["bgFrom"]), rgb(theme["bgTo"])
    ring, glow = rgb(theme["ring"]), rgb(theme["glow"])
    primary, soft = rgb(theme["primary"]), rgb(theme["primarySoft"])

    if dark:
        img = linear_base(c_from, c_to, 0.7)
        img = blob(img, 0.82, 0.18, 0.72, 0.52, glow, 0.48, dark=True)
        img = blob(img, 0.18, 0.95, 0.62, 0.48, soft, 0.24, dark=True)
        img = blob(img, 0.62, 0.72, 0.72, 0.15, glow, 0.18, dark=True, rotate_deg=-26)
        img = blob(img, 0.06, 0.12, 0.38, 0.38, ring, 0.30, dark=True)
        img = corner_rings(img, primary, True, 0.14, corner="top-right",
                           radii=(300, 430, 580, 750, 940, 1150))
        img = wave_lines(img, primary, True, 0.09)
        img = corner_hatch(img, primary, True, 0.04, corner="bottom-left")
        img = dot_grid(img, soft, 58, 1.7, 0.08, corner=(0.88, 0.12), dark=True)
        img = vignette(img, 0.30)
    else:
        img = linear_base(c_from, c_to, 0.75)
        img = blob(img, 0.86, 0.14, 0.74, 0.56, glow, 0.46)
        img = blob(img, 0.12, 0.92, 0.62, 0.50, soft, 0.32)
        img = blob(img, 0.66, 0.70, 0.70, 0.17, primary, 0.10, rotate_deg=-28)
        img = blob(img, 0.98, 0.86, 0.42, 0.42, ring, 0.52)
        img = blob(img, 0.08, 0.08, 0.42, 0.42, soft, 0.14)
        img = corner_rings(img, primary, False, 0.15, corner="top-right",
                           radii=(300, 430, 580, 750, 940, 1150))
        img = wave_lines(img, primary, False, 0.07)
        img = corner_hatch(img, primary, False, 0.04, corner="bottom-left")
        img = dot_grid(img, primary, 58, 1.6, 0.10, corner=(0.90, 0.88))
    return top_bar(img, primary, soft, 8)


def main():
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    for index, theme in enumerate(THEMES):
        for cover in (False, True):
            fn = make_cover if cover else make_content
            image = finish(fn(theme), seed=100 + index * 2 + int(cover))
            name = f"{theme['key']}-{'cover' if cover else 'content'}.jpg"
            path = OUT_DIR / name
            image.save(path, "JPEG", quality=92, optimize=True, progressive=True, subsampling=1)
            print(f"{path}  {path.stat().st_size // 1024} KB")


if __name__ == "__main__":
    main()
