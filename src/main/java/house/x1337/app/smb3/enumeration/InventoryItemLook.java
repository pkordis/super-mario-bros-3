package house.x1337.app.smb3.enumeration;

/**
 * How the inventory draws an item: in all its colours, or as its two-colour silhouette on the panel, where each
 * colour of the picture turns black or transparent (so the panel shows through). In a silhouette the outline's black
 * stays black, white turns transparent, and every other colour, the item's body, turns black when the item has a
 * filled silhouette ({@link ItemType#isFilledSilhouette()}) and transparent otherwise. See kb/inventory.md,
 * "Selecting and flashing".
 *
 * <p>A channel of {@value #DARKEST} or less counts as black and one of {@value #LIGHTEST} or more as white, so a
 * picture's slight noise reads as the colour it stands for.
 */
public enum InventoryItemLook {
    FULL {
        @Override
        public int[] render(
            final int[] argb,
            final ItemType item
        ) {
            return argb.clone();
        }
    },
    SILHOUETTE {
        @Override
        public int[] render(
            final int[] argb,
            final ItemType item
        ) {
            final int[] silhouette = new int[argb.length];
            for (int pixel = 0; pixel < argb.length; pixel++) {
                silhouette[pixel] = isBlackInTheSilhouette(argb[pixel], item) ? BLACK : 0;
            }
            return silhouette;
        }
    };

    static final int DARKEST = 15;
    static final int LIGHTEST = 240;
    private static final int BLACK = 0xFF000000;

    /** @return a new picture of {@code item} in this look; {@code argb} is left as it is */
    public abstract int[] render(int[] argb, ItemType item);

    boolean isBlackInTheSilhouette(
        final int argb,
        final ItemType item
    ) {
        if (argb >>> 24 == 0) {
            return false;
        }
        final int red = argb >> 16 & 255;
        final int green = argb >> 8 & 255;
        final int blue = argb & 255;
        if (Math.max(red, Math.max(green, blue)) <= DARKEST) {
            return true;
        }
        if (Math.min(red, Math.min(green, blue)) >= LIGHTEST) {
            return false;
        }
        return item.isFilledSilhouette();
    }
}
