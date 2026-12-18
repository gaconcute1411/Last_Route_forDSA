package game;

import combat.CombatEncounter;
import graph.Graph;
import graph.RouteResult;
import item.Inventory;
import item.LootMap;
import model.GamePhase;
import model.Player;
import model.Survivor;

import graph.RescueOrderPlanner;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;

/**
 * Toàn bộ trạng thái của MỘT ván chơi, gom vào một chỗ để mọi màn hình đọc cùng một dữ liệu.
 *
 * <p>Chỉ {@link GameEngine} thay đổi state: các setter để package-private (chỉ class trong
 * package {@code game} gọi được). UI chỉ dùng getter.
 *
 * <p>Gồm: luật của màn ({@link LevelDefinition}), Graph, Player, các Survivor, Inventory,
 * đồ rơi trên bản đồ, phase, xe chở survivor (Queue), số lượt đã đi, xăng còn lại,
 * trận combat đang diễn ra (nếu có), route gợi ý hiện tại và nhật ký sự kiện.
 */
public class GameState {

    private final LevelDefinition level;
    private final Graph graph;
    private final Player player;
    private final List<Survivor> survivors;
    // Xe chở survivor: ai lên trước xuống trước (FIFO) nên dùng Queue
    private final Queue<Survivor> vehicle = new ArrayDeque<>();
    private final List<Survivor> delivered = new ArrayList<>();
    private final Inventory inventory;
    private final LootMap lootMap;
    private final long seed;
    private final List<String> messages = new ArrayList<>();

    private GamePhase phase = GamePhase.PREPARING;
    private boolean ambushTriggered = false;
    private int encounterCount = 0;
    private int turn = 0;
    private int fuelLeft;

    // Combat đang diễn ra: trận nào, trên road nào (đi từ player.location tới combatDestination)
    private CombatEncounter activeEncounter;
    private String combatDestination;

    private RouteResult currentRoute;

    /**
     * Ván của mission demo (màn 5 nguyên bản, {@link LevelCatalog#classicRescue()}) với đúng một survivor.
     *
     * @throws IllegalArgumentException nếu tham số null hoặc player/survivor không đứng trên bản đồ
     */
    public GameState(Graph graph, Player player, Survivor survivor,
                     Inventory inventory, LootMap lootMap, long seed) {
        this(LevelCatalog.classicRescue(), graph, player, listOf(survivor), inventory, lootMap, seed);
    }

    /**
     * Ván của một màn bất kỳ.
     *
     * @param survivors các survivor của màn (có thể rỗng), theo thứ tự trong {@link LevelDefinition}
     * @throws IllegalArgumentException nếu tham số null hoặc player/survivor không đứng trên bản đồ
     */
    public GameState(LevelDefinition level, Graph graph, Player player, List<Survivor> survivors,
                     Inventory inventory, LootMap lootMap, long seed) {
        if (level == null || graph == null || player == null || survivors == null
                || inventory == null || lootMap == null) {
            throw new IllegalArgumentException("Các thành phần của GameState không được null");
        }
        if (graph.getNode(player.getLocation()) == null) {
            throw new IllegalArgumentException("Player và survivor phải đứng trên bản đồ");
        }
        for (Survivor survivor : survivors) {
            if (survivor == null || graph.getNode(survivor.getLocation()) == null) {
                throw new IllegalArgumentException("Player và survivor phải đứng trên bản đồ");
            }
        }
        this.level = level;
        this.graph = graph;
        this.player = player;
        this.survivors = List.copyOf(survivors);
        this.inventory = inventory;
        this.lootMap = lootMap;
        this.seed = seed;
        this.fuelLeft = level.getFuel();
    }

    // List.of(null) ném NullPointerException, nên tự kiểm tra để báo đúng IllegalArgumentException
    private static List<Survivor> listOf(Survivor survivor) {
        if (survivor == null) {
            throw new IllegalArgumentException("Các thành phần của GameState không được null");
        }
        return List.of(survivor);
    }

    // ===================== Getter (UI dùng) =====================

    public Graph getGraph() {
        return graph;
    }

    public Player getPlayer() {
        return player;
    }

    /** Luật của màn đang chơi. */
    public LevelDefinition getLevel() {
        return level;
    }

    /** Survivor đầu tiên của màn (màn 5: Mai), {@code null} nếu màn không có survivor. */
    public Survivor getSurvivor() {
        if (survivors.isEmpty()) {
            return null;
        }
        return survivors.get(0);
    }

    /** Mọi survivor của màn, chỉ đọc. */
    public List<Survivor> getSurvivors() {
        return survivors;
    }

    /** Survivor đang ngồi trên xe, theo thứ tự lên xe (người đầu tiên sẽ xuống trước), chỉ đọc. */
    public List<Survivor> getVehicle() {
        return List.copyOf(vehicle);
    }

    /** Survivor đã được đưa tới Safe Zone, chỉ đọc. */
    public List<Survivor> getDelivered() {
        return Collections.unmodifiableList(delivered);
    }

