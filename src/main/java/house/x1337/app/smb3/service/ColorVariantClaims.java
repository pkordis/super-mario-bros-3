package house.x1337.app.smb3.service;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.ColorVariantKey;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.model.game.levelobject.ObjectStamp;
import house.x1337.app.smb3.model.repository.LevelObjectRecord;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The color variants the stored stamps hold. No two stamps of one key (kind, type and a level object's data) may hold
 * the same variant: the editor asks here before it saves one. See kb/color-variants.md.
 */
@Singleton
@RequiredArgsConstructor
public class ColorVariantClaims {
    private final EnemyStampService enemyStampService;
    private final ObjectStampService objectStampService;
    private final LevelObjectService levelObjectService;

    /**
     * @param ownId the stamp being saved, which may keep its own variant; {@code null} for a new stamp
     * @return the name of the other stamp of {@code key} that holds {@code variant}
     */
    public Optional<String> findHolder(
        final ColorVariantKey key,
        final ColorVariant variant,
        final String ownId
    ) {
        return claims()
            .filter(claim -> claim.key().equals(key) && claim.variant().equals(variant))
            .filter(claim -> !claim.id().equals(ownId))
            .map(Claim::name)
            .findFirst();
    }

    /** @return the variants no stamp of {@code key} holds yet, in number order */
    public List<ColorVariant> findFree(final ColorVariantKey key) {
        final Set<ColorVariant> taken = claims()
            .filter(claim -> claim.key().equals(key))
            .map(Claim::variant)
            .collect(Collectors.toSet());
        return ColorVariant.DEFAULT.all().stream().filter(variant -> !taken.contains(variant)).toList();
    }

    private Stream<Claim> claims() {
        final Stream<Claim> enemies = enemyStampService.findAll().stream()
            .filter(EnemyStamp::hasColorVariants)
            .map(stamp -> new Claim(stamp.colorVariantKey(), stamp.getId(), stamp.getName(), stamp.colorVariant()));
        final Stream<Claim> objects = objectStampService.findAll().stream()
            .map(this::claimOf);
        final Stream<Claim> levelObjects = levelObjectService.findAll().stream()
            .filter(record -> record.getType() != null)
            .map(this::claimOf);
        return Stream.of(enemies, objects, levelObjects).flatMap(stream -> stream);
    }

    private Claim claimOf(final ObjectStamp stamp) {
        return new Claim(stamp.colorVariantKey(), stamp.getId(), stamp.getName(), stamp.colorVariant());
    }

    private Claim claimOf(final LevelObjectRecord record) {
        final String type = record.findLevelObjectType().map(LevelObjectType::getLabel).orElse(record.getType());
        final String description = record.getDescription() == null ? "" : " - " + record.getDescription();
        return new Claim(
            record.colorVariantKey(),
            String.valueOf(record.getId()),
            type + " #" + record.getId() + description,
            record.colorVariant()
        );
    }

    private record Claim(
        ColorVariantKey key,
        String id,
        String name,
        ColorVariant variant
    ) {}
}
