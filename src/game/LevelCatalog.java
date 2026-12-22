package game;

import graph.BFS;
import graph.Graph;
import graph.LevelMaps;
import graph.RouteStrategy;
import item.ItemSpawner;

import java.util.List;

/**
 * Danh sách 3 màn chơi (D-08, D-10): mỗi màn một {@link LevelDefinition} và một bản đồ.
 *
 * <p>Gom mọi "con số của màn" (xăng, hạn chờ, lượt chuẩn...) vào một chỗ để
 * {@link GameEngine} không hardcode rải rác.
 */
public final class LevelCatalog {

    /** Số màn. */
    public static final int LEVEL_COUNT = 3;
    /** Số thứ tự của mission demo: 0 vì không thuộc 3 màn chính. */
    public static final int RESCUE_MISSION_NUMBER = 0;

    private LevelCatalog() {
        // class tiện ích, không tạo đối tượng
    }

    /**
     * Bản đồ MỚI của màn {@code level}.
     *
     * @throws IllegalArgumentException nếu level ngoài 1..3
     */
    public static Graph newGraph(int level) {
        switch (checkLevel(level)) {
            case 1:
                return LevelMaps.level1();
            case 2:
                return LevelMaps.level2();
            default:
                return LevelMaps.level3();
        }
    }

    /**
     * Luật của màn {@code level}.
     *
     * @throws IllegalArgumentException nếu level ngoài 1..3
     */
    public static LevelDefinition create(int level) {
        switch (checkLevel(level)) {
            case 1:
                return level1();
            case 2:
                return level2();
            default:
                return level3();
        }
    }

    private static int checkLevel(int level) {
        if (level < 1 || level > LEVEL_COUNT) {
            throw new IllegalArgumentException("level phải trong khoảng 1.." + LEVEL_COUNT + ", nhận được " + level);
        }
        return level;
    }

    // Màn 1: xăng vừa đủ = số road ít nhất (BFS) + 1, đi lòng vòng là hết xăng
    private static LevelDefinition level1() {
        int fewestRoads = BFS.findRoute(LevelMaps.level1(), LevelMaps.LEVEL1_START, LevelMaps.LEVEL1_GOAL,
                RouteStrategy.EMERGENCY).size() - 1;
        return new LevelDefinition(1, "Lối thoát đầu tiên",
                "BFS + Queue: BFS thăm hàng xóm theo từng lớp, dùng hàng đợi (vào trước ra trước), "
                        + "nên route đầu tiên tới đích luôn đi qua ít road nhất. Xăng chỉ đủ cho "
                        + (fewestRoads + 1) + " road!",
                LevelAlgorithm.BFS_QUEUE, LevelMaps.LEVEL1_START, LevelMaps.LEVEL1_GOAL,
                List.of(), 1, fewestRoads + 1, false,
                List.of("Pharmacy", "Garage"), fewestRoads);
    }

    // Màn 2: đường ngắn nhất qua Mall đầy zombie; DFS quay lui tìm đường vòng không zombie
    private static LevelDefinition level2() {
        return new LevelDefinition(2, "Hai con đường",
                "DFS quay lui + Stack: thử từng đường, gặp ngõ cụt hoặc nhánh nhiều zombie hơn thì lùi lại. "
                        + "So route ít road (BFS) với route ít zombie (DFS) rồi tự chọn.",
                LevelAlgorithm.DFS_BACKTRACK, LevelMaps.LEVEL2_START, LevelMaps.LEVEL2_GOAL,
                List.of(), 1, LevelDefinition.UNLIMITED, false,
                List.of("Clinic", "Subway"), 4);
    }

    // Màn 3: 3 survivor có hạn chờ, xe chở 2 người, ai lên trước xuống trước
    private static LevelDefinition level3() {
        List<LevelDefinition.SurvivorSpec> survivors = List.of(
                new LevelDefinition.SurvivorSpec("An", "Bank", 9),
                new LevelDefinition.SurvivorSpec("Bình", "Cinema", 4),
                new LevelDefinition.SurvivorSpec("Chi", "Dock", 6));
        return new LevelDefinition(3, "Nhiều người kẹt lại",
                "Sắp xếp + Queue: Insertion Sort xếp survivor theo số lượt còn chờ được, bằng nhau thì ai gần hơn "
                        + "(BFS) trước. Xe chở tối đa 2 người, ai lên trước xuống trước (FIFO).",
                LevelAlgorithm.RESCUE_ORDER, LevelMaps.LEVEL3_START, LevelMaps.LEVEL3_GOAL,
                survivors, 2, LevelDefinition.UNLIMITED, false,
                List.of("Bakery", "Hotel", "Mart"), 9);
    }

    /**
     * Mission demo (D-06): cứu Mai ở School rồi về Stadium, có phục kích sau khi cứu.
     * Không nằm trong 3 màn; dùng cho {@link GameEngine#newRescueMission(long)}.
     */
    public static LevelDefinition classicRescue() {
        return new LevelDefinition(RESCUE_MISSION_NUMBER, "Giải cứu Mai",
                "BFS tính lại route sau phục kích: route cũ bị hủy khi bản đồ đổi (graphVersion tăng).",
                LevelAlgorithm.BFS_QUEUE, RescueMission.SPAWN, RescueMission.SAFE_ZONE,
                List.of(new LevelDefinition.SurvivorSpec(RescueMission.SURVIVOR_NAME,
                        RescueMission.RESCUE_LOCATION, LevelDefinition.UNLIMITED)),
                1, LevelDefinition.UNLIMITED, true, ItemSpawner.lootLocations(), 6);
    }
}
