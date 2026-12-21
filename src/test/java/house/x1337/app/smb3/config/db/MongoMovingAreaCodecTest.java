package house.x1337.app.smb3.config.db;

import house.x1337.app.smb3.config.db.mongo.CoordinatesCodec;
import house.x1337.app.smb3.config.db.mongo.IntArrayCodec;
import house.x1337.app.smb3.model.game.MovingArea;
import house.x1337.app.smb3.model.repository.LevelSceneRecord;
import org.bson.BsonDocument;
import org.bson.BsonDocumentReader;
import org.bson.BsonDocumentWriter;
import org.bson.codecs.Codec;
import org.bson.codecs.DecoderContext;
import org.bson.codecs.EncoderContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static house.x1337.app.smb3.enumeration.SoundEffect.CANNONBALL;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Encodes and decodes a level scene record holding a moving area through the codec registry {@link MongoDBConfig}
 * builds, so a missing registration fails here rather than on a save against a live database.
 */
class MongoMovingAreaCodecTest {
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("A scene's moving area, with or without a limit sound, survives the Mongo codec")
    void roundTripsThroughTheConfiguredCodec(final boolean withSound) {
        // Prepare
        final MongoDBConfig config = new MongoDBConfig();
        final Codec<LevelSceneRecord> codec = config
            .consolidatedCodecRegistry(config.customCodecRegistry(new IntArrayCodec(), new CoordinatesCodec()))
            .get(LevelSceneRecord.class);
        final MovingArea area = MovingArea.builder()
            .upperLeft(of(0, 2))
            .lowerRight(of(29, 16))
            .travelPixels(90)
            .playLimitSound(withSound)
            .limitSound(CANNONBALL)
            .soundAtHighest(withSound)
            .shake(false)
            .build();
        final LevelSceneRecord original = LevelSceneRecord.builder()
            .id("scene-1")
            .rows(27)
            .columns(30)
            .movingArea(area)
            .build();
        final BsonDocument document = new BsonDocument();

        // Execute
        codec.encode(new BsonDocumentWriter(document), original, EncoderContext.builder().build());
        final LevelSceneRecord decoded = codec.decode(
            new BsonDocumentReader(document),
            DecoderContext.builder().build()
        );

        // Verify
        assertThat(document.getDocument("movingArea").getInt32("travelPixels").getValue()).isEqualTo(90);
        assertThat(decoded.getMovingArea()).isEqualTo(area);
    }
}
