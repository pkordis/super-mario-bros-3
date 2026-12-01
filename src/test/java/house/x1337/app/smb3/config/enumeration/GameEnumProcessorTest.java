package house.x1337.app.smb3.config.enumeration;

import house.x1337.app.smb3.enumeration.PipePortalType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.lang.reflect.Field;

import static org.assertj.core.api.Assertions.assertThat;

class GameEnumProcessorTest {
    @AfterEach
    void tearDown() {
        new GameEnumHydrator().hydrate(PipePortalType.class);
    }

    @Test
    @DisplayName("Starting the Spring context hydrates the game enums before any bean is created")
    void theContextHydratesTheGameEnums() throws ReflectiveOperationException {
        // Prepare
        final Field label = PipePortalType.class.getDeclaredField("label");
        label.setAccessible(true);
        label.set(PipePortalType.IN, null);

        // Execute
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(
            GameEnumProcessor.class
        )) {
            // Verify
            assertThat(context.isActive()).isTrue();
            assertThat(PipePortalType.IN.getLabel()).isEqualTo("In");
        }
    }
}
