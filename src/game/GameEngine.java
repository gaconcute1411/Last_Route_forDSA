package game;

import combat.CombatAction;
import combat.CombatEncounter;
import combat.CombatEngine;
import combat.CombatProfile;
import combat.CombatResult;
import combat.CombatSnapshot;
import combat.EncounterRequest;
import graph.DFS;
import graph.Graph;
import graph.RouteObjective;
import graph.RoutePlanner;
import graph.RouteResult;
import item.Inventory;
import item.Item;
import item.ItemSpawner;
import item.ItemType;
import model.GamePhase;
import model.Player;
import model.Road;
import model.RoadStatus;
import model.Survivor;

import java.util.ArrayList;
import java.util.List;

/**
 * Bộ điều phối game: NƠI DUY NHẤT thay đổi {@link GameState}.
 *
 * <p>UI gọi các action ({@link #move}, {@link #pickup}, {@link #rescue}, {@link #useItem},
 * {@link #combatAction}, {@link #finishEncounter}); engine kiểm tra luật rồi mới đổi state.
 * Engine dùng các module khác qua API của chúng:
 * <ul>
 *   <li>{@link Graph} (Đức): kiểm tra road, đổi road khi ambush hoặc dọn sạch zombie;</li>
 *   <li>{@link RoutePlanner} (Long): gợi ý route, chỉ đọc Graph;</li>
 *   <li>{@link Inventory} (Long): nhặt đồ, trừ đồ đã dùng trong combat;</li>
 *   <li>{@link CombatEngine} (Phú): chạy trận đánh, trả {@link CombatResult}.</li>
 * </ul>
 */
public class GameEngine {

    /** Máu hồi khi dùng medkit ngoài combat (bằng CombatEngine dùng trong combat). */
    public static final int MEDKIT_HEAL = 40;
    /** Khi đang hộ tống, survivor chịu bao nhiêu % lượng máu player mất trong một trận. */
    public static final int SURVIVOR_DAMAGE_PERCENT = 50;
    /** Cấp độ chặng gửi cho CombatEngine: chặng đi và chặng rút lui (khó hơn). */
    public static final int STAGE_BEFORE_RESCUE = 1;
    public static final int STAGE_ESCAPE = 2;

    private final GameState state;
    private CombatEngine combatEngine;
    /** Hồ sơ combat của màn (D-08); {@code null} với mission demo dùng CombatEngine được truyền vào. */
    private final CombatProfile levelProfile;
    private RouteObjective routeObjective = RouteObjective.LOWEST_ZOMBIES;

    /**
     * @throws IllegalArgumentException nếu tham số null
     */
    public GameEngine(GameState state, CombatEngine combatEngine) {
        if (state == null || combatEngine == null) {
            throw new IllegalArgumentException("state và combatEngine không được null");
        }
        this.state = state;
        this.combatEngine = combatEngine;
        this.levelProfile = null;
    }

    // Ván theo màn: mỗi trận tạo CombatEngine từ hồ sơ của màn, xem profileFor
    private GameEngine(GameState state, CombatProfile levelProfile) {
        this.state = state;
        this.levelProfile = levelProfile;
        this.combatEngine = new CombatEngine(levelProfile);
    }

    /**
     * Ván mới của màn {@code level} (D-08): bản đồ, survivor, xăng, road đổi theo lượt lấy từ
     * {@link LevelCatalog}; combat dùng {@link CombatProfile#forLevel(int)}. Kèm route gợi ý theo
     * {@link LevelAlgorithm#suggestedObjective()}.
     *
     * @param level 1..5
     * @param seed  seed cho đồ rơi và các trận combat (cùng seed → cùng ván)
     * @throws IllegalArgumentException nếu level ngoài 1..5
     */
    public static GameEngine newLevel(int level, long seed) {
        LevelDefinition definition = LevelCatalog.create(level);
        List<Survivor> survivors = new ArrayList<>();
        for (LevelDefinition.SurvivorSpec spec : definition.getSurvivors()) {
            survivors.add(new Survivor(spec.getName(), spec.getLocation()));
        }
        GameState state = new GameState(definition, LevelCatalog.newGraph(level),
                new Player(definition.getStart()), survivors, Inventory.starterKit(),
                ItemSpawner.spawn(seed, definition.getLootLocations()), seed);
        GameEngine engine = new GameEngine(state, CombatProfile.forLevel(level));
        engine.state.addMessage("Màn " + level + ": " + definition.getTitle() + ". Bắt đầu ở "
                + definition.getStart() + ", tới " + definition.getSafeZone() + ".");
        engine.planRoute(definition.getAlgorithm().suggestedObjective());
        return engine;
    }

