<!-- Dev-Toolbox — Knowledge Base / Tool catalogue -->
### animation/measure_multi_object.py

Like `measure_trajectory.py` but tracks several independently-coloured objects
across the same strip simultaneously. Reports a separate column per object. Useful
when a bouncing block, a coin, and a score popup all appear in the same capture.

```
python animation/measure_multi_object.py \
    --strip PATH \
    --objects "coin:234,158,34" "score:255,254,255" \
    --reference-row Y \
    [--scale N] \
    [--output-java]
```

Each `--objects` entry is `label:R,G,B`. Separate X windows can be appended:
`"coin:234,158,34:xcenter=128:xradius=20"`.

---
