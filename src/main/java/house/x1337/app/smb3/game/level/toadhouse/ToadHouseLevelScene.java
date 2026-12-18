package house.x1337.app.smb3.game.level.toadhouse;

import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.engine.level.LevelSceneContext;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.map.ToadHouseTreasure;
import house.x1337.app.smb3.game.player.Player;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.game.text.DialogFont;
import house.x1337.app.smb3.service.InventoryItemService;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Optional;
import java.util.Random;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.game.map.ToadHouseTreasure.STANDARD;
import static java.util.List.copyOf;
import static java.util.Objects.requireNonNullElse;

/**
 * The scene every Toad House Level enters: the visit to its chests, given by the Level's treasure, Toad standing in it
 * and Toad's message typed on the board, which holds the player while it starts.
 */
@RequiredArgsConstructor
public final class ToadHouseLevelScene implements LevelSceneContext {
    private final GameEngine gameEngine;
    private final ToadHouseTreasure treasure;
    private final Random random = new Random();

    private ToadHouseVisit visit;
    private ToadNpc toadNpc;
    private ToadMessage message;
    private ToadMessageBoard messageBoard;

    @Override
    public void setUp() {
        final LevelScene levelScene = gameEngine.getLevelScene();
        final List<ToadHouseChest> chests = new ToadHouseChestFinder().find(levelScene);
        if (!chests.isEmpty()) {
            final InventoryItemService inventoryItemService = getBean(InventoryItemService.class);
            visit = new ToadHouseVisit(gameEngine, new ToadHouse(
                copyOf(chests),
                requireNonNullElse(treasure, STANDARD),
                inventoryItemService::isOnboarded,
                () -> random.nextInt(Integer.MAX_VALUE),
                gameEngine.getPlayerData().getInventory(),
                gameEngine.getInventoryPanel()
            ));
        }
        if (levelScene.getToadSpawnPoint() != null) {
            toadNpc = new ToadNpc(levelScene.getToadSpawnPoint(), gameEngine.getCollisionGrid()::isGroundSolidTile);
            toadNpc.show(gameEngine);
        }
        message = new ToadMessage(ToadMessage.STANDARD);
        messageBoard = new ToadMessageBoard(message, new DialogFont());
        messageBoard.show(gameEngine);
    }

    /** A walk started on the scene's one free frame shows its first picture as Toad's message freezes the player. */
    @Override
    public void onPlayerSpawned(final Player player) {
        if (player instanceof final LevelScenePlayer levelPlayer) {
            levelPlayer.startWalkCycle();
        }
    }

    /** The award plays on while it halts everything else; the message waits only while a blocking fade halts it. */
    @Override
    public void tick() {
        if (visit != null) {
            visit.tick();
        }
        if (message == null || gameEngine.getFadingEngine().isHaltingGameplay()) {
            return;
        }
        message.tick().ifPresent(getBean(SoundPlayer.class)::play);
        if (findPlayerOne().orElse(null) instanceof final LevelScenePlayer levelPlayer) {
            levelPlayer.getInputHandler().holdPlayerInput(message.isHoldingThePlayer());
            levelPlayer.setFrozen(message.isHoldingThePlayer());
        }
    }

    @Override
    public void tickGameplay() {
        if (toadNpc != null) {
            findPlayerOne().ifPresent(toadNpc::tick);
        }
    }

    @Override
    public void update() {
        if (toadNpc != null) {
            toadNpc.place(gameEngine);
        }
        if (messageBoard != null) {
            messageBoard.update();
        }
    }

    @Override
    public void tearDown() {
        if (visit != null) {
            visit.detach();
            visit = null;
        }
        if (toadNpc != null) {
            toadNpc.detach();
            toadNpc = null;
        }
        if (messageBoard != null) {
            messageBoard.detach();
            messageBoard = null;
        }
        message = null;
    }

    @Override
    public boolean isHaltingGameplay() {
        return visit != null && visit.isHaltingGameplay();
    }

    public Optional<ToadHouse> findToadHouse() {
        return Optional.ofNullable(visit).map(ToadHouseVisit::getToadHouse);
    }


    private Optional<Player> findPlayerOne() {
        final List<Player> players = gameEngine.getAllPlayers();
        return players.isEmpty() ? Optional.empty() : Optional.of(players.getFirst());
    }
}
