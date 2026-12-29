<!-- Sprite Extraction — Knowledge Base -->
## 6. Other already-extracted sprites (index)

The sprites of objects with color variants sit in a variant subfolder of the folder named here, `0/` for the default
look (e.g. `sprites/object/block/question/0/frame_0.png`); see `kb/color-variants.md`, "Variant sprites".

| Sprite              | Resource path                                         | Source CHR / notes                    |
|---------------------|-------------------------------------------------------|---------------------------------------|
| Question block      | `sprites/object/block/question/frame_0..3.png`        | 4-frame animation                     |
| Empty block         | `sprites/object/block/empty/frame_0.png`              | Single frame                          |
| Note block          | `sprites/object/block/note/{normal,warp}/frame_0..3.png` | chr096/098/100/102, frame 3 = frame 1; see `kb/note-block.md` |
| Plain brick         | `sprites/object/brick/plain/frame_0..3.png`           | 4 frames + fragment                   |
| Brick poof          | `sprites/object/brick/poof_1..4.png`                  | 4-frame destruction anim              |
| Small Mario (level) | `sprites/player/mario/level/shrunk/`                  | Multiple frames                       |
| Mario (map)         | `sprites/player/mario/map/<shrunk,normal,raccoon,tanooki>/frame_0..1.png` | chr032/034/035; see `kb/world-map-runtime.md`, "The sprites' source" |

### Loading frames: the path pattern

An `AnimationImageResource` field is injected with `@Value("classpath:/...")`, and `AnimationImageResourceConverter`
turns the path into frames. Both parts of the pattern are optional:

- `{n,m}` is frame numbers `n` to `m`, both included: `poof/frame_{0,3}.png` is 4 frames.
- `<a,b,c>` lists alternatives, usually folders, expanded first and in order: `spin_away/<mushroom,flower,star>/
  frame_{0,2}.png` is `mushroom/frame_0` to `frame_2`, then the Flower's, then the Star's, 9 frames in all. Several
  lists combine with the first varying slowest; an empty alternative is an error.

---
