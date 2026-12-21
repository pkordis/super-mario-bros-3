package house.x1337.app.smb3.repository.nitrite;

import house.x1337.app.smb3.config.db.NitriteJacksonMapper;
import house.x1337.app.smb3.model.game.MovingArea;
import house.x1337.app.smb3.model.repository.CameraTimelineEntryRecord;
import house.x1337.app.smb3.model.repository.EnemyPlacementRecord;
import house.x1337.app.smb3.model.repository.LevelSceneRecord;
import house.x1337.app.smb3.model.repository.LevelSceneRecord.LevelSceneLayerData;
import org.dizitart.no2.Nitrite;
import org.dizitart.no2.collection.Document;
import org.dizitart.no2.collection.NitriteCollection;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.NON_PLAYABLE_CHARACTERS;
import static house.x1337.app.smb3.enumeration.MusicTrack.ATHLETIC;
import static house.x1337.app.smb3.enumeration.ScrollMode.PLAYER_DRIVEN;
import static house.x1337.app.smb3.enumeration.ScrollMode.XY_TO_TIME_FUNCTION;
import static house.x1337.app.smb3.enumeration.ScrollMode.X_AXIS_AUTO_SLOW;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.dizitart.no2.common.module.NitriteModule.module;

/**
 * Runs the Nitrite scene repository's lookups against an in-memory database with the production Jackson mapper.
 */
class NitriteLevelSceneRepositoryTest {
    private Nitrite nitrite;
    private NitriteLevelSceneRepository repository;

    @BeforeEach
    void prepare() {
        nitrite = Nitrite.builder()
            .loadModule(module(new NitriteJacksonMapper()))
            .openOrCreate();
        repository = new NitriteLevelSceneRepository(nitrite.getRepository(LevelSceneRecord.class));
    }

    @AfterEach
    void tearDown() {
        nitrite.close();
    }

    @Test
    @DisplayName("A scene is found by its id, and an unknown id finds nothing")
    void findsASceneById() {
        // Prepare
        repository.upsert(record("scene-1", "1-1"));
        repository.upsert(record("scene-2", "1-1 bonus room"));

        // Execute & Verify
        assertThat(repository.findById("scene-2").orElseThrow().getTitle()).isEqualTo("1-1 bonus room");
        assertThat(repository.findById("missing")).isEmpty();
    }

    @Test
    @DisplayName("A scene's moving area is stored on the scene document and read back, without a sound included")
    void storesTheMovingArea() {
        // Prepare
        final MovingArea area = MovingArea.builder()
            .upperLeft(of(0, 2))
            .lowerRight(of(29, 16))
            .travelPixels(90)
            .playLimitSound(false)
            .shake(false)
            .build();
        final LevelSceneRecord withArea = record("scene-1", "1-F");
        withArea.setMovingArea(area);

        // Execute
        repository.upsert(withArea);

        // Verify
        assertThat(repository.findById("scene-1").orElseThrow().getMovingArea()).isEqualTo(area);
    }

    @Test
    @DisplayName("Every scene's title is listed under its id, untitled ones included")
    void listsEveryTitleById() {
        // Prepare
        repository.upsert(record("scene-1", "1-1"));
        repository.upsert(record("scene-2", null));

        // Execute
        final Map<String, String> titles = repository.findTitlesById();

        // Verify
        assertThat(titles).hasSize(2).containsEntry("scene-1", "1-1").containsEntry("scene-2", null);
    }

    @Test
    @DisplayName("The NPC layer's enemy placements are stored on the scene document and read back")
    void storesTheEnemyPlacements() {
        // Prepare
        final LevelSceneRecord withEnemies = record("scene-1", "1-2");
        withEnemies.setLayers(Map.of(NON_PLAYABLE_CHARACTERS.name(), LevelSceneLayerData.builder()
            .type(NON_PLAYABLE_CHARACTERS)
            .tileIds(new int[] {0})
            .enemyPlacements(List.of(new EnemyPlacementRecord("goomba", 1719, 367)))
            .build()));
        repository.upsert(withEnemies);

        // Execute
        final LevelSceneRecord read = repository.findById("scene-1").orElseThrow();

        // Verify
        assertThat(read.getLayers().get(NON_PLAYABLE_CHARACTERS.name()).getEnemyPlacements())
            .containsExactly(new EnemyPlacementRecord("goomba", 1719, 367));
    }

    @Test
    @DisplayName("The level completion card's cell is stored on the scene document and read back")
    void storesTheLevelCompletionCard() {
        // Prepare
        final LevelSceneRecord withCard = record("scene-1", "1-1");
        withCard.setLevelCompletionCard(of(168, 21));
        repository.upsert(withCard);
        repository.upsert(record("scene-2", "1-1 bonus room"));

        // Execute
        final LevelSceneRecord readWithCard = repository.findById("scene-1").orElseThrow();
        final LevelSceneRecord readWithoutCard = repository.findById("scene-2").orElseThrow();

        // Verify
        assertThat(readWithCard.getLevelCompletionCard()).isEqualTo(of(168, 21));
        assertThat(readWithoutCard.getLevelCompletionCard()).isNull();
    }

