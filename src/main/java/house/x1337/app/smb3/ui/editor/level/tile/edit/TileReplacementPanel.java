package house.x1337.app.smb3.ui.editor.level.tile.edit;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.TileService;
import jakarta.annotation.PostConstruct;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;

import static house.x1337.app.smb3.enumeration.GameContext.LEVEL_SCENE;
import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static house.x1337.app.smb3.model.ui.tile.TileCapabilities.THUMB_SIZE;
import static java.awt.BorderLayout.CENTER;
import static java.awt.BorderLayout.NORTH;
import static java.awt.BorderLayout.SOUTH;
import static java.awt.Font.BOLD;
import static javax.swing.BorderFactory.createCompoundBorder;
import static javax.swing.BorderFactory.createEmptyBorder;
import static javax.swing.BorderFactory.createEtchedBorder;
import static javax.swing.ListSelectionModel.SINGLE_SELECTION;

/**
 * The "Replace an Existing Tile" section of the tile form: the tiles with a type of the loaded tile's context, of
 * which the chosen one takes the loaded tile's pixels on Replace. A tile is left out when another tile with those
 * pixels already has its type.
 */
@Prototype
@RequiredArgsConstructor
@Getter(AccessLevel.PACKAGE)
public class TileReplacementPanel extends JPanel {
    private final TileService tileService;
    private final JRadioButton radio = new JRadioButton("Replace an existing tile");
    private final DefaultListModel<Tile> tilesModel = new DefaultListModel<>();
    private final JList<Tile> tilesList = new JList<>(tilesModel);
    private final JButton replaceButton = new JButton("Replace");
    private boolean active;

    @PostConstruct
    void init() {
        final DefaultListCellRenderer cellRenderer = new DefaultListCellRenderer();
        tilesList.setCellRenderer((list, tile, index, selected, focused) -> {
            final JLabel cell = (JLabel) cellRenderer.getListCellRendererComponent(
                list,
                describe(tile),
                index,
                selected,
                focused
            );
            cell.setIcon(tile.toThumbnail());
            return cell;
        });
        tilesList.setSelectionMode(SINGLE_SELECTION);
        tilesList.setFixedCellHeight(THUMB_SIZE + 8);
        tilesList.addListSelectionListener(event -> updateEditing());
        layOut();
        load(null);
    }

    public void load(final Tile tile) {
        tilesModel.clear();
        if (tile != null) {
            tileService.getClassifiedTiles(tile.getContext() == WORLD_MAP ? WORLD_MAP : LEVEL_SCENE)
                .stream()
                .filter(target -> tileService.canTakePixels(target, tile))
                .forEach(tilesModel::addElement);
        }
        updateEditing();
    }

    public void setActive(final boolean active) {
        this.active = active;
        updateEditing();
    }

    public void onReplace(final Runnable action) {
        replaceButton.addActionListener(event -> action.run());
    }

    public boolean isReplaceable() {
        return replaceButton.isEnabled();
    }

    public Tile selectedTile() {
        return tilesList.getSelectedValue();
    }

    private void updateEditing() {
        tilesList.setEnabled(active);
        replaceButton.setEnabled(active && selectedTile() != null);
    }

    private String describe(final Tile tile) {
        final String description = tile.getDescription() == null ? "" : " " + tile.getDescription();
        return "<html><b>" + tile.getType().getLabel() + "</b><br><small>#" + tile.getId() + description
            + "</small></html>";
    }

    private void layOut() {
        setLayout(new BorderLayout(4, 4));
        setBorder(createCompoundBorder(createEtchedBorder(), createEmptyBorder(4, 4, 4, 4)));
        radio.setFont(radio.getFont().deriveFont(BOLD));
        add(radio, NORTH);

        final JScrollPane scroll = new JScrollPane(tilesList);
        scroll.setPreferredSize(new Dimension(300, 240));
        add(scroll, CENTER);

        final JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER));
        replaceButton.setPreferredSize(new Dimension(120, 28));
        footer.add(replaceButton);
        add(footer, SOUTH);
    }
}
