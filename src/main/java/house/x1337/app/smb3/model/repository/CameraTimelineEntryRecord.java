package house.x1337.app.smb3.model.repository;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public final class CameraTimelineEntryRecord implements Serializable {
    private int tick;
    private int x;
    private int y;
}
