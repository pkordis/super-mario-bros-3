package house.x1337.app.smb3.ui.editor.map.menu.file;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import house.x1337.app.smb3.ui.editor.menu.FileMenuContribution;
import house.x1337.app.smb3.ui.editor.tab.core.BaseEditorTab;
import lombok.RequiredArgsConstructor;

import javax.swing.JMenuItem;
import java.util.List;

@Singleton
@RequiredArgsConstructor
public class WorldMapFileMenuContribution implements FileMenuContribution {
    private final SaveWorldMapMenuItem saveWorldMapMenuItem;

    @Override
    public boolean appliesTo(final BaseEditorTab activeTab) {
        return activeTab instanceof WorldMapEditorTab;
    }

    @Override
    public List<JMenuItem> getItems() {
        return List.of(saveWorldMapMenuItem);
    }
}
