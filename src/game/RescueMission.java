package game;

import graph.Graph;
import graph.SampleMaps;
import item.Inventory;
import item.ItemSpawner;
import model.Player;
import model.RoadStatus;
import model.Survivor;

/**
 * Dữ liệu cố định của mission demo: Hospital → (Store) → School → Stadium.
 *
 * <p>Gom mọi "con số của màn chơi" vào một chỗ để GameEngine không hardcode rải rác.
 */
public final class RescueMission {

    /** Nơi người chơi xuất phát. */
    public static final String SPAWN = "Hospital";
    /** Nơi survivor trú ẩn. */
    public static final String RESCUE_LOCATION = "School";
    /** Safe Zone phải đưa survivor về. */
    public static final String SAFE_ZONE = "Stadium";
    public static final String SURVIVOR_NAME = "Mai";

    private RescueMission() {
        // class tiện ích, không tạo đối tượng
    }

    /**
     * Tạo trạng thái đầu game: bản đồ {@link SampleMaps#createRescueDemo()}, player ở Hospital
     * với bộ đồ khởi đầu, survivor ở School, đồ rải theo {@code seed}.
     *
     * @param seed seed cho đồ rơi và các trận combat (cùng seed → cùng ván chơi)
     */
    public static GameState newGame(long seed) {
        return new GameState(
                SampleMaps.createRescueDemo(),
                new Player(SPAWN),
                new Survivor(SURVIVOR_NAME, RESCUE_LOCATION),
                Inventory.starterKit(),
                ItemSpawner.spawn(seed),
                seed);
    }

    /**
     * Sự kiện ambush ngay sau khi cứu người:
     * {@code School–Stadium} sập (BLOCKED), {@code School–Highway} bị zombie tràn (INFESTED).
     * {@code School–Airport} vẫn BLOCKED như cũ, nên lối thoát duy nhất là qua Highway.
     */
    public static void applyAmbush(Graph graph) {
        graph.updateRoad(RESCUE_LOCATION, SAFE_ZONE, RoadStatus.BLOCKED, 0);
        graph.updateRoad(RESCUE_LOCATION, "Highway", RoadStatus.INFESTED,
                RoadStatus.INFESTED.defaultZombieCount());
    }
}
