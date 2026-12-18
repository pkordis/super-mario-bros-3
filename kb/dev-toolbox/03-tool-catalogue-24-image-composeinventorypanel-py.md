<!-- Dev-Toolbox / Tool catalogue -->
### image/compose_inventory_panel.py

Composes the open inventory panel (240 x 48, `hud/inventory_base.png`) from the status bar's CHR banks (chr092-chr095):
the frame, "WORLD" and the lives' cross, the item spaces empty, in black, white and the panel's salmon. The world, the
initial, the lives and the items are drawn over it at run time.

```
python image/compose_inventory_panel.py --output ../src/main/resources/hud/inventory_base.png
```

See `kb/inventory.md`, section 4.
