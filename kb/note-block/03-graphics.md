<!-- Note block (SMB3-82) -->
## 3. Graphics

- Idle: `NoteBlockAnimator`, `sprites/object/block/note/normal/frame_{0,3}.png`, 8 ticks per frame. Three distinct images
  played A-B-C-B, so `frame_3.png` is a copy of `frame_1.png` (the P-Switch's arrangement, `kb/sprites_extraction.md`
  §8).
- While a bounce shows, the tile is erased and the moving block is drawn with `normal/frame_1.png`, still. The animator is
  paused for the cell (`pauseAt` / `resumeAt`).
- The warp note block has its own look, the same frames on a slightly different background colour:
  `WarpNoteBlockAnimator`, `sprites/object/block/note/warp/frame_{0,3}.png`, and its bounce wears
  `warp/frame_1.png` (`WarpNoteBlockBounceAnimation`). The two bounce animations are sibling beans on
  `BaseNoteBlockBounceAnimation`, never one extending the other: beans are looked up by class, so a bean class
  extending another makes the lookup of the parent ambiguous (`BeanTypeUniquenessTest` guards this). Both animators extend `BaseNoteBlockAnimator`, which holds
  the timing and the P-Switch freeze.
- During a P-Switch: `BaseNoteBlockAnimator.getFramePixels` answers frame 0 for every frame, and the animator repaints on
  the window's open/close edge, also on halted ticks (same scheme as `BrickBlockAnimator`).
