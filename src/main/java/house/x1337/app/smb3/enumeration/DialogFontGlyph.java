package house.x1337.app.smb3.enumeration;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Locale;

/**
 * The characters of the dialog font, the one Toad writes his message in: black ink on transparent paper, one 8 x 8 cell
 * each, in {@code font/dialog/<name in lower case>.png}. {@code DialogFont} writes them into a picture.
 *
 * <p>The font only has the characters listed here, so only texts made of them can be written with it.
 */
@Getter
@RequiredArgsConstructor
public enum DialogFontGlyph {
    EXCLAMATION('!'),
    LOWER_A('a'),
    LOWER_B('b'),
    LOWER_C('c'),
    LOWER_D('d'),
    LOWER_E('e'),
    LOWER_G('g'),
    LOWER_H('h'),
    LOWER_I('i'),
    LOWER_K('k'),
    LOWER_L('l'),
    LOWER_N('n'),
    LOWER_O('o'),
    LOWER_P('p'),
    LOWER_R('r'),
    LOWER_S('s'),
    LOWER_T('t'),
    LOWER_U('u'),
    LOWER_W('w'),
    LOWER_X('x'),
    LOWER_Y('y'),
    LOWER_Z('z'),
    PERIOD('.'),
    SPACE(' '),
    UPPER_I('I'),
    UPPER_L('L'),
    UPPER_P('P'),
    UPPER_Y('Y');

    private final char character;

    public String getFilename() {
        return name().toLowerCase(Locale.ROOT);
    }
}
