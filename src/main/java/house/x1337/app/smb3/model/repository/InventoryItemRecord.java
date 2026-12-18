package house.x1337.app.smb3.model.repository;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.dizitart.no2.repository.annotations.Entity;
import org.dizitart.no2.repository.annotations.Id;

import java.io.Serializable;

/** The picture of an item the inventory can hold, 16 x 16, keyed by the item's name. */
@Entity(
    value = "inventoryItems"
)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public final class InventoryItemRecord implements Serializable {
    @Id
    private String id;
    private int[] argbData;
}