    /** Ván mới của mission demo, kèm route gợi ý (ít zombie nhất) tới School. */
    public static GameEngine newRescueMission(long seed) {
        GameEngine engine = new GameEngine(RescueMission.newGame(seed), new CombatEngine());
        engine.state.addMessage("Bắt đầu ở " + RescueMission.SPAWN + ". Hãy tới "
                + RescueMission.RESCUE_LOCATION + " cứu " + RescueMission.SURVIVOR_NAME + ".");
        engine.planRoute(RouteObjective.LOWEST_ZOMBIES);
        return engine;
    }

    public GameState getState() {
        return state;
    }

    /** CombatEngine mà Combat UI dùng để tick trận đang diễn ra. */
    public CombatEngine getCombatEngine() {
        return combatEngine;
    }

    // =====================================================================
    //  Di chuyển
    // =====================================================================

    /**
     * Đi sang một node kề. Road được kiểm tra trên Graph HIỆN TẠI (không tin route cũ):
     * BLOCKED thì từ chối; có zombie thì mở combat và chỉ tới nơi khi thắng; không có zombie thì tới ngay.
     *
     * @param destination tên node kề
     * @return kết quả, xem {@link MoveOutcome}
     */
    public MoveOutcome move(String destination) {
        if (!canAct()) {
            return MoveOutcome.NOT_ALLOWED;
        }
        Road road = state.getGraph().getRoad(state.getPlayer().getLocation(), destination);
        if (road == null) {
            return MoveOutcome.NOT_ADJACENT;
        }
        if (!road.getStatus().isPassable()) {
            state.addMessage("Đường tới " + destination + " đã bị chặn.");
            return MoveOutcome.BLOCKED;
        }
        if (road.getZombieCount() > 0) {
            startCombat(destination, road.getZombieCount());
            return MoveOutcome.COMBAT_STARTED;
        }
        arrive(destination);
        return MoveOutcome.MOVED;
    }

    /**
     * Tới node mới, hết một lượt. Thứ tự xử lý:
     * <ol>
     *   <li>player đi, người trên xe đi theo; tăng lượt, trừ xăng;</li>
     *   <li>tới Safe Zone thì người trên xe xuống theo thứ tự lên xe (FIFO), rồi xét thắng;</li>
     *   <li>chưa thắng: xét hết xăng, road đổi theo lượt, survivor quá hạn chờ;</li>
     *   <li>tính lại route trên bản đồ mới.</li>
     * </ol>
     */
    private void arrive(String destination) {
        state.getPlayer().moveTo(destination);
        for (Survivor survivor : state.getVehicle()) {
            survivor.followTo(destination);
        }
        state.finishTurn();
        state.addMessage("Đã tới " + destination + ".");
        unloadAtSafeZone();
        checkWin();
        if (!state.getPhase().isOver()) {
            checkFuel();
        }
        if (!state.getPhase().isOver()) {
            applyRoadEvents();
        }
        if (!state.getPhase().isOver()) {
            checkDeadlines();
        }
        refreshRoute();
    }

    // Tới Safe Zone: lần lượt poll() hàng đợi trên xe, ai lên trước xuống trước
    private void unloadAtSafeZone() {
        if (!state.getPlayer().getLocation().equals(state.getLevel().getSafeZone())) {
            return;
        }
        Survivor survivor = state.unloadFirst();
        while (survivor != null) {
            state.addMessage(survivor.getName() + " đã xuống xe an toàn ở " + state.getLevel().getSafeZone() + ".");
            survivor = state.unloadFirst();
        }
        state.setPhase(phaseOutsideCombat());
    }

