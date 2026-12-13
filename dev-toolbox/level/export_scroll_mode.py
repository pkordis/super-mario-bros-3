#!/usr/bin/env python3
"""
Tell which camera scroll mode (project enum ScrollMode) one scene of an original level should use, and for the
XY_TO_TIME_FUNCTION mode write the camera timeline.

How it works:
  1. Assembles the disassembly with its bundled nesasm (reusing export_level.py) and finds OBJ_AUTOSCROLL in the
     scene's object list. No auto-scroll object, or one on row $60 (the "water line" mode), means PLAYER_DRIVEN.
  2. Sets the auto-scroll variables up as ObjAutoScroller_Init (prg005) does: select = row >> 4, limit selector
     = row & $0F (| $10 for select 1), Level_AScrlVar from AScroll_HorizontalInitMove, Level_AScrlPosV = the
     vertical scroll the level starts with (GamePlay_VStart picked by the top 3 bits of header byte 4: $EF, the
     bottom, for most levels, $70 for the World 1-6 airships, 0 for the World 7 airship and the coin ship;
     --start-y overrides it). Only selects 0 and 1 (horizontal scripts) are supported; the diagonal (5-9), spike ceiling, Boo room and floating (3-8) scrollers exit with an error.
  3. Runs the game's own AutoScroll_Do (prg009) in the 6502 emulator once per tick and records the camera:
     x = Level_AScrlPosHHi * 256 + Level_AScrlPosH, y = Level_AScrlPosV. It stops on the tick the movement script
     ends (PRG009_BBFB: the last command is over and the horizontal velocity is halted, either with everything
     halted or with the endless idle loop of the airships starting), or at --max-ticks with a warning.
  4. Simulates each X_AXIS_AUTO_* mode the way the project runs it (velocity ramps +1 sixteenth every 4 ticks up
     to the cruise speed, the camera stops when its right edge reaches the scene's end) and compares it with the
     recorded camera tick for tick. A full match picks that mode; anything else is XY_TO_TIME_FUNCTION.

Examples:
  python level/export_scroll_mode.py --level 1-4
  python level/export_scroll_mode.py --level 1-3 --scene alt       # the World 1 coin heaven
  python level/export_scroll_mode.py --level 1-1                   # PLAYER_DRIVEN
  python level/export_scroll_mode.py --level W1A --objects W1AirshipO --tileset 10   # not on a map

Outputs (default captures/output/levels/<name>/), for XY_TO_TIME_FUNCTION only:
  <name>_camera_timeline.json   {"entries": [{"tick": 0, "x": 0, "y": 239}, ...]}, one entry per tick on which the
                                whole-pixel camera position changes; the project holds the last entry.
"""
import argparse
import json
import sys
import tempfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import export_level as level  # noqa: E402

PRG000_BANK = 0
PRG009_BANK = 9
WATER_LINE_ROW = 0x60
AUTO_SCROLL_VARIABLES = 20
HORIZONTAL_SELECTS = (0, 1)
UNSUPPORTED_SELECTS = {2: "up-right diagonal (5-9)", 3: "falling spike ceiling", 4: "Boo room",
                       5: "floating over water (3-8)"}
VIEW_WIDTH = 256
SCREEN_WIDTH = 256
RAMP_PERIOD = 4
DEFAULT_MAX_TICKS = 40000
X_MODES = {"X_AXIS_AUTO_SLOW": 4, "X_AXIS_AUTO_NORMAL": 8, "X_AXIS_AUTO_FAST": 15}


class AutoScroller:
    """Runs the original horizontal auto-scroll script for one limit selector, one tick at a time."""

    def __init__(self, rom: level.Rom, symbols: dict[str, int], select: int, limit_select: int, start_y: int):
        self.symbols = symbols
        self.cpu = level.Cpu(rom, PRG009_BANK, PRG000_BANK)
        self.script_end = symbols.get("PRG009_BBFB")
        self.last_command = rom.prg_byte(PRG000_BANK, symbols["AScroll_HorizontalInitMove"] + limit_select + 1)
        for offset in range(AUTO_SCROLL_VARIABLES):
            self.cpu.write(symbols["AScroll_Anchor"] + offset, 0)
        self.cpu.write(symbols["Level_AScrlSelect"], select)
        self.cpu.write(symbols["Level_AScrlVar"],
                       rom.prg_byte(PRG000_BANK, symbols["AScroll_HorizontalInitMove"] + limit_select))
        self.cpu.write(symbols["Level_AScrlLimitSel"], limit_select)
        self.cpu.write(symbols["Level_AScrlPosV"], start_y)

    def variable(self, name: str) -> int:
        return self.cpu.read(self.symbols[name])

    def tick(self) -> bool:
        """Runs AutoScroll_Do once; returns True if the movement script ended on this tick."""
        cpu = self.cpu
        sentinel = 0x5000
        cpu.push((sentinel - 1) >> 8)
        cpu.push((sentinel - 1) & 0xFF)
        cpu.pc = self.symbols["AutoScroll_Do"]
        ended = False
        while cpu.pc != sentinel:
            if cpu.pc == self.script_end:
                ended = True
            cpu.step()
        if self.script_end is None:
            ended = self.variable("Level_AScrlVar") == self.last_command and self.variable("Level_AScrlHVel") == 0 \
                and (self.variable("Level_AScrlMoveRepeat") == 0xFF or self.variable("Level_AScrlTimer") == 0)
        return ended

    def camera(self) -> tuple[int, int]:
        return (self.variable("Level_AScrlPosHHi") * 256 + self.variable("Level_AScrlPosH"),
                self.variable("Level_AScrlPosV"))

    def idle_loop(self) -> bool:
        return self.variable("Level_AScrlMoveRepeat") == 0xFF


