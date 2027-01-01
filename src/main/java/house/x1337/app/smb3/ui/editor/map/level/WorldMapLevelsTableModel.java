package house.x1337.app.smb3.ui.editor.map.level;

import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;

import javax.swing.table.AbstractTableModel;
import java.util.Comparator;
import java.util.List;

import static house.x1337.app.smb3.enumeration.LevelAnchor.TILE;

/** The Levels of a world map tab, top to bottom then left to right, with what is wrong with each, if anything. */
public class WorldMapLevelsTableModel extends AbstractTableModel {
    private static final List<String> COLUMNS = List.of(
        "Cell",
        "On",
        "Number",
        "Level scene",
        "Description",
        "Problem"
    );

    private final transient WorldMapEditorTab tab;
    private transient List<Level> rows = List.of();

    public WorldMapLevelsTableModel(final WorldMapEditorTab tab) {
        this.tab = tab;
        reload();
    }

    public void reload() {
        rows = tab.getLevels()
            .stream()
            .sorted(Comparator.comparingInt((Level level) -> level.getCell().y())
                .thenComparingInt(level -> level.getCell().x()))
            .toList();
        fireTableDataChanged();
    }

    public Level getLevelAt(final int row) {
        return rows.get(row);
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.size();
    }

    @Override
    public String getColumnName(final int column) {
        return COLUMNS.get(column);
    }

    @Override
    public Object getValueAt(final int row, final int column) {
        final Level level = rows.get(row);
        return switch (column) {
            case 0 -> "col=" + level.getCell().x() + " row=" + level.getCell().y();
            case 1 -> level.getAnchor().getLabel();
            case 2 -> level.getNumber() == 0 ? "" : String.valueOf(level.getNumber());
            case 3 -> tab.getLevelSceneTitles().getOrDefault(level.getLevelSceneId(), "");
            case 4 -> level.getDescription() == null ? "" : level.getDescription();
            default -> problemOf(level);
        };
    }

    String problemOf(final Level level) {
        if (!tab.getLevelSceneTitles().containsKey(level.getLevelSceneId())) {
            return "Missing scene";
        }
        if (!tab.hasAnchor(level)) {
            return level.getAnchor() == TILE ? "No level tile on its cell" : "No NPC on its cell";
        }
        if (tab.isBrotherVariantLevel(level) && hasNoBrother(level)) {
            return "No brother";
        }
        return "";
    }

    private boolean hasNoBrother(final Level level) {
        return tab.findBrotherLevels()
            .stream()
            .noneMatch(brother -> level.getBrotherLevelIds().contains(brother.getId()));
    }
}
