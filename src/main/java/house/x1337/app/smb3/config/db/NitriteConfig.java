package house.x1337.app.smb3.config.db;

import house.x1337.app.smb3.model.repository.EnemyRecord;
import house.x1337.app.smb3.model.repository.InventoryItemRecord;
import house.x1337.app.smb3.model.repository.LevelObjectRecord;
import house.x1337.app.smb3.model.repository.LevelRecord;
import house.x1337.app.smb3.model.repository.LevelSceneRecord;
import house.x1337.app.smb3.model.repository.ObjectStampRecord;
import house.x1337.app.smb3.model.repository.PortalRecord;
import house.x1337.app.smb3.model.repository.TileRecord;
import house.x1337.app.smb3.model.repository.WorldMapObjectRecord;
import house.x1337.app.smb3.model.repository.WorldMapRecord;
import org.dizitart.no2.Nitrite;
import org.dizitart.no2.mvstore.MVStoreModule;
import org.dizitart.no2.repository.ObjectRepository;
import org.dizitart.no2.store.StoreModule;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static org.dizitart.no2.common.module.NitriteModule.module;

@Configuration
@ConditionalOnProperty(name = "db.provider", havingValue = "NITRITE", matchIfMissing = true)
public class NitriteConfig {
    @Bean
    StoreModule storeModule(
        @Value("${db.nitrite.file-path:./smb3.db}") final String filePath,
        @Value("${db.nitrite.compress:false}") final boolean compress
    ) {
        return MVStoreModule.withConfig()
            .filePath(filePath)
            .compress(compress)
            .build();
    }

    @Bean
    Nitrite nitrite(final StoreModule storeModule) {
        return Nitrite.builder()
            .loadModule(storeModule)
            .loadModule(module(new NitriteJacksonMapper()))
            .openOrCreate("Mario", "1337");
    }

    @Bean
    ObjectRepository<TileRecord> spriteRepository(final Nitrite nitrite) {
        return nitrite.getRepository(TileRecord.class);
    }

    @Bean
    ObjectRepository<LevelSceneRecord> levelSceneEnvironmentRepository(final Nitrite nitrite) {
        return nitrite.getRepository(LevelSceneRecord.class);
    }

    @Bean
    ObjectRepository<LevelObjectRecord> levelObjectRepository(final Nitrite nitrite) {
        return nitrite.getRepository(LevelObjectRecord.class);
    }

    @Bean
    ObjectRepository<EnemyRecord> enemyObjectRepository(final Nitrite nitrite) {
        return nitrite.getRepository(EnemyRecord.class);
    }

    @Bean
    ObjectRepository<ObjectStampRecord> objectStampObjectRepository(final Nitrite nitrite) {
        return nitrite.getRepository(ObjectStampRecord.class);
    }

    @Bean
    ObjectRepository<PortalRecord> portalObjectRepository(final Nitrite nitrite) {
        return nitrite.getRepository(PortalRecord.class);
    }

    @Bean
    ObjectRepository<WorldMapRecord> worldMapObjectRepository(final Nitrite nitrite) {
        return nitrite.getRepository(WorldMapRecord.class);
    }

    @Bean
    ObjectRepository<WorldMapObjectRecord> worldMapObjectRecordRepository(final Nitrite nitrite) {
        return nitrite.getRepository(WorldMapObjectRecord.class);
    }

    @Bean
    ObjectRepository<LevelRecord> worldMapLevelObjectRepository(final Nitrite nitrite) {
        return nitrite.getRepository(LevelRecord.class);
    }

    @Bean
    ObjectRepository<InventoryItemRecord> inventoryItemRecordRepository(final Nitrite nitrite) {
        return nitrite.getRepository(InventoryItemRecord.class);
    }
}