    private void checkFuel() {
        if (state.hasFuelLimit() && state.getFuelLeft() == 0) {
            lose("Hết xăng trước khi tới " + state.getLevel().getSafeZone() + ".");
        } else if (state.hasFuelLimit()) {
            state.addMessage("Còn " + state.getFuelLeft() + " xăng.");
        }
    }

    /**
     * Road đổi trạng thái theo lượt (màn 3: cầu sập, màn 5: đường xấu đi). Đổi xong dùng DFS kiểm tra
     * player còn tới được Safe Zone không; không còn đường thì thua ngay vì không thể thắng nữa.
     */
    private void applyRoadEvents() {
        boolean changed = false;
        for (LevelDefinition.RoadEvent event : state.getLevel().getRoadEvents()) {
            if (event.getTurn() == state.getTurn()) {
                state.getGraph().updateRoad(event.getFrom(), event.getTo(), event.getStatus(),
                        event.getStatus().defaultZombieCount());
                state.addMessage(roadEventText(event));
                changed = true;
            }
        }
        String safeZone = state.getLevel().getSafeZone();
        if (changed && !DFS.isReachable(state.getGraph(), state.getPlayer().getLocation(), safeZone)) {
            lose("Không còn đường nào tới " + safeZone + ".");
        }
    }

    private static String roadEventText(LevelDefinition.RoadEvent event) {
        String road = event.getFrom() + " - " + event.getTo();
        if (event.getStatus() == RoadStatus.BLOCKED) {
            return "ĐƯỜNG SẬP! " + road + " không đi được nữa.";
        }
        return "Zombie kéo tới: " + road + " giờ là " + event.getStatus() + ".";
    }

    // Survivor chưa được đón mà đã quá hạn chờ thì thua
    private void checkDeadlines() {
        for (Survivor survivor : state.getWaitingSurvivors()) {
            if (state.turnsLeftFor(survivor) < 0) {
                lose(survivor.getName() + " ở " + survivor.getLocation() + " không chờ được nữa.");
                return;
            }
        }
    }

    // =====================================================================
    //  Combat
    // =====================================================================

    // Mở trận: gom số zombie + đồ trong balo thành EncounterRequest gửi cho CombatEngine.
    private void startCombat(String destination, int zombieCount) {
        if (levelProfile != null) {
            combatEngine = new CombatEngine(profileFor(destination));
        }
        int number = state.nextEncounterNumber();
        CombatEncounter encounter = combatEngine.startEncounter(buildRequest(zombieCount, number));
        state.startCombat(encounter, destination);
        state.setPhase(GamePhase.COMBAT);
        state.addMessage("Gặp " + zombieCount + " zombie trên đường tới " + destination + "!");
    }

    /**
     * Boss chỉ xuất hiện ở wave cuối: road dẫn vào Safe Zone khi đang chở survivor.
     * Các trận khác của màn có boss dùng cùng hồ sơ nhưng bỏ boss.
     */
    private CombatProfile profileFor(String destination) {
        boolean finalWave = destination.equals(state.getLevel().getSafeZone()) && !state.getVehicle().isEmpty();
        if (!levelProfile.hasBoss() || finalWave) {
            return levelProfile;
        }
        CombatProfile p = levelProfile;
        return new CombatProfile(p.getName(), p.getWalkerPercent(), p.getRunnerPercent(), p.getTankPercent(),
                p.getMaxZombies(), p.getDetectionRange(), false, p.isNight(), p.getVisibilityRange(),
                p.getBossHpMultiplier(), p.getBossDamageMultiplier(), p.getBossScale());
    }

    private EncounterRequest buildRequest(int zombieCount, int encounterNumber) {
        Inventory inventory = state.getInventory();
        int stage = STAGE_BEFORE_RESCUE;
        if (!state.getVehicle().isEmpty()) {
            stage = STAGE_ESCAPE;
        }
        // Không có súng thì không bắn được, dù balo còn đạn
        int ammo = 0;
        if (inventory.count(ItemType.GUN) > 0) {
            ammo = inventory.count(ItemType.AMMO);
        }
        // Mỗi trận một seed riêng nhưng vẫn xác định từ seed ván chơi → test lặp lại được
        long seed = state.getSeed() * 31 + encounterNumber;
        return new EncounterRequest(zombieCount, stage, seed, state.getPlayer().getHp(), ammo,
                inventory.count(ItemType.BOMB), inventory.count(ItemType.MEDKIT),
                inventory.count(ItemType.SERUM));
    }