    /** Số lượt (road) đã đi xong. */
    public int getTurn() {
        return turn;
    }

    /** Xăng còn lại (số road còn đi được); vô nghĩa nếu màn không giới hạn xăng. */
    public int getFuelLeft() {
        return fuelLeft;
    }

    /** {@code true} nếu màn giới hạn xăng. */
    public boolean hasFuelLimit() {
        return level.getFuel() != LevelDefinition.UNLIMITED;
    }

    /**
     * Số lượt survivor còn chờ được trước khi gặp nguy; {@code Integer.MAX_VALUE} nếu không có hạn.
     * Âm nghĩa là đã quá hạn.
     */
    public int turnsLeftFor(Survivor survivor) {
        for (LevelDefinition.SurvivorSpec spec : level.getSurvivors()) {
            if (spec.getName().equals(survivor.getName())) {
                if (spec.getDeadlineTurn() == LevelDefinition.UNLIMITED) {
                    return Integer.MAX_VALUE;
                }
                return spec.getDeadlineTurn() - turn;
            }
        }
        return Integer.MAX_VALUE;
    }

    /** Survivor chưa được đón và còn sống, chỉ đọc. */
    public List<Survivor> getWaitingSurvivors() {
        List<Survivor> waiting = new ArrayList<>();
        for (Survivor survivor : survivors) {
            if (!survivor.isRescued() && survivor.isAlive()) {
                waiting.add(survivor);
            }
        }
        return Collections.unmodifiableList(waiting);
    }

    public Inventory getInventory() {
        return inventory;
    }

    public LootMap getLootMap() {
        return lootMap;
    }

    public long getSeed() {
        return seed;
    }

    public GamePhase getPhase() {
        return phase;
    }

    public boolean isAmbushTriggered() {
        return ambushTriggered;
    }

    /** Số trận combat đã bắt đầu (dùng để tạo seed riêng cho từng trận). */
    public int getEncounterCount() {
        return encounterCount;
    }

    /** Trận combat đang diễn ra, {@code null} nếu không ở phase COMBAT. */
    public CombatEncounter getActiveEncounter() {
        return activeEncounter;
    }

    /** Node đích của road đang đánh nhau, {@code null} nếu không combat. */
    public String getCombatDestination() {
        return combatDestination;
    }

    /** Route gợi ý gần nhất, {@code null} nếu chưa tính. */
    public RouteResult getCurrentRoute() {
        return currentRoute;
    }

    /** Nhật ký sự kiện (cũ → mới), chỉ đọc. */
    public List<String> getMessages() {
        return Collections.unmodifiableList(messages);
    }

    /**
     * Địa điểm mục tiêu tiếp theo. Xe còn chỗ và còn người chờ: tới người đứng đầu thứ tự cứu
     * ({@link RescueOrderPlanner}, khẩn nhất rồi gần nhất). Ngược lại: về Safe Zone.
     * Màn 5: School khi chưa cứu Mai, Stadium khi đang hộ tống.
     */
    public String getObjective() {
        List<Survivor> waiting = getWaitingSurvivors();
        if (waiting.isEmpty() || vehicle.size() >= level.getVehicleCapacity()) {
            return level.getSafeZone();
        }
        Map<String, Integer> turnsLeft = new HashMap<>();
        for (Survivor survivor : waiting) {
            turnsLeft.put(survivor.getLocation(), turnsLeftFor(survivor));
        }
        return RescueOrderPlanner.order(graph, player.getLocation(), turnsLeft).get(0);
    }

    // ===================== Setter (chỉ GameEngine dùng) =====================

    void setPhase(GamePhase phase) {
        this.phase = phase;
    }

    void markAmbushTriggered() {
        this.ambushTriggered = true;
    }

    /** Tăng bộ đếm trận và trả số thứ tự của trận mới (1, 2, 3...). */
    int nextEncounterNumber() {
        encounterCount++;
        return encounterCount;
    }

    void startCombat(CombatEncounter encounter, String destination) {
        this.activeEncounter = encounter;
        this.combatDestination = destination;
    }

    void endCombat() {
        this.activeEncounter = null;
        this.combatDestination = null;
    }

    /** Xong một lượt đi: tăng số lượt, trừ 1 xăng nếu màn giới hạn xăng. */
    void finishTurn() {
        turn++;
        if (hasFuelLimit()) {
            fuelLeft = Math.max(0, fuelLeft - 1);
        }
    }

    /** Đón survivor lên xe (cuối hàng đợi). */
    void boardVehicle(Survivor survivor) {
        vehicle.add(survivor);
    }

    /** Người lên xe sớm nhất xuống xe; {@code null} nếu xe trống. */
    Survivor unloadFirst() {
        Survivor first = vehicle.poll();
        if (first != null) {
            delivered.add(first);
        }
        return first;
    }

    void setCurrentRoute(RouteResult route) {
        this.currentRoute = route;
    }

    void addMessage(String message) {
        messages.add(message);
    }
}
