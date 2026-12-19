package game;

import graph.BFS;
import graph.Graph;
import graph.LevelMaps;
import graph.RouteStrategy;
import graph.SampleMaps;
import item.ItemSpawner;
import model.RoadStatus;

import java.util.ArrayList;
import java.util.List;

/**
 * Danh sách 5 màn chơi (D-08): mỗi màn một {@link LevelDefinition} và một bản đồ.
 *
 * <p>Gom mọi "con số của màn" (xăng, hạn chờ, lượt cầu sập...) vào một chỗ để
 * {@link GameEngine} không hardcode rải rác.
 */
public final class LevelCatalog {

    /** Số màn. */
    public static final int LEVEL_COUNT = 5;
    /** Màn 3: cứ sau mỗi bao nhiêu lượt thì một cây cầu sập. */
    public static final int TURNS_PER_BRIDGE = 2;

    private LevelCatalog() {
        // class tiện ích, không tạo đối tượng
    }

    /**
     * Bản đồ MỚI của màn {@code level}.
     *
     * @throws IllegalArgumentException nếu level ngoài 1..5
     */
    public static Graph newGraph(int level) {
        switch (checkLevel(level)) {
            case 1:
                return LevelMaps.level1();
            case 2:
                return LevelMaps.level2();
            case 3:
                return LevelMaps.level3();
            case 4:
                return LevelMaps.level4();
            default:
                return SampleMaps.createRescueDemo();
        }
    }

    /**
     * Luật của màn {@code level}.
     *
     * @throws IllegalArgumentException nếu level ngoài 1..5
     */
    public static LevelDefinition create(int level) {
        switch (checkLevel(level)) {
            case 1:
                return level1();
            case 2:
                return level2();
            case 3:
                return level3();
            case 4:
                return level4();
            default:
                return level5();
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
                List.of(), 1, fewestRoads + 1, List.of(), false,
                List.of("Pharmacy", "Garage"), fewestRoads);
    }

    // Màn 2: đường ngắn nhất qua Mall đầy zombie; DFS quay lui tìm đường vòng không zombie
    private static LevelDefinition level2() {
        return new LevelDefinition(2, "Hai con đường",
                "DFS quay lui + Stack: thử từng đường, gặp ngõ cụt hoặc nhánh nhiều zombie hơn thì lùi lại. "
                        + "So route ít road (BFS) với route ít zombie (DFS) rồi tự chọn.",
                LevelAlgorithm.DFS_BACKTRACK, LevelMaps.LEVEL2_START, LevelMaps.LEVEL2_GOAL,
                List.of(), 1, LevelDefinition.UNLIMITED, List.of(), false,
                List.of("Clinic", "Subway"), 4);
    }

    // Màn 3: cứ TURNS_PER_BRIDGE lượt một cây cầu sập theo thứ tự cố định
    private static LevelDefinition level3() {
        List<LevelDefinition.RoadEvent> events = new ArrayList<>();
        int turn = TURNS_PER_BRIDGE;
        for (String[] bridge : LevelMaps.level3BridgeOrder()) {
            events.add(new LevelDefinition.RoadEvent(turn, bridge[0], bridge[1], RoadStatus.BLOCKED));
            turn += TURNS_PER_BRIDGE;
        }
        return new LevelDefinition(3, "Thành phố chia cắt",
                "DFS tìm thành phần liên thông: mỗi lần cầu sập, DFS tô mỗi vùng một màu. "
                        + "Vùng của bạn không còn chứa " + LevelMaps.LEVEL3_GOAL + " là thua. Cầu sập sau mỗi "
                        + TURNS_PER_BRIDGE + " lượt.",
                LevelAlgorithm.CONNECTED_COMPONENTS, LevelMaps.LEVEL3_START, LevelMaps.LEVEL3_GOAL,
                List.of(), 1, LevelDefinition.UNLIMITED, events, false,
                List.of("Library", "Docks"), 4);
    }

    // Màn 4: 3 survivor có hạn chờ, xe chở 2 người, ai lên trước xuống trước
    private static LevelDefinition level4() {
        List<LevelDefinition.SurvivorSpec> survivors = List.of(
                new LevelDefinition.SurvivorSpec("An", "Bank", 9),
                new LevelDefinition.SurvivorSpec("Bình", "Cinema", 4),
                new LevelDefinition.SurvivorSpec("Chi", "Dock", 6));
        return new LevelDefinition(4, "Nhiều người kẹt lại",
                "Sắp xếp + Queue: Insertion Sort xếp survivor theo số lượt còn chờ được, bằng nhau thì ai gần hơn "
                        + "(BFS) trước. Xe chở tối đa 2 người, ai lên trước xuống trước (FIFO).",
                LevelAlgorithm.RESCUE_ORDER, LevelMaps.LEVEL4_START, LevelMaps.LEVEL4_GOAL,
                survivors, 2, LevelDefinition.UNLIMITED, List.of(), false,
                List.of("Bakery", "Hotel", "Mart"), 9);
    }

    // Màn 5: mission cứu Mai hiện có + road đổi trạng thái theo lượt
    private static LevelDefinition level5() {
        List<LevelDefinition.RoadEvent> events = List.of(
                new LevelDefinition.RoadEvent(4, "Highway", "Stadium", RoadStatus.INFESTED),
                new LevelDefinition.RoadEvent(5, "Apartment", "Police", RoadStatus.BLOCKED));
        return new LevelDefinition(5, "Phòng tuyến cuối",
                "BFS tính lại route + Queue wave: road đổi trạng thái theo lượt, route cũ bị hủy khi bản đồ đổi "
                        + "(graphVersion tăng) và được tính lại ngay. Boss chờ ở cuối hàng đợi zombie.",
                LevelAlgorithm.BFS_REPLAN, RescueMission.SPAWN, RescueMission.SAFE_ZONE,
                List.of(new LevelDefinition.SurvivorSpec(RescueMission.SURVIVOR_NAME,
                        RescueMission.RESCUE_LOCATION, LevelDefinition.UNLIMITED)),
                1, LevelDefinition.UNLIMITED, events, true,
                ItemSpawner.lootLocations(), 6);
    }

    /**
     * Màn 5 nguyên bản của mission demo (D-06): như {@link #create create(5)} nhưng KHÔNG có road đổi theo lượt.
     * Dùng cho {@link GameEngine#newRescueMission(long)} để ván chơi cũ và test cũ giữ nguyên.
     */
    public static LevelDefinition classicRescue() {
        LevelDefinition level = level5();
        return new LevelDefinition(level.getNumber(), level.getTitle(), level.getDsaIdea(), level.getAlgorithm(),
                level.getStart(), level.getSafeZone(), level.getSurvivors(), level.getVehicleCapacity(),
                level.getFuel(), List.of(), level.isAmbushAfterRescue(), level.getLootLocations(),
                level.getParTurns());
    }
}
