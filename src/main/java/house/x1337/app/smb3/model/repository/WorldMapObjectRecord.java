package house.x1337.app.smb3.model.repository;

import house.x1337.app.smb3.enumeration.WorldMapObjectTypeSingleTiled;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Builder.Default;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.dizitart.no2.repository.annotations.Entity;
import org.dizitart.no2.repository.annotations.Id;

import java.io.Serializable;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** A world map object, with the id of the tile it was created with. */
@Entity(
    value = "worldMapObjects"
)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public final class WorldMapObjectRecord implements Serializable {
    @Id
    private int id;
    private String type;
    private String description;
    @Default
    private Map<String, Object> data = new HashMap<>();

    /** @return the type the record names, empty for none or for a type that no longer exists */
    public Optional<WorldMapObjectTypeSingleTiled> findWorldMapObjectType() {
        return Arrays.stream(WorldMapObjectTypeSingleTiled.values())
            .filter(objectType -> objectType.name().equals(type))
            .findFirst();
    }
}
