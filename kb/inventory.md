# Inventory (SMB3-121)

The items a player holds between levels, and the status bar panel that shows them. The panel replaces the status
bar by flipping over. It can be opened on the world map, where left and right select an item, and the Toad House opens
it to hand out an award. On the map the jump key uses the selected power-up (SMB3-122, SMB3-123), and in BUILD three keys
grant an item (section 10).

---

## 1. What the original does [research]

- **Storage:** `Inventory_Items` (smb3.asm:2728) holds 4 rows of 7 items per player. This project keeps 3 rows
  (banks) on purpose.
- **Opening on the map:** B toggles `Inventory_Open` (prg010.asm:822) with `SND_MAPINVENTORYFLIP`. With the panel
  open, B or START close it (prg026, `PRG026_A41A`).
- **Banks:** Up and Down add or take 7 from `InvStart_Item` (`InvItem_AddSub`, prg026:650). The start wraps:
  `InvItem_IndexOOR` gives 28 and -7 as the limits, and `InvItem_Wrap` gives 0 and 21 as where to go. A row whose
  first slot is empty is passed over in the same direction, except the player's very first row
  (`InvItem_PerPlayerOff`). Each change plays `SND_LEVELBLIP` and redraws the items. On the map the panel always opens
  on the first row (`Inventory_DoHilites`). In the Toad House it opens on the row the award goes to.
- **The flip** (`InvFlip_Counter`, prg026:50-60):
  - `Inventory_Close`: 4 frames. Each frame blanks one bar row with tile `$FC`. The order is `InvFlip_VAddrLo_LUT`:
    `$00, $60, $20, $40`, so top bar, bottom bar, upper middle, lower middle.
  - `Inventory_DoFlipPalChange`: 1 frame. Palette entry 3 becomes `$36` (salmon) when opening, `$3C` (cyan) when
    closing.
  - `Inventory_DoFlipVideoUpd`: 8 frames, `Flip_Video_Offsets` 8-15 when opening and 0-7 when closing. The steps
    are: the new top bar drawn on the upper middle row, the new bottom bar on the lower middle row, both erased,
    the two middle rows drawn, then the top bar and the bottom bar in place. The items are drawn on steps 4 and 5
    (`Inventory_DrawItemsOrCards`), the world on step 4 and M/L and the lives on step 5
    (`InvFlipFrame_UpdateStatusBar`).
- **Layout** (`Flip_MidTItems`, `Flip_MidBItems`): `WORLD` and the world number, `<M>` x lives on the left. Then 7
  items 3 columns apart, item 1 at nametable column 9. The coins, score, P-meter, time and cards are not on it.
- **Selecting** (`Inventory_DoPowerupUse`, prg026, `PRG026_A4A7`): on the map only (`Level_Tileset` 7, the Toad House,
  returns first), and only when the player's first item is not empty. Right and Left add 1 or -1 to `InvHilite_Item`,
  wrap 6 -> 0 and 0 -> 6 (`InvItem_RightLeftMinMax`), and keep stepping over empty slots in the same direction.
  Each press plays `SND_LEVELBLIP`. Opening the panel (`Inventory_DoHilites`) and every bank change reset the
  selection to the first column.
