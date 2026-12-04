package house.x1337.app.smb3.ui.editor.component;

import house.x1337.app.smb3.model.game.PixelArea;

import java.util.List;

/** An editor grid enemies are placed on: it repaints, blinks refused placements and notes accepted ones. */
public interface EnemyPlacementGrid {
    /** Records an object placed during the current press and drag, which then never blinks as a blocker. */
    void notePlacement(PixelArea placed);
    void refusePlacement(List<PixelArea> blockers);
    void repaint();
}
