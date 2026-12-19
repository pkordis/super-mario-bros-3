#!/usr/bin/env python3
"""
The NES colours the project's PNGs are drawn in: Mesen's default palette (`NES_PALETTE` in `level/export_level.py`),
except white. Mesen's white (`$20` and `$30`) is `FFFEFF`; the project keeps its white as `FFFFFF`.
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "level"))
from export_level import NES_PALETTE  # noqa: E402

MESEN_WHITE = 0xFFFEFF
PROJECT_WHITE = 0xFFFFFF

# The palette the older PNGs were drawn in (FCEUX's default), by the same NES colour index
FCEUX_PALETTE = [
    0x747474, 0x24188C, 0x0000A8, 0x44009C, 0x8C0074, 0xA80010, 0xA40000, 0x7C0800,
    0x402C00, 0x004400, 0x005000, 0x003C14, 0x183C5C, 0x000000, 0x000000, 0x000000,
    0xBCBCBC, 0x0070EC, 0x2038EC, 0x8000F0, 0xBC00BC, 0xE40058, 0xD82800, 0xC84C0C,
    0x887000, 0x009400, 0x00A800, 0x009038, 0x008088, 0x000000, 0x000000, 0x000000,
    0xFCFCFC, 0x3CBCFC, 0x5C94FC, 0xCC88FC, 0xF478FC, 0xFC74B4, 0xFC7460, 0xFC9838,
    0xF0BC3C, 0x80D010, 0x4CDC48, 0x58F898, 0x00E8D8, 0x787878, 0x000000, 0x000000,
    0xFCFCFC, 0xA8E4FC, 0xC4D4FC, 0xD4C8FC, 0xFCC4FC, 0xFCC4D8, 0xFCBCB0, 0xFCD8A8,
    0xFCE4A0, 0xE0FCA0, 0xA8F0BC, 0xB0FCCC, 0x9CFCF0, 0xC4C4C4, 0x000000, 0x000000,
]


def project_rgb(index: int) -> int:
    """The RGB of NES colour `index`, as the project's PNGs hold it."""
    rgb = NES_PALETTE[index & 0x3F]
    return PROJECT_WHITE if rgb == MESEN_WHITE else rgb


def project_palette() -> list[int]:
    """Every NES colour as the project's PNGs hold it, by index."""
    return [project_rgb(index) for index in range(len(NES_PALETTE))]


def rgba(index: int) -> tuple[int, int, int, int]:
    """NES colour `index` as an opaque RGBA tuple, as the project's PNGs hold it."""
    value = project_rgb(index)
    return (value >> 16) & 0xFF, (value >> 8) & 0xFF, value & 0xFF, 255
