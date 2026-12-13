<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Carrying (SMB3-9) -->
### The carry frames are not all their mode's size

`normal`'s three hold poses are **16x32**, and `facing_forward.png` is 16x32 in both `normal` and
`raccoon`; raccoon's hold poses are 24x32 and `shrunk` is 16x16 throughout. Both modes' `QUAD_WIDTH` is
a fixed 24px, so routing a 16px frame through the mode quad stretches it 1.5x *and* mis-places the
right-facing flip, since `rightPadding` assumes slack the frame does not have.

The fix is `LevelScenePlayerAnimator.rebuildWithTextureDerivedQuad`, which takes the quad from the image
and the padding from `width - 16`. That is correct for **every** hold and face-forward frame in all
three modes with no per-frame table — which is what the alternative,
`RaccoonAnimator.tailAttackFrameWidth`, is. It has to be a separate method because
`BaseLevelScenePlayerAnimator` overrides the three-argument `rebuildWithTexture` as `final` to bind it
to the mode's specifications.

The `kick` frame is **not** covered by this and will need its own handling: it is right-anchored with
the foot overhanging leftward, which neither `rightPadding` nor the texture-derived padding can express.
`NormalAnimatorAssetsTest.theKickFrameIsRightAnchored` says so already.
