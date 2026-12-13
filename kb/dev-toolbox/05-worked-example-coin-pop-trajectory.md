<!-- Dev-Toolbox — Knowledge Base -->
## Worked example — coin pop trajectory

This is exactly the kind of task these tools exist for. The full workflow:

```
# 1. Extract frames from the AVI around the block-hit event
python video/extract_frames.py --start 00:03 --end 00:06

# 2. Rename the output folder
# captures/output/single_coin_reward_q_block_bounce/

# 3. Stitch only the relevant frames into a strip (scale 4 → NES pixels)
python image/stitch_strip.py \
    --input captures/output/single_coin_reward_q_block_bounce \
    --output captures/strip.png \
    --scale 4 \
    --frames 209 286

# 4. Find the exact coin colour first
python misc/dump_colors.py --input captures/strip.png --top 20

# 5. Measure the coin's Y trajectory, reference = block top row
python animation/measure_trajectory.py \
    --strip captures/strip.png \
    --color 234 158 34 \
    --tolerance 15 \
    --reference-row 112 \
    --x-center 128 --x-radius 20 \
    --scale 4 \
    --output-java
```

The `--output-java` flag prints the offsets ready to paste into `Y_OFFSETS`.

**When offset values look wrong for a cluster of frames** (sudden dip, then
recovery — like frames 2–5 in the coin pop), the cause is almost always
occlusion: another sprite (the bouncing block top, a score popup) is in front
of the coin and the detected topmost pixel belongs to that sprite instead.
Verify by opening the corresponding individual cap frames from
`captures/output/<name>/` and inspecting visually. Use `image/crop_region.py`
to isolate the exact pixel region if needed.

---