    /**
     * Cho thời gian trong trận trôi {@code deltaMs} (dùng khi không có Combat UI, ví dụ trong test).
     *
     * @throws IllegalStateException nếu không đang combat
     */
    public CombatSnapshot tickCombat(long deltaMs) {
        return combatEngine.tick(requireEncounter(), deltaMs);
    }

    /**
     * Chuyển một hành động của người chơi (bắn, dao, bom...) cho CombatEngine.
     *
     * @throws IllegalStateException nếu không đang combat
     */
    public CombatSnapshot combatAction(CombatAction action) {
        return combatEngine.applyAction(requireEncounter(), action);
    }

    /**
     * Kết thúc trận đã xong và áp dụng kết quả ĐÚNG MỘT LẦN: trừ đồ đã dùng, cập nhật máu,
     * survivor mất máu nếu đang hộ tống. Thắng thì road được dọn sạch (SAFE, 0 zombie) và
     * player tới node đích; thua thì mission LOST.
     *
     * <p>Engine tự lấy kết quả từ CombatEngine thay vì nhận từ UI, để UI không thể đưa kết quả giả.
     *
     * @throws IllegalStateException nếu không đang combat hoặc trận chưa kết thúc
     */
    public CombatResult finishEncounter() {
        CombatEncounter encounter = requireEncounter();
        if (!encounter.isFinished()) {
            throw new IllegalStateException("Trận đấu chưa kết thúc");
        }
        CombatResult result = combatEngine.finish(encounter);
        String from = state.getPlayer().getLocation();
        String destination = state.getCombatDestination();
        state.endCombat();

        applyCombatCost(result);
        if (!state.getPlayer().isAlive() || !result.isVictory()) {
            lose("Bạn đã gục ngã trên đường tới " + destination + ".");
            return result;
        }
        for (Survivor survivor : state.getVehicle()) {
            if (!survivor.isAlive()) {
                lose(survivor.getName() + " đã không qua khỏi.");
                return result;
            }
        }
        state.setPhase(phaseOutsideCombat());
        state.getGraph().updateRoad(from, destination, RoadStatus.SAFE, 0);
        state.addMessage("Đã dọn sạch zombie trên đường " + from + " - " + destination + ".");
        arrive(destination);
        return result;
    }

    // Trừ đồ đã dùng, đặt máu còn lại, survivor chịu một phần sát thương nếu đang đi cùng.
    private void applyCombatCost(CombatResult result) {
        Inventory inventory = state.getInventory();
        removeUsed(inventory, ItemType.AMMO, result.getAmmoUsed());
        removeUsed(inventory, ItemType.BOMB, result.getBombsUsed());
        removeUsed(inventory, ItemType.MEDKIT, result.getMedkitsUsed());
        removeUsed(inventory, ItemType.SERUM, result.getSerumsUsed());

        Player player = state.getPlayer();
        int hpLost = Math.max(0, player.getHp() - result.getRemainingPlayerHp());
        player.setHp(result.getRemainingPlayerHp());
        for (Survivor survivor : state.getVehicle()) {
            survivor.takeDamage(hpLost * SURVIVOR_DAMAGE_PERCENT / 100);
        }
    }

    private static void removeUsed(Inventory inventory, ItemType type, int used) {
        int amount = Math.min(used, inventory.count(type));
        if (amount > 0) {
            inventory.remove(type, amount);
        }
    }

    private CombatEncounter requireEncounter() {
        CombatEncounter encounter = state.getActiveEncounter();
        if (state.getPhase() != GamePhase.COMBAT || encounter == null) {
            throw new IllegalStateException("Không có trận combat nào đang diễn ra");
        }
        return encounter;
    }

    // =====================================================================
    //  Nhặt đồ, cứu người, dùng đồ
    // =====================================================================

