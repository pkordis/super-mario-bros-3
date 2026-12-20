package house.x1337.app.smb3.game.object.level.effect;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.model.game.Coordinates;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.List;

import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

class LavaSplashTimelineTest {

    @Test
    @DisplayName("It grows through three pictures, breaks into droplets and is over 31 ticks after it starts")
    void itGrowsThenBreaksIntoDroplets() {
        // Prepare
        final LavaSplashTimeline timeline = new LavaSplashTimeline();
        final List<Integer> pictures = new ArrayList<>();
        int ticks = 0;

        // Execute
        while (!timeline.isOver()) {
            ticks++;
            timeline.advance(ticks);
            pictures.add(timeline.pictureIndex());
        }

        // Verify
        assertThat(ticks).isEqualTo(31);
        assertThat(pictures.stream().distinct().toList()).containsExactly(0, 1, 2, 3);
        assertThat(pictures.subList(0, 4)).containsOnly(0);
    }

    @Test
    @DisplayName("The droplets drift apart by up to 2 px, sink a pixel every other tick and sparkle 2 ticks in 4")
    void theDropletsDriftSinkAndSparkle() {
        // Prepare
        final LavaSplashTimeline timeline = new LavaSplashTimeline();
        final List<Integer> spreads = new ArrayList<>();
        final List<Boolean> sparkles = new ArrayList<>();
        int ticks = 0;
        int sunkWhenBroken = -1;

        // Execute
        while (!timeline.isOver()) {
            ticks++;
            timeline.advance(ticks);
            if (timeline.isBrokenIntoDroplets() && !timeline.isOver()) {
                sunkWhenBroken = sunkWhenBroken < 0 ? timeline.getSunkPixels() : sunkWhenBroken;
                spreads.add(timeline.spreadPixels());
                sparkles.add(timeline.isSparkling(ticks));
            }
        }

        // Verify
        assertThat(spreads.stream().distinct().toList()).containsExactly(0, 1, 2);
        assertThat(timeline.getSunkPixels() - sunkWhenBroken).isBetween(7, 9);
        assertThat(sparkles.subList(0, 4)).containsExactly(false, true, true, false);
    }

    @Test
    @DisplayName("A splash sits 19 px into the 16 px band of the point 4 px above where it is made")
    void aSplashSitsOnTheSurfaceBand() {
        // Prepare
        final LavaSplashMotionManager manager = new LavaSplashMotionManager();
        try (MockedStatic<StaticBeanFactory> beans = mockStatic(StaticBeanFactory.class)) {
            beans.when(() -> StaticBeanFactory.getBean(eq(LavaSplashAnimation.class), any(), any(), any()))
                .thenReturn(mock(LavaSplashAnimation.class));

            // Execute
            final Coordinates topLeft = manager.splashAt(mock(GameEngine.class), 104.5, 374.25);

            // Verify
            assertThat(topLeft).as("374 - 4 is in the band from 368").isEqualTo(of(104, 368 + 19));
            assertThat(manager.getActiveAnimations()).hasSize(1);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"sprites/effect/splash/", "sprites/fortress/effect/splash/"})
    @DisplayName("Every half the splash shows is there, by default and in a fortress")
    void everyHalfIsThere(final String folder) {
        // Prepare
        final List<String> names = new ArrayList<>();
        for (final String picture : List.of(
            "splash_1", "splash_2", "splash_3", "droplet", "droplet_sparkle_0", "droplet_sparkle_1", "droplet_sparkle_2"
        )) {
            names.add(picture + "_left.png");
            names.add(picture + "_right.png");
        }

        // Execute & Verify
        assertThat(names).allSatisfy(name -> assertThat(getClass().getClassLoader().getResource(folder + name))
            .as(name)
            .isNotNull());
    }
}