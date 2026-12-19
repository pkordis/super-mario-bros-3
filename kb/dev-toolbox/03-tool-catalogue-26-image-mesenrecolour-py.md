<!-- Dev-Toolbox / Tool catalogue -->
### image/mesen_recolour.py

Recolours the project's PNGs to Mesen's default palette, white kept as `FFFFFF` (`image/nes_colours.py`). Each opaque
colour is matched to the nearest NES colour, looked up in both Mesen's palette and the FCEUX palette the older PNGs
were drawn in, and replaced by that colour's Mesen value; transparency is untouched. A file is refused, and left as it
is, when two clearly different colours of it (more than 16 apart in RGB) would become one, or a colour is more than
`--max-distance` from every NES colour. Near-identical colours (capture noise) become one.

```
python image/mesen_recolour.py            # dry run: what would change, and the refused files
python image/mesen_recolour.py --apply    # write the recoloured files
python image/mesen_recolour.py --check    # list the files still off the palette, exit 1 if any
```

| Option | Default | Notes |
|--------|---------|-------|
| `--root` | `src/main/resources` | Searched for PNGs recursively |
| `--exclude` | `ui` and two contact sheets | Folders or files under the root left alone |
| `--max-distance` | `48` | RGB distance |

Run once for SMB3-125 (`kb/sprites_extraction.md`, "Mesen colours").

### image/nes_colours.py

Not a tool: the colours every image script draws in. `project_rgb(index)` and `rgba(index)` give NES colour `index`
as the project's PNGs hold it, Mesen's value with white as `FFFFFF`; `FCEUX_PALETTE` is the palette of the older PNGs,
by the same index. `extract_chr_sprite.py`, `extract_player_frame.py`, `generate_fire_suit_sprites.py`,
`generate_mini_goomba_sprite.py`, `generate_star_sprites.py` and `generate_coin_count_overlays.py` colour through it.