    @Test
    @DisplayName("A scene's background music is stored by name and read back; a scene without one reads null")
    void storesTheBackgroundMusic() {
        // Prepare
        final LevelSceneRecord withMusic = record("scene-1", "1-1");
        withMusic.setBackgroundMusic(ATHLETIC);
        repository.upsert(withMusic);
        repository.upsert(record("scene-2", "1-1 bonus room"));

        // Execute
        final LevelSceneRecord readWithMusic = repository.findById("scene-1").orElseThrow();
        final LevelSceneRecord readWithoutMusic = repository.findById("scene-2").orElseThrow();

        // Verify
        assertThat(readWithMusic.getBackgroundMusic()).isEqualTo(ATHLETIC);
        assertThat(readWithoutMusic.getBackgroundMusic()).isNull();
    }

    @Test
    @DisplayName("A scene document written before the field existed reads with no background music")
    void aDocumentWithoutTheFieldReadsNull() {
        // Prepare
        final LevelSceneRecord legacy = record("scene-1", "1-1");
        repository.upsert(legacy);
        nitrite.getRepository(LevelSceneRecord.class).getDocumentCollection()
            .find()
            .forEach(document -> {
                document.remove("backgroundMusic");
                nitrite.getRepository(LevelSceneRecord.class).getDocumentCollection().update(document);
            });

        // Execute
        final LevelSceneRecord read = repository.findById("scene-1").orElseThrow();

        // Verify
        assertThat(read.getTitle()).isEqualTo("1-1");
        assertThat(read.getBackgroundMusic()).isNull();
    }

    @Test
    @DisplayName("A scene's scroll mode and camera timeline are stored on the scene document and read back")
    void storesTheScrollModeAndTimeline() {
        // Prepare
        final LevelSceneRecord withTimeline = record("scene-1", "Airship");
        withTimeline.setScrollMode(XY_TO_TIME_FUNCTION);
        withTimeline.setCameraTimeline(List.of(
            new CameraTimelineEntryRecord(0, 0, 239),
            new CameraTimelineEntryRecord(1, 1, 238)
        ));
        repository.upsert(withTimeline);
        final LevelSceneRecord autoScrolled = record("scene-2", "1-4");
        autoScrolled.setScrollMode(X_AXIS_AUTO_SLOW);
        repository.upsert(autoScrolled);

        // Execute
        final LevelSceneRecord readWithTimeline = repository.findById("scene-1").orElseThrow();
        final LevelSceneRecord readAutoScrolled = repository.findById("scene-2").orElseThrow();

        // Verify
        assertThat(readWithTimeline.getScrollMode()).isEqualTo(XY_TO_TIME_FUNCTION);
        assertThat(readWithTimeline.getCameraTimeline()).containsExactly(
            new CameraTimelineEntryRecord(0, 0, 239),
            new CameraTimelineEntryRecord(1, 1, 238)
        );
        assertThat(readAutoScrolled.getScrollMode()).isEqualTo(X_AXIS_AUTO_SLOW);
        assertThat(readAutoScrolled.getCameraTimeline()).isNull();
    }

    @Test
    @DisplayName("A scene document written before the fields existed reads player driven, with no timeline")
    void aDocumentWithoutTheScrollFieldsReadsPlayerDriven() {
        // Prepare
        final LevelSceneRecord legacy = record("scene-1", "1-1");
        legacy.setScrollMode(X_AXIS_AUTO_SLOW);
        legacy.setCameraTimeline(List.of(new CameraTimelineEntryRecord(0, 0, 0)));
        repository.upsert(legacy);
        final NitriteCollection collection = nitrite.getRepository(LevelSceneRecord.class).getDocumentCollection();
        final List<Document> stored = collection.find().toList();
        for (final Document document : stored) {
            collection.remove(document);
            document.remove("scrollMode");
            document.remove("cameraTimeline");
            collection.insert(document);
        }

        // Execute
        final LevelSceneRecord read = repository.findById("scene-1").orElseThrow();

        // Verify
        assertThat(read.getTitle()).isEqualTo("1-1");
        assertThat(read.getScrollMode()).isEqualTo(PLAYER_DRIVEN);
        assertThat(read.getCameraTimeline()).isNull();
    }

    private static LevelSceneRecord record(final String id, final String title) {
        return LevelSceneRecord.builder()
            .id(id)
            .title(title)
            .rows(5)
            .columns(4)
            .build();
    }
}
