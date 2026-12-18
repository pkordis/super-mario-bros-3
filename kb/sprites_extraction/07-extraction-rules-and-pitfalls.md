<!-- Sprite Extraction — Knowledge Base -->
## 7. Extraction rules and pitfalls

1. **Always use chr004 for patterns $40–$7F during normal gameplay.** Agents
   previously (incorrectly) tried chr078/chr079 — those are used in other
   contexts (Hammer suit, Laser object, N-Spade game) but not for standard
   object sprites during a normal level.

2. **Do not use the world-map banks (chr032–chr035)** for gameplay sprites.
   BankSel[2..5] = $20..$23 only during world map; they are overridden every
   frame once gameplay starts.

3. **chr004 local tile index = patternID - 0x40.** Valid range: local 0–63
   for patterns $40–$7F.

4. **The PCX palette is indexed (mode P).** `img.getpixel(x, y)` returns an
   integer 0–3, not an RGB tuple. The PCX stores only 4 greyscale shades:
   index 0 = black, 1 = dark grey, 2 = light grey, 3 = white. These are NOT
   the correct colours — they are just placeholder shades in the CHR dump.

5. **Always apply a real NES palette when extracting.** The PCX has no colour.
   You must map the 4 indices to actual RGBA values from the NES palette that
   the game would use for this sprite at runtime. "Colour is not important"
   means the exact shade/hue doesn't have to be pixel-perfect, but the output
   must be full-colour RGBA — **not monochrome greyscale**. A greyscale or
   all-white extract is wrong. Index 0 must always be transparent (alpha 0).
   Use the dasm or prg007/prg029 to determine which palette slot (PAL0–3) the
   sprite uses, then pick sensible RGB values for that context.

6. **SMB3 runs in 8×16 sprite mode throughout gameplay** (PPU_CTL1 bit 5 set).
   Even-pattern IDs address the top 8×8 tile; the hardware automatically fetches
   the next (odd) tile as the bottom half. A sprite described by pattern $49 is
   always 8×16: top = tile $48 (local 8), bottom = tile $49 (local 9). Never
   extract just the bottom tile — that gives half the sprite. Always pair
   `(patternID & 0xFE)` as top and `(patternID | 0x01)` as bottom.
   Exception: the game sometimes writes 8×8 sprites explicitly by manipulating
   OAM differently, but this is rare — check the draw code first.

7. **Never save working/scratch files to the dasm project** (`~/Projects/smb3dasm`).
   All final sprites belong in `src/main/resources/sprites/` in this project.
   The dasm project is read-only reference material.

10. **Path resolution from dasm scripts: always go up two levels, not one.**
    Extraction scripts that live in `~/Projects/smb3dasm/CHR/` must resolve the
    project root as:
    ```python
    CHR_DIR      = os.path.dirname(os.path.abspath(__file__))  # .../smb3dasm/CHR
    PROJECTS_DIR = os.path.dirname(os.path.dirname(CHR_DIR))   # .../Projects
    PROJECT_ROOT = os.path.join(PROJECTS_DIR, 'super-mario-bros-3')
    ```
    Using `os.path.join(CHR_DIR, '..', 'super-mario-bros-3')` is wrong — it
    resolves to `smb3dasm/super-mario-bros-3` which does not exist. The symptom
    is that `os.makedirs` silently creates the wrong directory and the files
    appear to save but the project resources are never updated.

11. **Running Python scripts from dasm on Windows: use a .ps1 trampoline.**
    The `execute_cmd` tool is unreliable with quoted paths containing hyphens or
    spaces when invoking Python directly. The only reliably working pattern is:
    - Write a `.ps1` file that does `Set-Location <dir>` then `python <script>.py`
    - Invoke it as `powershell -File C:/path/to/script.ps1` using **forward slashes**
    - Store the `.ps1` in a path that does NOT contain `super-mario-bros-3` in the
      filename itself — put it under `~/Projects/smb3dasm/` instead
    - Each new invocation needs a **new filename** — reusing a previously-run
      ps1 filename sometimes causes the tool to reject it

8. **Verify against captures before committing.** Load a few frames from
   `captures/output/<capture_name>/` as images and confirm the extracted tile
   matches the on-screen pixel shape.

9. **Score popup index is 1-based** in the `Score_PatternLeft/Right` tables
   (index 0 is unused/empty). A stored value of `$05` → index 5 → 100 pts.
   A stored value with bit 7 set (`$85`) is the same score with the bit used
   as a flag elsewhere; mask with `$7F` before indexing.

---

12. **Palette index 0 is PNG transparency, background tiles included.** Index 0 is the "no colour" pixel: for a
    sprite it is see-through, and for a background tile it shows the backdrop colour. Write it as a fully transparent
    pixel (alpha 0), never as the backdrop's colour (black, sky blue, ...) or any other colour backing it. The game
    draws its own backdrop and the layers behind through it. Where a sprite stands in for background tiles (the Toad
    House message board, the opened chest lid), the game clears the tiles it replaces from the baked layers
    (`BakedLayerEraser`), so the transparent pixels show what is behind, not the old tiles. `export_level.py`'s
    `Scene.render(tiles, transparent_backdrop=True)` follows the rule; the level exports themselves stay opaque.
    **Fonts are the exception:** a font is for use anywhere, so its ink is written opaque black and its paper (the
    colour of the blank character) transparent, whatever palette indices they had. The game picks the ink's colour
    when it writes (`DialogFont`).
