<!-- Sprite Extraction — Knowledge Base -->
## 11. The world map brothers - Hammer Bros. (SMB3-109)

`MapObject_Pat1` / `MapObject_Pat2` (prg011) give the left and right 8x16 sprites of each map object, in three columns:
asleep (music box), frame 1, frame 2. The Hammer, Boomerang, Heavy (Sledge) and Fire Bros. share one row: `$C5`/`$C7`
(frame 1), `$D5`/`$D7` (frame 2), `$ED`/`$EF` asleep (not extracted). `MapObject_Attr1/2` give all of them sprite
palette 2, not flipped; `MapObj_DrawAndEnter` mirrors the pair (swaps the sides and flips both) when the brother goes
right.

- **Tiles**: the map's sprite banks are those of `kb/world-map-runtime.md`, "The sprites' source": `$C0`-`$FF` is
  `chr035`, so `$C5` is tiles 4 (top) and 5, `$C7` tiles 6 and 7, `$D5` tiles 20 and 21, `$D7` tiles 22 and 23.
- **Colours**: index 1 (231, 95, 19), 2 (255, 163, 71), 3 black, taken from the Hammer Bro. NPC tile already imported
  from a screenshot (tile 1222). Frame 2 matches that tile pixel for pixel.
- **Output**: `sprites/map/brother/frame_0.png` (frame 1) and `frame_1.png` (frame 2), 16 x 16, facing left. Frame 1 is
  the same figure one pixel lower with the legs apart. The script (Python + Pillow) lived in the temp folder.
