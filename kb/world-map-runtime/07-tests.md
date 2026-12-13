<!-- World map runtime -->
## 7. Tests

`WorldMapWalkTest` (a step and its timing, the bump, two directions, the hold pause and repeat, a new press, the way
back off a blocking cell, the map edge, standing, back to the step start), `WorldMapRunTest` (what can be walked, which
Level is entered, clearing and dying, a cleared panel's flip and its clearer, the sequence after a clear, a clear
without a flip and a death, the badge's player (after a death too), the brothers on their cells, the intro holding the
player, where a brother lands, meeting, beating and losing to a brother, what costs the turn, the world number, no
effect after a death, a castle or a pipe, a Toad House's poof and colour, a fortress's rubble), `WorldMapReturnTest`
(each stage's ticks, the flip's sound, a poof's stage, no effect, a march and its sound, the brothers animating in
place, a death), `WorldMapPoofTest` (the frames, the poof and crumble sounds, the pictures), `ClearedPanelColourTest`
(counting a tile's colours), `WorldMapPatrolTest` (section 9), `WorldMapIntroTest` (the card's 128 ticks, the wipe, the
stars' start, widest circle, twinkle and landing, the end on tick 175), `WorldMapIntroCardTest` (the text, the lives,
the icon, the wiped strips, an unknown character), `WorldMapPanelFlipTest` (the frames, the sound, the initial's
picture), `WorldMapPictureTest` (a layer with the Level number, a cleared panel, a fortress's rubble, the NPCs),
`WorldMapTesterSessionTest` (the round trip: entering with the sound and the power-up, finishing, the card's taker as
clearer, dying, a missing scene, R and level ends on the map, the tab title), `WorldMapTestRunTargetTest` (the label,
the Start tile check, what the run gets), `HeadsUpDisplayTimerRenderingTest` (000 on the map). Nothing tests the jME
side (`WorldMapScene`, `WorldMapScreen`, `WorldMapBrotherSprites`, `WorldMapPanelFlipSprite`, `WorldMapPoofSprite`,
`WorldMapPlayer`, `CameraState.setFramedBounds`, `GameEngine.buildWorldMap`); try it in the editor.