    /**
     * Nhặt hết đồ tại vị trí hiện tại. Mỗi địa điểm chỉ nhặt được một lần (LootMap đảm bảo).
     * Balo đầy loại nào thì phần thừa của loại đó bị bỏ lại, và thông báo ghi rõ phần bỏ lại.
     *
     * @return đồ thật sự đã cất vào balo; rỗng nếu không có, đã nhặt rồi, hoặc không được hành động lúc này
     */
    public List<Item> pickup() {
        if (!canAct()) {
            return List.of();
        }
        String location = state.getPlayer().getLocation();
        List<Item> loot = state.getLootMap().collect(location);
        if (loot.isEmpty()) {
            state.addMessage("Không còn gì để nhặt ở " + location + ".");
            return List.of();
        }
        List<Item> stored = new ArrayList<>();
        List<Item> leftOver = new ArrayList<>();
        for (Item item : loot) {
            storeItem(item, stored, leftOver);
        }
        String message = "Nhặt được " + stored + " ở " + location + ".";
        if (!leftOver.isEmpty()) {
            message += " Balo đầy, bỏ lại " + leftOver + ".";
        }
        state.addMessage(message);
        return List.copyOf(stored);
    }

    // Balo chỉ chứa tới maxStack mỗi loại: cất phần vừa chỗ, phần thừa ghi vào leftOver.
    private void storeItem(Item item, List<Item> stored, List<Item> leftOver) {
        Inventory inventory = state.getInventory();
        int fits = Math.min(item.getQuantity(), inventory.spaceFor(item.getType()));
        if (fits > 0) {
            inventory.add(new Item(item.getType(), fits));
            stored.add(new Item(item.getType(), fits));
        }
        if (fits < item.getQuantity()) {
            leftOver.add(new Item(item.getType(), item.getQuantity() - fits));
        }
    }

    /**
     * Đón survivor đang chờ ở vị trí hiện tại lên xe (cuối hàng đợi). Mỗi survivor chỉ được đón MỘT lần;
     * xe đầy ({@link LevelDefinition#getVehicleCapacity()}) thì không đón được.
     * Màn có phục kích (màn 5): ngay sau đó ambush xảy ra. Route được tính lại.
     *
     * @return {@code true} nếu vừa đón được
     */
    public boolean rescue() {
        Survivor survivor = waitingSurvivorHere();
        if (!canAct() || survivor == null) {
            return false;
        }
        if (state.getVehicle().size() >= state.getLevel().getVehicleCapacity()) {
            state.addMessage("Xe đã đầy, hãy đưa người về " + state.getLevel().getSafeZone() + " trước.");
            return false;
        }
        survivor.markRescued();
        state.boardVehicle(survivor);
        state.setPhase(GamePhase.ESCORTING);
        state.addMessage("Đã cứu " + survivor.getName() + "! Đưa " + survivor.getName() + " về "
                + state.getLevel().getSafeZone() + ".");
        if (state.getLevel().isAmbushAfterRescue()) {
            triggerAmbush();
        }
        refreshRoute();
        return true;
    }

    private Survivor waitingSurvivorHere() {
        for (Survivor survivor : state.getWaitingSurvivors()) {
            if (survivor.getLocation().equals(state.getPlayer().getLocation())) {
                return survivor;
            }
        }
        return null;
    }

    // Ambush chỉ xảy ra một lần. Sau đó dùng DFS kiểm tra còn đường thoát về Safe Zone không.
    private void triggerAmbush() {
        if (state.isAmbushTriggered()) {
            return;
        }
        state.markAmbushTriggered();
        RescueMission.applyAmbush(state.getGraph());
        state.addMessage("PHỤC KÍCH! Đường School - Stadium đã sập, School - Highway đầy zombie.");
        if (!DFS.isReachable(state.getGraph(), state.getPlayer().getLocation(), RescueMission.SAFE_ZONE)) {
            state.addMessage("Không còn đường nào về " + RescueMission.SAFE_ZONE + "!");
        }
    }

