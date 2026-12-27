"""用 Python 标准库生成启动图标 PNG（各密度 mipmap）。

图案：深蓝圆角底 + 2x2 四色方块（O 形四连块）。
用法：python tools/make_icon.py
"""
from __future__ import annotations

import struct
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SIZES = {
    "mipmap-mdpi": 48,
    "mipmap-hdpi": 72,
    "mipmap-xhdpi": 96,
    "mipmap-xxhdpi": 144,
    "mipmap-xxxhdpi": 192,
}

BG_TOP = (17, 28, 51)
BG_BOTTOM = (11, 18, 32)
BORDER = (51, 65, 85)
CELLS = [
    (0.215, 0.215, (34, 211, 238)),   # 左上：青
    (0.545, 0.215, (250, 204, 21)),   # 右上：黄
    (0.215, 0.545, (192, 132, 252)),  # 左下：紫
    (0.545, 0.545, (74, 222, 128)),   # 右下：绿
]


def write_png(path: Path, size: int, pixels: bytearray) -> None:
    """pixels 为 RGBA 原始字节，按行写 PNG。"""
    raw = bytearray()
    stride = size * 4
    for y in range(size):
        raw.append(0)
        raw.extend(pixels[y * stride:(y + 1) * stride])

    def chunk(tag: bytes, data: bytes) -> bytes:
        return (struct.pack(">I", len(data)) + tag + data
                + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF))

    ihdr = struct.pack(">IIBBBBB", size, size, 8, 6, 0, 0, 0)
    png = (b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr)
           + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b""))
    path.write_bytes(png)


def render(size: int, ss: int = 4) -> bytearray:
    # ss 为超采样倍数（抗锯齿）
    w = size * ss
    buf = bytearray(w * w * 4)

    def put(x: int, y: int, r: int, g: int, b: int, a: int = 255) -> None:
        i = (y * w + x) * 4
        buf[i:i + 4] = bytes((r, g, b, a))

    radius = w * 0.20
    border = max(1, w // 64)
    for y in range(w):
        for x in range(w):
            # 圆角矩形遮罩
            dx = max(radius - x, 0, x - (w - 1 - radius))
            dy = max(radius - y, 0, y - (w - 1 - radius))
            inside = dx * dx + dy * dy <= radius * radius
            if not inside:
                continue
            t = y / max(1, w - 1)
            r = int(BG_TOP[0] + (BG_BOTTOM[0] - BG_TOP[0]) * t)
            g = int(BG_TOP[1] + (BG_BOTTOM[1] - BG_TOP[1]) * t)
            b = int(BG_TOP[2] + (BG_BOTTOM[2] - BG_TOP[2]) * t)
            if (x < border or y < border or x >= w - border or y >= w - border):
                r, g, b = BORDER
            put(x, y, r, g, b)

    gap = w * 0.025
    cell_r = w * 0.038
    for cx, cy, color in CELLS:
        x0 = int(w * cx)
        y0 = int(w * cy)
        x1 = int(w * (cx + 0.24))
        y1 = int(w * (cy + 0.24))
        for y in range(max(0, y0 - 1), min(w, y1 + 1)):
            for x in range(max(0, x0 - 1), min(w, x1 + 1)):
                # 方块圆角
                dx = max(x0 + cell_r - x, 0, x - (x1 - cell_r))
                dy = max(y0 + cell_r - y, 0, y - (y1 - cell_r))
                if dx * dx + dy * dy > cell_r * cell_r:
                    continue
                r, g, b = color
                # 内缩 gap 形成缝隙
                if x < x0 + gap or y < y0 + gap or x >= x1 - gap or y >= y1 - gap:
                    r, g, b = BG_BOTTOM
                # 顶部高光
                hi = max(2, int((y1 - y0) * 0.18))
                if y0 + gap <= y < y0 + gap + hi and x0 + gap <= x < x1 - gap:
                    r = min(255, r + 70)
                    g = min(255, g + 70)
                    b = min(255, b + 70)
                put(x, y, r, g, b)

    # 下采样到目标尺寸
    out = bytearray(size * size * 4)
    n = ss * ss
    for y in range(size):
        for x in range(size):
            ar = ag = ab = aa = 0
            for sy in range(ss):
                row = (y * ss + sy) * w
                for sx in range(ss):
                    i = (row + x * ss + sx) * 4
                    ar += buf[i]
                    ag += buf[i + 1]
                    ab += buf[i + 2]
                    aa += buf[i + 3]
            o = (y * size + x) * 4
            out[o:o + 4] = bytes((ar // n, ag // n, ab // n, aa // n))
    return out


def main() -> None:
    for folder, size in SIZES.items():
        target = ROOT / "res" / folder / "ic_launcher.png"
        target.parent.mkdir(parents=True, exist_ok=True)
        write_png(target, size, render(size))
        print(f"{folder}/ic_launcher.png  {size}x{size}  {target.stat().st_size} bytes")
    # 应用市场用 512x512 图标
    store_icon = ROOT / "store" / "icon-512.png"
    store_icon.parent.mkdir(parents=True, exist_ok=True)
    write_png(store_icon, 512, render(512, ss=2))
    print(f"store/icon-512.png  512x512  {store_icon.stat().st_size} bytes")


if __name__ == "__main__":
    main()