def simulate_x_mode(cruise: int, ticks: int, scene_width: int) -> list[int]:
    stop = scene_width - VIEW_WIDTH
    position, velocity, xs = 0, 0, []
    for tick in range(ticks):
        position += velocity
        if tick % RAMP_PERIOD == 0 and velocity < cruise:
            velocity += 1
        xs.append(min(position // 16, stop))
    return xs


def classify(positions: list[tuple[int, int]], scene_width: int) -> tuple[str, str]:
    xs = [x for x, _ in positions]
    ys = {y for _, y in positions}
    end_x, end_y = positions[-1]
    divergences = {}
    for mode, cruise in X_MODES.items():
        simulated = simulate_x_mode(cruise, len(xs), scene_width)
        first = next((t for t, (a, b) in enumerate(zip(simulated, xs)) if a != b), None)
        if first is None and len(ys) == 1 and end_x + VIEW_WIDTH == scene_width:
            return mode, (f"y stays {end_y}; the camera ramps to {cruise}/16 px per tick and stops at the "
                          "scene's end, tick for tick as the project's X mode")
        divergences[mode] = (first, simulated)
    mode, (first, simulated) = max(divergences.items(), key=lambda item: item[1][0] if item[1][0] is not None
                                   else len(xs))
    if first is None:
        closest = f"x alone matches {mode} on every tick"
    elif first:
        closest = (f"closest is {mode}, which matches x up to tick {first - 1} and then has x {simulated[first]} "
                   f"where the original has {xs[first]}")
    else:
        closest = "no X_AXIS_AUTO_* mode matches x even on tick 0"
    if len(ys) > 1:
        return "XY_TO_TIME_FUNCTION", f"the camera moves vertically (y {min(ys)}-{max(ys)}); {closest}"
    if end_x + VIEW_WIDTH != scene_width:
        return "XY_TO_TIME_FUNCTION", (f"the camera stops at x {end_x}, not at the scene's end "
                                       f"(x {scene_width - VIEW_WIDTH}); {closest}")
    return "XY_TO_TIME_FUNCTION", f"the horizontal motion matches no X_AXIS_AUTO_* ramp and cruise; {closest}"


def timeline(positions: list[tuple[int, int]]) -> list[dict]:
    entries = []
    for tick, (x, y) in enumerate(positions):
        x, y = max(0, x), max(0, y)
        if not entries or (entries[-1]["x"], entries[-1]["y"]) != (x, y):
            entries.append({"tick": tick, "x": x, "y": y})
    return entries


def write_timeline(path: Path, entries: list[dict]):
    lines = [json.dumps(entry, separators=(", ", ": ")) for entry in entries]
    path.write_text('{"entries": [\n  ' + ",\n  ".join(lines) + "\n]}\n")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    target = parser.add_mutually_exclusive_group(required=True)
    target.add_argument("--level", help="level file name, e.g. 1-4 or Plains/1-4")
    target.add_argument("--layout", help="layout label, e.g. W104L")
    parser.add_argument("--objects", help="object list label (default: from the world map tables)")
    parser.add_argument("--tileset", type=int, help="tileset number (default: from the world map tables)")
    parser.add_argument("--scene", choices=("main", "alt"), default="main",
                        help="main scene, or the alternate scene the layout header links to")
    parser.add_argument("--dasm", type=Path, default=level.DEFAULT_DASM)
    parser.add_argument("--output", type=Path, help=f"output dir (default {level.DEFAULT_OUTPUT}/<name>)")
    parser.add_argument("--name", help="output file prefix (default: level name and scene)")
    parser.add_argument("--max-ticks", type=int, default=DEFAULT_MAX_TICKS,
                        help=f"safety cap on emulated ticks (default {DEFAULT_MAX_TICKS})")
    parser.add_argument("--start-y", type=int, help="vertical scroll when the auto-scroll starts "
                        "(default: the level header's start, see GamePlay_VStart)")
    args = parser.parse_args()

    dasm = args.dasm.expanduser()
    layout_label = level.resolve_level_name(dasm, args.level) if args.level else args.layout
    entry = level.map_entry_for(dasm, layout_label)
    objects_label = args.objects or (entry[0] if entry else None)
    tileset = args.tileset if args.tileset is not None else (entry[1] if entry else None)
    if objects_label is None or tileset is None:
        sys.exit(f"{layout_label} is not on any world map: pass --objects and --tileset.")

    build_dir = Path(tempfile.gettempdir()) / "smb3-scroll-mode-export"
    print(f"Assembling the ROM in {build_dir} ...")
    rom_bytes, symbols = level.build_rom(dasm, build_dir)
    rom = level.Rom(rom_bytes)
    names = level.object_names(dasm)

    scene = level.Scene(rom, symbols, tileset, symbols[layout_label])
    objects_address = symbols[objects_label]
    if args.scene == "alt":
        objects_address = scene.header["alt_objects"]
        scene = level.Scene(rom, symbols, scene.header["alt_tileset"], scene.header["alt_layout"])
    level_name = args.name or f"{(args.level or layout_label).replace('/', '_')}_{args.scene}"
    screens = scene.header["screens"]
    scene_width = screens * SCREEN_WIDTH
    print(f"Scene {level_name}: tileset {scene.tileset}, {screens} screens"
          f"{' (vertical)' if scene.header['vertical'] else ''}")

    objects = read_auto_scroll_objects(rom, objects_address, names, scene.header["vertical"])
    if not objects:
        print("Scroll mode: PLAYER_DRIVEN (no OBJ_AUTOSCROLL in the object list)")
        return
    if len(objects) > 1:
        print(f"Warning: {len(objects)} OBJ_AUTOSCROLL entries; using the first.")
    row = objects[0]["row"]
    if row == WATER_LINE_ROW:
        print(f"Scroll mode: PLAYER_DRIVEN (OBJ_AUTOSCROLL on row ${row:02X} is the water line mode, "
              "not an auto-scroll)")
        return
    select = row >> 4
    if select not in HORIZONTAL_SELECTS:
        kind = UNSUPPORTED_SELECTS.get(select, "unknown")
        sys.exit(f"Unsupported: OBJ_AUTOSCROLL on row ${row:02X} selects auto-scroll {select} ({kind}), "
                 "which this script does not handle.")
    limit_select = (row & 0x0F) | (0x10 if select == 1 else 0)
    if scene.header["vertical"]:
        print("Warning: horizontal auto-scroll in a vertical scene; the scene width check is meaningless.")

    start_y = args.start_y if args.start_y is not None else rom.prg_byte(
        level.FIXED_BANK_8000, symbols["GamePlay_VStart"] + (scene.layout_byte(4) >> 5))
    scroller = AutoScroller(rom, symbols, select, limit_select, start_y)
    positions = []
    ended = False
    while len(positions) < args.max_ticks:
        ended = scroller.tick()
        positions.append(scroller.camera())
        if ended:
            break
    if not ended:
        print(f"Warning: the movement script did not end within {args.max_ticks} ticks; the timeline is cut there.")
    ending = ("idle loop starts" if scroller.idle_loop() else "everything halts") if ended else "cut at the cap"

    mode, reason = classify(positions, scene_width)
    end_x, end_y = positions[-1]
    print(f"Scroll mode: {mode}")
    print(f"  OBJ_AUTOSCROLL row ${row:02X}: select {select}, limit selector ${limit_select:02X}, "
          f"start y {start_y}")
    print(f"  {len(positions)} ticks, script end: {ending}; final camera x {end_x}, y {end_y} "
          f"(scene width {scene_width}, last camera x {scene_width - VIEW_WIDTH})")
    print(f"  Why: {reason}")
    if mode != "XY_TO_TIME_FUNCTION":
        return

    output = args.output or level.DEFAULT_OUTPUT / level_name
    output.mkdir(parents=True, exist_ok=True)
    entries = timeline(positions)
    path = output / f"{level_name}_camera_timeline.json"
    write_timeline(path, entries)
    print(f"  {len(entries)} timeline entries, last at tick {entries[-1]['tick']}")
    print(f"Wrote {path}")


def read_auto_scroll_objects(rom: level.Rom, address: int, names: dict[int, str], vertical: bool) -> list[dict]:
    return [entry for entry in level.read_objects(rom, address, names, vertical) if entry["name"] == "OBJ_AUTOSCROLL"]


if __name__ == "__main__":
    main()