- **The highlight** (`Inv_Display_Hilite`): the selected item is a two-sprite object (`InvItem_Hilite_Layout`) drawn
  over its slot in its own colours. The status bar's sprites come from `SpriteMTCHR_1800` = bank 5 on the map and in
  the Toad House (prg031, `PRG031_F871`), the power-up and Toad sprites. They use sprite palette 3: index 1 white
  `$30`, index 3 black `$0F` (`PalSet_Maps`' last object row), index 2 the item's colour from `InvItem_Pal`, which
  `InvItem_SetColor` writes (not in the Toad House). With the first item empty no highlight is drawn. In the Toad
  House no item is highlighted, and the award, a sprite object that has landed, blinks over the slot.
- **The unselected items** are background tiles of their own (`InvItem_Tile_Layout`, chr092), drawn in the panel's
  palette: index 0 (and index 1 for the Hammer Suit) black, index 3 salmon `$36`. So each is a separate black-on-
  salmon drawing. Matching every item's highlight sprite against its panel tiles pixel by pixel gives the rule:

  | Sprite colour | On the panel |
  |---|---|
  | index 3, black outline | black, for every item |
  | index 1, white | salmon (Tanooki Suit: 12 of its 38 white pixels black; Hammer: 1 of 18) |
  | index 2, the item's colour | black for the Super Mushroom (red cap, 58 px) and the P-Wing (20 px); salmon for every other item |
  | index 0, transparent | salmon |

  The Hammer's panel drawing also leaves 56 of its 110 outline pixels salmon. Those few hand-drawn differences are
  not reproduced.
- **Full:** `ToadHouse_GiveItem` (prg000) looks for the first empty slot among 27 and stops on the last one, so an
  award on a full inventory goes over the last item.
- **Using an item** (`Inv_UseItem`, prg026): A, with the panel open on the map, calls the selected item's routine.
  Mushroom, Fire Flower, Leaf (and the suits, Judgem's Cloud, P-Wing) all go to `Inv_UseItem_Powerup`:
  - It does not look at the current suit: the suit becomes the item's (`InvItem_PerPowerUp_Disp`: 1 Super, 2 Fire,
    3 Leaf), so a Mushroom makes a Raccoon player Super. `World_Map_Power` is what the next level starts with, and the
    map sprite (`Map_Power_Disp`) changes at once.
  - Sound (`InvItem_PerPowerUp_L1Sound`): Mushroom and Fire Flower `SND_LEVELPOWER`, Leaf `SND_LEVELPOOF`.
  - `Map_Powerup_Poof = $14`: a puff on the player for 20 frames (`Map_Poof_Update`). Its eight 8x16 sprites, sprite
    palette 3, cover the 32 x 32 square centred on the player's cell. The count goes 20 down to 1, and
    `Map_Poof_Tiles[(count & $1C) >> 1]` gives the patterns: `$45 $47` for counts 20-16, then `$49 $31`, `$49 $35`,
    `$49 $39` (4 counts each) and `$49 $41` (3). Those are a cleared Level's puff patterns in the same order. At 0,
    `Inventory_ForceFlip` closes the panel without the flip sound (the label comes after the sound).
  - `Inv_UseItem_ShiftOver` runs at once: every item after the used one moves one slot back, the last slot empties,
    and while the bank shown has an empty first slot (and is not the first bank) it backs up one bank. The panel is
    redrawn (`Inventory_ForceUpdate_AndFlip`, the flip's last four steps) with the first column highlighted.
  - During the puff, input is ignored (`Inventory_DoPowerupUse` returns while `Map_Powerup_Poof` runs), and the
    highlight is pushed off the screen while `Counter_1 & $18` is 0, so the panel's silhouette shows: it blinks.
  - The other items (Starman, Anchor, Hammer, Warp Whistle, Music Box) have routines of their own; not built.
- **Item pictures:** `InvItem_Hilite_Layout` gives the highlight sprite's patterns per item (Mushroom `$85 $85`,
  Fire Flower `$87 $87`, the right half mirrored; Leaf `$9D $9F`), in bank 5, sprite palette 3 with index 2 from
  `InvItem_Pal` (Mushroom `$16`, Fire Flower and Leaf `$2A`). See `kb/sprites_extraction.md`, section 16.

## 2. The model

- **`game.player.Inventory`**, in `PlayerData`: 21 slots in 3 banks of 7 (`BANK_SIZE`, `BANKS`). `nextSlot` is the
  first empty slot, or the last one when every slot is taken, and `add` puts an item there. `nextBank(bank, step)`
  wraps and passes over empty banks other than bank 0. With items in banks 0 and 1, both directions alternate
  between them. With an empty inventory it stays on bank 0. The inventory lives as long as the run's `PlayerData`,
  like lives and cards. It is not stored.
- **`game.hud.InventoryPanel`**, one per `GameEngine` (`getInventoryPanel`), ticked every frame in both contexts.
  It holds `open`, the bank shown, the flip's progress, the selection and the slot that flashes. `toggle` flips the panel open on
  bank 0, or shut, and is ignored during a flip. `openOn(bank)` opens it on a bank. `changeBank` works only once the
  panel is fully open. `revision` goes up on every visible change, and the HUD repaints only then.
  `buildLevel` and `buildWorldMap` reset it, so every scene and every map starts with the status bar.

## 3. The flip

`InventoryPanel.rowContent(row)` says what each of the bar's rows 1 to 4 (y 8 to 39 of the 240 x 48 HUD) shows after
`framesFlipped` frames of the `FLIP_FRAMES` (13):

| Frames done | Rows |
|---|---|
| 1-4 | rows 1, 4, 2, 3 blank out, one a frame; the rest is still the old picture |
| 5 | all blank (the colour change) |
| 6-13 | from blank: row 2 = new top bar, row 3 = new bottom bar, row 2 blank, row 3 blank, row 2, row 3, row 1, row 4 of the new picture |

`HeadsUpDisplayRenderer.renderBarToPixels` composes the frame from the status bar picture (`renderToPixels`) and the
inventory picture (`renderInventoryToPixels`). The new picture is the inventory when the panel is opening and the
status bar when it is closing. Blank rows are black.

## 4. Drawing

- **`hud/inventory_base.png`** (240 x 48, the size of `hud_base.png`) is the open panel without its values. It was
  composed by `dev-toolbox/image/compose_inventory_panel.py` from the status bar banks chr092-chr095
  (`kb/sprites_extraction.md`, section 9). The colours are: index 1 black, index 2 white `$30`, index 3 salmon `$36`
  (254, 204, 197), and the blank tile black. It has the frame, "WORLD" and the lives' cross. The panel's columns
  match `hud_base.png`: nametable column `c` is at x `(c - 1) * 8`.
- **Values:** the world digit at (40, 16), the player's initial at (8, 24) and the lives right-aligned at x 40. These
  are the status bar's own positions and glyphs.
- **Items:** slot `i` of the bank is at x `FIRST_ITEM_X + i * ITEM_SPACING` (64 + 24 i), y 16, 16 x 16. The picture is
  the item's onboarded picture (section 5) in the look `InventoryPanel.lookOf(slot)` gives it (section 7).

## 5. Onboarding an item

- **Which items:** `ItemType.context`, in the game enum's JSON (`kb/game-enums.md`). An item the inventory can hold
  belongs to `WORLD_MAP`: so far `SUPER_MUSHROOM`, `FIRE_FLOWER` and `SUPER_LEAF`, which belong to both contexts.
  `WARP_WHISTLE` was added for the Toad House types.
- **Pictures** for the three are extracted as in `kb/sprites_extraction.md`, section 16, and imported as below.
- **Storage:** `InventoryItemRecord` (`id` = the item's name, `argbData`, 16 x 16) in its own `inventoryItems`
  collection. It uses `InventoryItemRepository` (Mongo and Nitrite) and `InventoryItemService`, which is cached.
  An item is **onboarded** (`isOnboarded`) when it belongs to the world map and has a picture. Only onboarded items
  show in the palette, are offered for chests and are given by a Toad House.
- **Map > Import Item from PNG...** (`ImportInventoryItemMenuItem`): the PNG must be exactly 16 x 16
  (`InventoryItemService.assertItemPicture`). Any other size shows an "Import Error" and stores nothing. Then
  `map.item.InventoryItemWindow` asks which item it is, and Save stores the picture under that item.
- **The Objects palette** (`map.palette.WorldMapItemPalettePanel`, third tab of `WorldMapPalettesPane`): one entry
  per onboarded item, with its picture. Items are not placed on the map. Right click, Edit... opens the same window
  for the item. It can give the picture to another item (`reassign`) or replace the picture (Replace Picture...,
  same size check).

## 6. On the map

`WorldMapPlayer.handleInventory`: a press of the run key (Z, the original's B) while the player stands, with no
intro or after-level sequence running, toggles the panel with `INVENTORY_FLIP`. While the panel shows, Down and Up
change the bank (`MOVE_CURSOR`), Right and Left move the selection (`InventoryPanel.moveSelection`, `MOVE_CURSOR`),
the jump key (X, the original's A) uses the selected item (section 9), and every other press is used up, so the
player does not walk or enter a level. There is no Start key, so only Z closes the panel.

## 7. Selecting and flashing

- **Looks** (`enumeration.InventoryItemLook`): `FULL` draws the picture in all its colours. `SILHOUETTE` is the
  panel's two-colour version, each colour of the picture turning black or transparent (the panel's salmon shows
  through):
  - Black (every channel 15 or less, so a little noise still counts) stays black: the outline.
  - White (every channel 240 or more) turns transparent.
  - Any other colour, the item's body, turns black when `ItemType.filledSilhouette` is true (in the enum's JSON:
    `SUPER_MUSHROOM` and `POWER_WING`) and transparent otherwise.
  - Transparent stays transparent.
- **Pre-rendered:** `InventoryItemService` renders every picture in every look once, when it is cached (start-up,
  Save, Reassign). `findPicture(item, look)` only copies the cached array, so a repaint does no per-pixel work beyond
  the blit.
- **Which look** (`InventoryPanel.lookOf(slot)`):
  - The slot the panel flashes (the Toad House award) is `FULL` while `(frame & 24) != 0`, and `SILHOUETTE` otherwise.
    It is never hidden.
  - Otherwise, the selected slot is `FULL` while an inventory opened from the map is fully open. Every other slot,
    every slot during a flip, and every slot of the Toad House's panel (`openOn`, which selects nothing) are
    `SILHOUETTE`.
- **The selection** (`moveSelection(step, inventory)`): `toggle` opens the panel with column 0 selected, and
  `changeBank` selects column 0 again. Right and Left step a column, wrapping at the bank's ends and passing over
  empty slots. It moves only while the panel is fully open from the map and the inventory's first slot holds an item.
  `getSelectedSlot` is -1 with no selection. Every change bumps `revision`, so the bar repaints.

## 8. Awards

An item handed to the player through the inventory, by a Toad House chest (`kb/toad-house.md`, section 4) or a grant
key (section 10).

- **`game.hud.InventoryAward`** (item, slot, inventory, panel): `begin` opens the panel on the slot's bank. `tick`
  asks its planner for the flight once the panel is fully open and steps it each frame. On landing it adds the item
  (`Inventory.add`, over the last item when full) and the slot flashes. `isLanded` then holds.
- **`InventoryItemFlight`** (screen pixels of the 256 x 240 window): it starts with Y velocity -3 px a frame; each frame
  it moves, then gravity adds 2/16. It lands at y 208 (the status bar starts at 192, and the items' row is 16 below
  that). The X velocity is `(slotX - startX) / frames`, where `frames` is how long the fall takes, so it lands
  exactly on the slot. From 144 the flight is 65 frames and peaks 37.5 px up.
- **`InventoryItemFlightPlanner.toColumn(startX, startY, column)`** aims at a column's slot: its HUD x times 256 / 240,
  since the 240 px HUD fills the window's width. `PLAYFIELD_CENTRE_X` / `_Y` (120, 88) centre a 16 x 16 item in the
  256 x 192 playfield above the bar.
- **Drawn** by `InventoryItemFlightOverlayState`, a post view over the whole window, in whole pixels, from
  `GameEngine.inventoryAward` (null when none). It is created before the fade, so a fade darkens it. The engine drops
  the award on every level and map build.

## 9. Using an item

`WorldMapPlayer.useSelectedItem`, on a jump press while the panel is fully open with a selection:

- Only a power-up is used (`ItemType.isPowerUp`: the JSON's `powerUp` is set). Any other item stays where it is.
- **Per item** (`ItemType.powerUp`, `ItemType.useSound`): `SUPER_MUSHROOM` `NORMAL` / `POWER_UP`, `SUPER_LEAF`
  `RACCOON` / `TANOOKI`, `FIRE_FLOWER` `NORMAL` / `POWER_UP`. The Fire Flower gives Super until the fire suit exists
  (SMB3-124 changes its `powerUp` to the fire suit). As in the original, the current power-up does not matter: a
  Mushroom makes a Raccoon player Super.
- **At once:** the sound plays, `WorldMapRun.takePowerUp` keeps the power-up for the next level (and C's clear), and
  the player's sprite is rebuilt from `map/<mode>`, one or two cells high.
- **The shift-over:** `Inventory.remove(slot)` moves every later item one slot back and empties the last slot.
  `InventoryPanel.showItemUsed` then backs the bank shown up while its first slot is empty (not past bank 0), selects
  column 0 and flashes it: the blink of the original's hidden highlight. The panel repaints at once, without the
  original's partial redraw.
- **The puff** (`WorldMapPowerUpPoof`): 20 frames from the frame of use, the cleared-Level puff's frames
  (`sprites/map/level/poof/frame_0..4.png`, `kb/world-map-runtime.md`, section 15) for 5, 4, 4, 4 and 3 frames. It is
  32 x 32, a child of the player's node half a cell down and left, so it is centred on the player's cell, one layer
  step over the player. Every press is used up meanwhile. When it is over, `InventoryPanel.close` flips the panel
  shut without a sound. Closing stops any flash.

## 10. Granting an item (BUILD)

Ctrl+1, Ctrl+2 and Ctrl+3 (`kb/engine-mode.md`) grant a Super Mushroom, a Fire Flower and a Super Leaf on the map.
The original has nothing like it.

- **When:** the player stands, the map does not hold them, the panel is shut, no puff or grant runs, and the item is
  onboarded (`InventoryItemService.isOnboarded`). Otherwise the press does nothing.
- **Then** (`WorldMapPlayer.beginGrant`, `tickGrant`): an `InventoryAward` for `Inventory.nextSlot()` opens the panel on
  its bank with `INVENTORY_FLIP` and becomes the engine's award. Once the panel is open the item flies from
  (120, 88) to the slot. It lands, flashes for `GRANT_FLASH_FRAMES` (64) frames, and the panel then flips shut
  silently. Every press is used up from the key press to the start of that flip.

## 11. Tests
`InventoryTest`, `InventoryPanelTest` (the flip frame by frame, toggles, the flash, the selection), `InventoryItemLookTest`,
`HeadsUpDisplayInventoryRenderingTest`, `InventoryItemServiceTest`, `NitriteInventoryItemRepositoryTest`,
`WorldMapPlayerInventoryTest` (the bank and the selection), `WorldMapPlayerInventoryItemsTest` (using the power-ups, the puff
and the silent close, the grants and when they are refused), `WorldMapPowerUpPoofTest`, `InventoryAwardTest`,
`ItemTypeTest`, and `WorldMapMenuTest.theMenuOrder` for the menu.
