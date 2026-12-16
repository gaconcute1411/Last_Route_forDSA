package game;

import combat.CombatEncounter;
import graph.Graph;
import graph.RouteResult;
import item.Inventory;
import item.LootMap;
import model.GamePhase;
import model.Player;
import model.Survivor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Toàn bộ trạng thái của MỘT ván chơi, gom vào một chỗ để mọi màn hình đọc cùng một dữ liệu.
 *
 * <p>Chỉ {@link GameEngine} thay đổi state: các setter để package-private (chỉ class trong
 * package {@code game} gọi được). UI chỉ dùng getter.
 *
 * <p>Gồm: Graph, Player, đúng một Survivor, Inventory, đồ rơi trên bản đồ, phase,
 * trận combat đang diễn ra (nếu có), route gợi ý hiện tại và nhật ký sự kiện.
 */
public class GameState {

    private final Graph graph;
    private final Player player;
    private final Survivor survivor;
    private final Inventory inventory;
    private final LootMap lootMap;
    private final long seed;
    private final List<String> messages = new ArrayList<>();

    private GamePhase phase = GamePhase.PREPARING;
    private boolean ambushTriggered = false;
    private int encounterCount = 0;

    // Combat đang diễn ra: trận nào, trên road nào (đi từ player.location tới combatDestination)
    private CombatEncounter activeEncounter;
    private String combatDestination;

    private RouteResult currentRoute;

    /**
     * @throws IllegalArgumentException nếu tham số null hoặc player không đứng trên bản đồ
     */
    public GameState(Graph graph, Player player, Survivor survivor,
                     Inventory inventory, LootMap lootMap, long seed) {
        if (graph == null || player == null || survivor == null || inventory == null || lootMap == null) {
            throw new IllegalArgumentException("Các thành phần của GameState không được null");
        }
        if (graph.getNode(player.getLocation()) == null || graph.getNode(survivor.getLocation()) == null) {
            throw new IllegalArgumentException("Player và survivor phải đứng trên bản đồ");
        }
        this.graph = graph;
        this.player = player;
        this.survivor = survivor;
        this.inventory = inventory;
        this.lootMap = lootMap;
        this.seed = seed;
    }

    // ===================== Getter (UI dùng) =====================

    public Graph getGraph() {
        return graph;
    }

    public Player getPlayer() {
        return player;
    }

    public Survivor getSurvivor() {
        return survivor;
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

    /** Địa điểm mục tiêu tiếp theo: School khi chưa cứu, Stadium khi đang hộ tống. */
    public String getObjective() {
        if (survivor.isRescued()) {
            return RescueMission.SAFE_ZONE;
        }
        return RescueMission.RESCUE_LOCATION;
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

    void setCurrentRoute(RouteResult route) {
        this.currentRoute = route;
    }

    void addMessage(String message) {
        messages.add(message);
    }
}
