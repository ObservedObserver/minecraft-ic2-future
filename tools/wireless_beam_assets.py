#!/usr/bin/env python3
"""Build/check the analytic white beam profile. Tier colors live in the renderer."""
import argparse
import struct
import zlib
from pathlib import Path

TARGET = Path(__file__).resolve().parents[1] / "mods/ic2/src/main/resources/assets/ic2/textures/models/wireless_beam.png"


def profile():
    width = 16
    scanline = b"\0" + b"".join(
        bytes((255, 255, 255, round(255 * (1 - abs((x + .5) / width * 2 - 1)) ** .7)))
        for x in range(width)
    )

    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data) & 0xffffffff)

    return (b"\x89PNG\r\n\x1a\n"
            + chunk(b"IHDR", struct.pack(">IIBBBBB", width, 1, 8, 6, 0, 0, 0))
            + chunk(b"IDAT", zlib.compress(scanline)) + chunk(b"IEND", b""))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("action", choices=("build", "check"))
    action = parser.parse_args().action
    expected = profile()
    if action == "build":
        TARGET.write_bytes(expected)
    elif TARGET.read_bytes() != expected:
        raise SystemExit("Beam profile differs from its source")
    print(f"Beam profile {action}: passed")
