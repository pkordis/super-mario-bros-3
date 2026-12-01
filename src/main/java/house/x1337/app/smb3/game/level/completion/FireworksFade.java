package house.x1337.app.smb3.game.level.completion;

import house.x1337.app.smb3.annotation.GameEnum;
import lombok.AccessLevel;
import lombok.Getter;

/**
 * How far the fireworks have faded in, step by step from the middle out: {@link #getStep()} is the step's place in
 * the fade, 1 first, whatever order the constants are declared in. Each step is a grid of 16 x 16 px blocks read
 * from its text file: {@code 'b'} bright, {@code 'd'} dim, {@code '.'} not seen yet. {@link #isBright} and
 * {@link #isSeen} take a cell of the fireworks' 16 x 16 cell area, two cells to a block.
 */
@Getter
@GameEnum
public enum FireworksFade implements CharacterGridResource {
    ALL_BRIGHT,
    ALMOST_ALL_BRIGHT,
    INNER_BRIGHT,
    MIDDLE,
    MIDDLE_BRIGHT;

    static final int BLOCKS = 8;
    static final int BLOCK_CELLS = 2;
    static final String BLOCK_CHARACTERS = "bd.";

    private int step;
    private String path;
    @Getter(AccessLevel.NONE)
    private String[] blocks;

    public boolean isBright(
        final int column,
        final int row
    ) {
        return blockAt(column, row) == 'b';
    }

    public boolean isSeen(
        final int column,
        final int row
    ) {
        return blockAt(column, row) != '.';
    }

    private char blockAt(
        final int column,
        final int row
    ) {
        if (blocks == null) {
            blocks = readGrid(path, BLOCKS, BLOCK_CHARACTERS);
        }
        return blocks[row / BLOCK_CELLS].charAt(column / BLOCK_CELLS);
    }
}
