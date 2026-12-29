package house.x1337.app.smb3.ui.editor.level.tab;

import house.x1337.app.smb3.annotation.Singleton;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.DefaultResourceLoader;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

import javax.imageio.ImageIO;

/** The disc drawn where a placed Roto-Disc starts its way round, on the editor grid. */
@Slf4j
@Singleton
public class RotoDiscStartPicture {
    static final String RESOURCE = "classpath:sprites/enemy/rotodisc/normal/0/rotodisc_frame_1_palette_2.png";

    @Getter(lazy = true)
    private final BufferedImage image = read();

    private BufferedImage read() {
        try (final InputStream input = new DefaultResourceLoader().getResource(RESOURCE).getInputStream()) {
            return ImageIO.read(input);
        } catch (final IOException e) {
            log.error("Failed to load the Roto-Disc start picture: {}", RESOURCE, e);
            return null;
        }
    }
}
