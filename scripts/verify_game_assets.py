#!/usr/bin/env python3
"""Validate that licensed sprites and tile assets are actually packaged in the APK."""
import struct
import sys
import zipfile
from pathlib import PurePosixPath

PNG_SIGNATURE = b"\x89PNG\r\n\x1a\n"

def fail(message: str) -> None:
    raise SystemExit(f"ASSET CHECK FAILED: {message}")

def png_dimensions(data: bytes, name: str):
    if len(data) < 24 or not data.startswith(PNG_SIGNATURE):
        fail(f"{name} is not a valid PNG")
    return struct.unpack(">II", data[16:24])

def main() -> None:
    if len(sys.argv) != 2:
        fail("usage: verify_game_assets.py path/to/app-debug.apk")
    apk_path = sys.argv[1]
    try:
        archive = zipfile.ZipFile(apk_path)
    except (OSError, zipfile.BadZipFile) as exc:
        fail(f"cannot open APK: {exc}")

    names = set(archive.namelist())
    def read(relative: str) -> bytes:
        path = "assets/" + relative
        if path not in names:
            fail(f"missing packaged asset: {path}")
        data = archive.read(path)
        if not data:
            fail(f"empty packaged asset: {path}")
        return data

    kenney_license = read("graphics/kenney/LICENSE.txt").decode("utf-8", "replace")
    if "Creative Commons Zero" not in kenney_license or "CC0" not in kenney_license:
        fail("Kenney license text missing or unexpected")

    character_atlas = read("graphics/kenney/kenney_topdown_characters.png")
    if png_dimensions(character_atlas, "Kenney character atlas") != (512, 256):
        fail("Kenney character atlas dimensions changed")
    xml = read("graphics/kenney/kenney_topdown_characters.xml").decode("utf-8", "replace")
    if "survivor1_gun" not in xml or "womanGreen_gun" not in xml:
        fail("Kenney atlas metadata is incomplete")

    tile_atlas = read("graphics/kenney/kenney_topdown_tiles_2x.png")
    if png_dimensions(tile_atlas, "Kenney tile atlas") != (3456, 2560):
        fail("Kenney tile atlas dimensions changed")

    for tile_id in (1, 5, 10, 20, 50, 100, 150, 200, 250, 300, 350,
                    405, 407, 409, 411, 413, 415):
        name = f"graphics/kenney/tiles/tile_{tile_id:02d}.png"
        if png_dimensions(read(name), name) != (64, 64):
            fail(f"{name} must be 64x64")

    for animation, count in (("walk", 17), ("attack", 9)):
        for index in range(count):
            name = f"graphics/zombie/{animation}_{index:02d}.png"
            expected_size = (288, 311) if animation == "walk" else (318, 294)
            if png_dimensions(read(name), name) != expected_size:
                fail(f"{name} has an unexpected frame size")

    directions = ("down", "downleft", "left", "upleft",
                  "up", "upright", "right", "downright")
    for direction in directions:
        walk = f"graphics/player/scout_walk_{direction}.png"
        idle = f"graphics/player/scout_idle_{direction}.png"
        if png_dimensions(read(walk), walk) != (1024, 768):
            fail(f"{walk} must be a 4x3 sheet of 256px frames")
        if png_dimensions(read(idle), idle) != (1024, 1024):
            fail(f"{idle} must be a 4x4 sheet of 256px frames")

    pistol = read("graphics/kenney/weapon_gun.png")
    if png_dimensions(pistol, "Kenney pistol") == (0, 0):
        fail("Kenney pistol sprite has invalid dimensions")
    machine = read("graphics/kenney/weapon_machine.png")
    if png_dimensions(machine, "Kenney machine gun") == (0, 0):
        fail("Kenney machine-gun sprite has invalid dimensions")

    total = sum(info.file_size for info in archive.infolist()
                if info.filename.startswith("assets/graphics/"))
    expected_count = 4 + 17 + 9 + 17 + 16 + 2
    present_count = sum(1 for name in names if name.startswith("assets/graphics/"))
    if present_count != expected_count:
        fail(f"expected {expected_count} shipped graphics assets, found {present_count}")
    print(f"PASS: {present_count} packaged graphics assets; {total:,} bytes; "
          "8-direction Scout walk/idle, zombie walk/attack, Kenney tiles verified.")

if __name__ == "__main__":
    main()
