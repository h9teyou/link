#!/usr/bin/env python3
"""Generates the aurora band texture.

Usage:
    py tools/gen_aurora_texture.py

Writes ``src/main/resources/assets/aurora/textures/environment/aurora_band.png``:
256x64, RGBA, white with an alpha mask. The PNG is committed, so a build never
needs Python; this script exists so the art can be regenerated and reviewed
instead of being an unexplained binary.

The band is drawn additively and tinted by the vertex colours, so the texture
carries only shape: vertical streaks for the curtains, a soft falloff on all
four edges so the ribbon has no hard border, and a slight taper towards the top.
Standard library only, fixed seed: every run writes the same bytes.
"""

import math
import os
import random
import struct
import zlib

WIDTH = 256
HEIGHT = 64
SEED = 20261129
OUTPUT = os.path.join(
    os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
    "src", "main", "resources", "assets", "aurora", "textures", "environment",
    "aurora_band.png",
)


def smoothstep(edge0, edge1, x):
    t = max(0.0, min(1.0, (x - edge0) / (edge1 - edge0)))
    return t * t * (3.0 - 2.0 * t)


def blur(values, radius):
    """Box blur with wrap-around, so the streak pattern has no seam."""
    count = len(values)
    window = radius * 2 + 1
    return [
        sum(values[(i + offset) % count] for offset in range(-radius, radius + 1)) / window
        for i in range(count)
    ]


def streaks(rng):
    coarse = blur([rng.random() for _ in range(WIDTH)], 6)
    middle = blur([rng.random() for _ in range(WIDTH)], 2)
    fine = blur([rng.random() for _ in range(WIDTH)], 1)
    return [0.1 + 1.0 * (0.55 * c + 0.3 * m + 0.15 * f) for c, m, f in zip(coarse, middle, fine)]


def sample(values, index):
    """Reads a wrapped column at a fractional index, so the curtains can bend."""
    count = len(values)
    low = math.floor(index)
    weight = index - low
    return values[low % count] * (1.0 - weight) + values[(low + 1) % count] * weight


def pixels():
    rng = random.Random(SEED)
    column = streaks(rng)
    rows = []

    for y in range(HEIGHT):
        v = y / (HEIGHT - 1.0)
        vertical = smoothstep(0.0, 0.2, v) * smoothstep(0.0, 0.2, 1.0 - v)
        ripple = 0.9 + 0.1 * math.sin(v * 12.0 + 0.7)
        # A slow sideways drift with height stops the streaks reading as a
        # picket fence; the wrap keeps the texture seamless at the long edges.
        warp = 4.5 * math.sin(v * 2.1 + 0.4) + 1.6 * math.sin(v * 5.3 - 1.1)
        row = bytearray()

        for x in range(WIDTH):
            u = x / (WIDTH - 1.0)
            ends = smoothstep(0.0, 0.07, u) * smoothstep(0.0, 0.07, 1.0 - u)
            alpha = vertical * ends * ripple * sample(column, x + warp)
            alpha = max(0.0, min(1.0, alpha)) ** 1.4
            row += bytes((255, 255, 255, int(round(alpha * 255.0))))

        rows.append(bytes(row))

    return rows


def write_png(path, rows):
    raw = b"".join(b"\x00" + row for row in rows)

    def chunk(tag, data):
        return (
            struct.pack(">I", len(data))
            + tag
            + data
            + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)
        )

    header = struct.pack(">IIBBBBB", WIDTH, HEIGHT, 8, 6, 0, 0, 0)
    png = (
        b"\x89PNG\r\n\x1a\n"
        + chunk(b"IHDR", header)
        + chunk(b"IDAT", zlib.compress(raw, 9))
        + chunk(b"IEND", b"")
    )

    os.makedirs(os.path.dirname(path), exist_ok=True)

    with open(path, "wb") as handle:
        handle.write(png)


if __name__ == "__main__":
    write_png(OUTPUT, pixels())
    print("wrote", OUTPUT)
