package house.x1337.app.smb3.ui.editor.component;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Where a resize adds or removes rows and columns. At the start they go at the top and the left, so the content that
 * stays moves down and right as the grid grows; at the end they go at the bottom and the right, and nothing moves.
 */
@Getter
@RequiredArgsConstructor
public enum GridResizeEdge {
    START("At the start (top and left): existing content moves down and right"),
    END("At the end (bottom and right): existing content stays in place");

    private final String label;

    public int shift(
        final int oldSize,
        final int newSize
    ) {
        return this == START ? newSize - oldSize : 0;
    }
}
