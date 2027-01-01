package house.x1337.app.smb3.ui.editor.map.level;

import house.x1337.app.smb3.game.map.Level;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Which of a map's brothers a Hammer Bro variant is for, and which it is not, each kept in the map's order of the
 * brothers. An id that names no brother of the map any more is dropped.
 */
public final class HammerBroVariantAssociations {
    private final List<Level> brothers;
    private final List<String> associatedIds = new ArrayList<>();

    public HammerBroVariantAssociations(
        final List<Level> brotherLevels,
        final Collection<String> associatedIds
    ) {
        this.brothers = List.copyOf(brotherLevels);
        brothers.stream()
            .map(Level::getId)
            .filter(associatedIds::contains)
            .forEach(this.associatedIds::add);
    }

    public List<Level> getAvailable() {
        return brothers.stream().filter(level -> !associatedIds.contains(level.getId())).toList();
    }

    public List<Level> getAssociated() {
        return brothers.stream().filter(level -> associatedIds.contains(level.getId())).toList();
    }

    public void associate(final Collection<Level> levels) {
        final Set<String> ids = idsOf(levels);
        final List<String> kept = new ArrayList<>(associatedIds);
        associatedIds.clear();
        brothers.stream()
            .map(Level::getId)
            .filter(id -> kept.contains(id) || ids.contains(id))
            .forEach(associatedIds::add);
    }

    public void dissociate(final Collection<Level> levels) {
        associatedIds.removeAll(idsOf(levels));
    }

    public List<String> getAssociatedIds() {
        return List.copyOf(associatedIds);
    }

    private Set<String> idsOf(final Collection<Level> levels) {
        return levels.stream().map(Level::getId).collect(Collectors.toSet());
    }
}