    /**
     * Dùng đồ ngoài combat. Hiện chỉ MEDKIT dùng được (hồi {@link #MEDKIT_HEAL} máu);
     * đạn, bom, serum chỉ có tác dụng trong combat.
     *
     * @return {@code true} nếu đã dùng
     */
    public boolean useItem(ItemType type) {
        if (!canAct()) {
            state.addMessage("Không dùng đồ được lúc này.");
            return false;
        }
        if (type != ItemType.MEDKIT) {
            state.addMessage("Món này chỉ dùng được trong combat.");
            return false;
        }
        Player player = state.getPlayer();
        if (player.getHp() >= Player.MAX_HP) {
            state.addMessage("Máu đã đầy.");
            return false;
        }
        if (!state.getInventory().use(ItemType.MEDKIT)) {
            state.addMessage("Hết túi cứu thương.");
            return false;
        }
        player.heal(MEDKIT_HEAL);
        state.addMessage("Đã hồi máu: " + player.getHp() + "/" + Player.MAX_HP + ".");
        return true;
    }

    // =====================================================================
    //  Route gợi ý
    // =====================================================================

    /**
     * Tính route gợi ý từ vị trí hiện tại tới mục tiêu ({@link GameState#getObjective()}) và lưu vào state.
     * Các lần tính lại tự động sau đó dùng cùng {@code objective}.
     *
     * @throws IllegalArgumentException nếu objective null
     */
    public RouteResult planRoute(RouteObjective objective) {
        if (objective == null) {
            throw new IllegalArgumentException("objective không được null");
        }
        routeObjective = objective;
        RouteResult route = RoutePlanner.plan(state.getGraph(), state.getPlayer().getLocation(),
                state.getObjective(), objective);
        state.setCurrentRoute(route);
        return route;
    }

    /**
     * Route còn đi được trên Graph hiện tại không (contract §4 quy tắc 6).
     * Cùng version thì chắc chắn còn đúng (O(1)); khác version thì kiểm tra lại từng road (O(L * d)).
     */
    public boolean isRouteStillValid(RouteResult route) {
        if (route == null || !route.isReachable()) {
            return false;
        }
        Graph graph = state.getGraph();
        if (route.getGraphVersion() == graph.getVersion()) {
            return true;
        }
        List<String> nodes = route.getNodeIds();
        for (int i = 0; i + 1 < nodes.size(); i++) {
            Road road = graph.getRoad(nodes.get(i), nodes.get(i + 1));
            if (road == null || !road.getStatus().isPassable()) {
                return false;
            }
        }
        return true;
    }

    // Sau mỗi thay đổi (đi, ambush, dọn đường) tính lại route; hết game thì bỏ route.
    private void refreshRoute() {
        if (state.getPhase().isOver()) {
            state.setCurrentRoute(null);
            return;
        }
        planRoute(routeObjective);
    }

    // =====================================================================
    //  Thắng / thua
    // =====================================================================

    private boolean canAct() {
        return state.getPhase() == GamePhase.PREPARING || state.getPhase() == GamePhase.ESCORTING;
    }

    private GamePhase phaseOutsideCombat() {
        if (!state.getVehicle().isEmpty()) {
            return GamePhase.ESCORTING;
        }
        return GamePhase.PREPARING;
    }

    // Thắng khi: player còn sống, đứng ở Safe Zone và MỌI survivor đã xuống xe ở đó, còn sống.
    private void checkWin() {
        String safeZone = state.getLevel().getSafeZone();
        if (!state.getPlayer().getLocation().equals(safeZone) || !state.getPlayer().isAlive()) {
            return;
        }
        if (state.getDelivered().size() != state.getSurvivors().size()) {
            return;
        }
        for (Survivor survivor : state.getDelivered()) {
            if (!survivor.isAlive()) {
                return;
            }
        }
        state.setPhase(GamePhase.WON);
        state.addMessage("CHIẾN THẮNG! Mọi người đã tới " + safeZone + " an toàn.");
    }

    /**
     * Số sao của ván (D-09): 0 nếu chưa thắng; thắng thì 1..3 theo máu còn và số lượt,
     * xem {@link LevelDefinition#starsFor(int, int)}.
     */
    public int getStars() {
        if (state.getPhase() != GamePhase.WON) {
            return 0;
        }
        return state.getLevel().starsFor(state.getPlayer().getHp(), state.getTurn());
    }

    private void lose(String reason) {
        state.setPhase(GamePhase.LOST);
        state.setCurrentRoute(null);
        state.addMessage("THẤT BẠI: " + reason);
    }
}
