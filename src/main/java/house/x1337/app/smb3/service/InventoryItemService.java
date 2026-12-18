package house.x1337.app.smb3.service;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.InventoryItemLook;
import house.x1337.app.smb3.enumeration.ItemType;
import house.x1337.app.smb3.model.repository.InventoryItemRecord;
import house.x1337.app.smb3.repository.InventoryItemRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;

/**
 * The pictures of the items the inventory can hold, cached. An item is onboarded once it belongs to the world map and
 * has a picture; only onboarded items are given by a Toad House. Every picture is also kept in each
 * {@link InventoryItemLook}, rendered once as it is cached, so the inventory only copies it. See kb/inventory.md,
 * "Onboarding an item".
 */
@Slf4j
@Singleton
@RequiredArgsConstructor
public class InventoryItemService {
    public static final int ITEM_SIZE = TILE_SPRITE_SIZE;

    private final Map<ItemType, int[]> cache = new EnumMap<>(ItemType.class);
    private final Map<InventoryItemLook, Map<ItemType, int[]>> looks = new EnumMap<>(InventoryItemLook.class);
    private final InventoryItemRepository inventoryItemRepository;

    @PostConstruct
    public void initCache() {
        for (final InventoryItemRecord record : inventoryItemRepository.findAll()) {
            findItemType(record.getId()).ifPresent(type -> cachePicture(type, record.getArgbData()));
        }
        log.info("Inventory item cache initialised with {} entries.", cache.size());
    }

    public boolean isOnboarded(final ItemType item) {
        return item != null && item.belongsTo(WORLD_MAP) && cache.containsKey(item);
    }

    /** @return the onboarded items, by label */
    public List<ItemType> getOnboarded() {
        return Arrays.stream(ItemType.values())
            .filter(this::isOnboarded)
            .sorted((first, second) -> first.getLabel().compareToIgnoreCase(second.getLabel()))
            .toList();
    }

    /** @return the items that can be given a picture: those the world map uses, by label */
    public List<ItemType> getOnboardable() {
        return Arrays.stream(ItemType.values())
            .filter(item -> item.belongsTo(WORLD_MAP))
            .sorted((first, second) -> first.getLabel().compareToIgnoreCase(second.getLabel()))
            .toList();
    }

    public Optional<int[]> findPicture(final ItemType item) {
        return Optional.ofNullable(cache.get(item)).map(int[]::clone);
    }

    public Optional<int[]> findPicture(
        final ItemType item,
        final InventoryItemLook look
    ) {
        return Optional.ofNullable(looks.getOrDefault(look, Map.of()).get(item)).map(int[]::clone);
    }

    /**
     * @throws IllegalArgumentException when the picture is not exactly {@value #ITEM_SIZE} x {@value #ITEM_SIZE} or
     *                                  the item is not one the world map uses
     */
    public void save(
        final ItemType item,
        final BufferedImage picture
    ) {
        assertItemPicture(picture);
        if (!item.belongsTo(WORLD_MAP)) {
            throw new IllegalArgumentException(item.getLabel() + " is not an item the inventory can hold.");
        }
        final int[] argb = picture.getRGB(0, 0, ITEM_SIZE, ITEM_SIZE, null, 0, ITEM_SIZE);
        inventoryItemRepository.upsert(InventoryItemRecord.builder().id(item.name()).argbData(argb).build());
        cachePicture(item, argb);
        log.debug("Saved the picture of inventory item {}.", item);
    }

    /** Gives {@code item}'s picture to {@code replacement}, which loses its own; nothing happens for the same item. */
    public void reassign(
        final ItemType item,
        final ItemType replacement
    ) {
        if (item == replacement || !cache.containsKey(item)) {
            return;
        }
        if (!replacement.belongsTo(WORLD_MAP)) {
            throw new IllegalArgumentException(replacement.getLabel() + " is not an item the inventory can hold.");
        }
        final int[] argb = cache.remove(item);
        looks.values().forEach(pictures -> pictures.remove(item));
        inventoryItemRepository.delete(item.name());
        inventoryItemRepository.upsert(InventoryItemRecord.builder().id(replacement.name()).argbData(argb).build());
        cachePicture(replacement, argb);
    }

    public void assertItemPicture(final BufferedImage picture) {
        if (picture.getWidth() != ITEM_SIZE || picture.getHeight() != ITEM_SIZE) {
            throw new IllegalArgumentException("An item picture must be exactly %d x %d pixels; this one is %d x %d."
                .formatted(ITEM_SIZE, ITEM_SIZE, picture.getWidth(), picture.getHeight()));
        }
    }

    private void cachePicture(
        final ItemType item,
        final int[] argb
    ) {
        cache.put(item, argb);
        for (final InventoryItemLook look : InventoryItemLook.values()) {
            looks.computeIfAbsent(look, any -> new EnumMap<>(ItemType.class)).put(item, look.render(argb, item));
        }
    }

    private Optional<ItemType> findItemType(final String name) {
        return Arrays.stream(ItemType.values()).filter(type -> type.name().equals(name)).findFirst();
    }
}
