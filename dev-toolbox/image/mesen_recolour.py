#!/usr/bin/env python3
"""
Recolour the project's PNGs to Mesen's default NES palette, white kept as FFFFFF (`nes_colours.py`).

Every opaque colour of a PNG is matched to the nearest NES colour, looked up in both Mesen's palette and the FCEUX
palette the older PNGs were drawn in, and replaced by that colour's Mesen value; transparency is left as it is. So an
FCEUX colour keeps its NES colour even where another Mesen colour is closer. A file is refused, and left untouched,
when two clearly different colours of it would become one, or when a colour is further than `--max-distance` from
every NES colour: those need a look by hand. Near-identical colours (screenshot noise) do become one.

Runs dry by default and prints what it would change. `--apply` writes the files; `--check` only reports the files
that still hold a colour off the palette and exits with 1 when there is any.

Examples:
  python image/mesen_recolour.py
  python image/mesen_recolour.py --apply
  python image/mesen_recolour.py --check
"""
import argparse
import sys
from math import sqrt
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from nes_colours import FCEUX_PALETTE, project_palette  # noqa: E402

DEFAULT_ROOT = Path(__file__).resolve().parents[2] / "src" / "main" / "resources"
# Editor icons, and two contact sheets whose guide background is no NES colour
DEFAULT_EXCLUDES = ["ui", "sprites/effect/poof/all_poofs.png", "sprites/player/mario/level/normal/all_marios_normal.png"]
DEFAULT_MAX_DISTANCE = 48.0
NOISE_DISTANCE = 16.0


def rgb_of(value: int) -> tuple[int, int, int]:
    return (value >> 16) & 0xFF, (value >> 8) & 0xFF, value & 0xFF


def distance(first: tuple[int, int, int], second: tuple[int, int, int]) -> float:
    return sqrt(sum((a - b) ** 2 for a, b in zip(first, second)))


def candidates() -> list[tuple[tuple[int, int, int], tuple[int, int, int]]]:
    """Every (colour as drawn, Mesen colour) pair: each Mesen colour, and each FCEUX colour with its Mesen value."""
    mesen = project_palette()
    pairs = [(rgb_of(value), rgb_of(value)) for value in mesen]
    pairs += [(rgb_of(FCEUX_PALETTE[index]), rgb_of(mesen[index])) for index in range(len(FCEUX_PALETTE))]
    return pairs


def nearest(colour: tuple[int, int, int], pairs) -> tuple[tuple[int, int, int], float]:
    drawn, target = min(pairs, key=lambda pair: distance(colour, pair[0]))
    return target, distance(colour, drawn)


def opaque_colours(image: Image.Image) -> set[tuple[int, int, int]]:
    return {(r, g, b) for r, g, b, a in image.get_flattened_data() if a > 0}


def plan(image: Image.Image, pairs, max_distance: float):
    """Returns (mapping of the colours that change, the reasons the file is refused)."""
    colours = opaque_colours(image)
    targets = {}
    problems = []
    for colour in sorted(colours):
        target, gap = nearest(colour, pairs)
        if gap > max_distance:
            problems.append(f"#{'%02X%02X%02X' % colour} is {gap:.0f} away from the nearest palette colour")
        targets[colour] = target
    by_target = {}
    for colour, target in targets.items():
        by_target.setdefault(target, []).append(colour)
    for target, sources in by_target.items():
        if any(distance(first, second) > NOISE_DISTANCE for first in sources for second in sources):
            names = ", ".join("#%02X%02X%02X" % source for source in sources)
            problems.append(f"{names} would all become #{'%02X%02X%02X' % target}")
    changes = {colour: target for colour, target in targets.items() if colour != target}
    return changes, problems


def recolour(image: Image.Image, changes: dict) -> Image.Image:
    result = image.copy()
    pixels = result.load()
    for y in range(result.height):
        for x in range(result.width):
            r, g, b, a = pixels[x, y]
            if a > 0 and (r, g, b) in changes:
                pixels[x, y] = (*changes[(r, g, b)], a)
    return result


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--root", type=Path, default=DEFAULT_ROOT, help="folder searched for PNGs, recursively")
    parser.add_argument("--exclude", nargs="*", default=DEFAULT_EXCLUDES,
                        help="folders or files under the root left alone")
    parser.add_argument("--max-distance", type=float, default=DEFAULT_MAX_DISTANCE,
                        help="furthest a colour may be from its palette colour (RGB distance)")
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--apply", action="store_true", help="write the recoloured files")
    mode.add_argument("--check", action="store_true", help="list the files off the palette, exit 1 if any")
    args = parser.parse_args()

    palette_set = {rgb_of(value) for value in project_palette()}
    pairs = candidates()
    excluded = [args.root / folder for folder in args.exclude]
    files = sorted(path for path in args.root.rglob("*.png")
                   if not any(path == item or path.is_relative_to(item) for item in excluded))

    changed = refused = off_palette = 0
    for path in files:
        image = Image.open(path).convert("RGBA")
        relative = path.relative_to(args.root).as_posix()
        if args.check:
            stray = opaque_colours(image) - palette_set
            if stray:
                off_palette += 1
                print(f"{relative}: " + ", ".join("#%02X%02X%02X" % colour for colour in sorted(stray)))
            continue
        changes, problems = plan(image, pairs, args.max_distance)
        if problems:
            refused += 1
            print(f"REFUSED {relative}: " + "; ".join(problems))
            continue
        if not changes:
            continue
        changed += 1
        summary = ", ".join("#%02X%02X%02X->#%02X%02X%02X" % (*source, *target) for source, target in changes.items())
        print(f"{'RECOLOURED' if args.apply else 'WOULD RECOLOUR'} {relative}: {summary}")
        if args.apply:
            recolour(image, changes).save(path)

    if args.check:
        print(f"{len(files)} files checked, {off_palette} off the palette")
        sys.exit(1 if off_palette else 0)
    print(f"{len(files)} files, {changed} {'recoloured' if args.apply else 'to recolour'}, {refused} refused")


if __name__ == "__main__":
    main()
