import combat.CombatAction;
import combat.CombatSnapshot;
import game.GameEngine;
import game.GameState;
import game.MoveOutcome;
import game.RescueMission;
import graph.Graph;
import graph.RouteObjective;
import graph.RouteResult;
import item.Item;
import item.ItemType;
import model.GamePhase;
import model.Player;
import model.RoadStatus;

import java.util.List;

/** Test cho D-03 (GameState, rescue/ambush) và D-05 (GameEngine: move, pickup, combat, dùng đồ). */
public final class GameEngineTest {

    private static final long SEED = 7L;
    /** Giới hạn thời gian một trận trong test, tránh vòng lặp vô tận nếu có lỗi. */
    static final int MAX_FIGHT_MS = 120_000;
    static final int STEP_MS = 100;

    private GameEngineTest() {
    }

    public static void run() {
        System.out.println("GameEngineTest");
        newGameState();
        moveRules();
        combatStartsOnZombieRoad();
        winningCombatClearsRoad();
        pickupOnlyOnce();
        rescueOnlyAtSchoolAndOnce();
        ambushChangesRoadsAndRoute();
        routeValidity();
        useMedkitOutsideCombat();
        noGunMeansNoAmmo();
    }

    private static void newGameState() {
        GameState state = GameEngine.newRescueMission(SEED).getState();
        TestUtils.checkEquals("player starts at Hospital", "Hospital", state.getPlayer().getLocation());
        TestUtils.checkEquals("player starts with full HP", Player.MAX_HP, state.getPlayer().getHp());
        TestUtils.checkEquals("survivor waits at School", "School", state.getSurvivor().getLocation());
        TestUtils.check("survivor not rescued yet", !state.getSurvivor().isRescued());
        TestUtils.checkEquals("phase starts PREPARING", GamePhase.PREPARING, state.getPhase());
        TestUtils.checkEquals("first objective is School", "School", state.getObjective());
        TestUtils.checkEquals("starter kit has 12 ammo", 12, state.getInventory().count(ItemType.AMMO));
        TestUtils.check("a route to School is suggested", state.getCurrentRoute().isReachable());
        TestUtils.check("messages are read-only", throwsUnsupported(() -> state.getMessages().clear()));
    }

    private static void moveRules() {
        GameEngine engine = GameEngine.newRescueMission(SEED);
        TestUtils.checkEquals("cannot jump to a non-adjacent node", MoveOutcome.NOT_ADJACENT, engine.move("Stadium"));
        TestUtils.checkEquals("unknown node is not adjacent", MoveOutcome.NOT_ADJACENT, engine.move("Mars"));
        TestUtils.checkEquals("SAFE road with no zombies: move at once", MoveOutcome.MOVED, engine.move("Factory"));
        TestUtils.checkEquals("player is at Factory", "Factory", engine.getState().getPlayer().getLocation());

        GameEngine blocked = GameEngine.newRescueMission(SEED);
        blocked.getState().getGraph().updateRoad("Hospital", "Factory", RoadStatus.BLOCKED, 0);
        TestUtils.checkEquals("BLOCKED road is refused", MoveOutcome.BLOCKED, blocked.move("Factory"));
        TestUtils.checkEquals("player did not move through BLOCKED",
                "Hospital", blocked.getState().getPlayer().getLocation());
    }

    private static void combatStartsOnZombieRoad() {
        GameEngine engine = GameEngine.newRescueMission(SEED);
        TestUtils.checkEquals("DANGEROUS road with 2 zombies opens combat",
                MoveOutcome.COMBAT_STARTED, engine.move("Store"));
        GameState state = engine.getState();
        TestUtils.checkEquals("phase is COMBAT", GamePhase.COMBAT, state.getPhase());
        TestUtils.checkEquals("player has not arrived yet", "Hospital", state.getPlayer().getLocation());
        TestUtils.checkEquals("combat destination remembered", "Store", state.getCombatDestination());
        TestUtils.checkEquals("encounter has 2 zombies", 2, state.getActiveEncounter().getRemainingTotalZombies());
        TestUtils.checkEquals("encounter gets ammo from inventory", 12, state.getActiveEncounter().getAmmoCount());
        TestUtils.checkEquals("cannot move during combat", MoveOutcome.NOT_ALLOWED, engine.move("Factory"));
        TestUtils.check("cannot pick up during combat", engine.pickup().isEmpty());
        TestUtils.check("finish before the fight ends throws", throwsIllegalState(engine::finishEncounter));
    }

    private static void winningCombatClearsRoad() {
        GameEngine engine = GameEngine.newRescueMission(SEED);
        GameState state = engine.getState();
        int ammoBefore = state.getInventory().count(ItemType.AMMO);
        engine.move("Store");
        fightToTheEnd(engine);
        engine.finishEncounter();
        TestUtils.checkEquals("after winning, player arrives at Store", "Store", state.getPlayer().getLocation());
        TestUtils.checkEquals("phase back to PREPARING", GamePhase.PREPARING, state.getPhase());
        TestUtils.check("active encounter cleared", state.getActiveEncounter() == null);
        TestUtils.checkEquals("road is cleared to SAFE", RoadStatus.SAFE,
                state.getGraph().getRoad("Hospital", "Store").getStatus());
        TestUtils.checkEquals("road has 0 zombies", 0, state.getGraph().getRoad("Store", "Hospital").getZombieCount());
        TestUtils.check("ammo used in combat is removed from inventory",
                state.getInventory().count(ItemType.AMMO) < ammoBefore);
        TestUtils.check("finishing twice throws", throwsIllegalState(engine::finishEncounter));
        TestUtils.checkEquals("cleared road: walking back has no combat", MoveOutcome.MOVED, engine.move("Hospital"));
    }

    private static void pickupOnlyOnce() {
        GameEngine engine = GameEngine.newRescueMission(SEED);
        int medkitsBefore = engine.getState().getInventory().count(ItemType.MEDKIT);
        List<Item> first = engine.pickup(); // Hospital luôn có ít nhất 1 medkit
        TestUtils.check("first pickup at Hospital finds items", !first.isEmpty());
        TestUtils.check("items go into the inventory",
                engine.getState().getInventory().count(ItemType.MEDKIT) > medkitsBefore
                        || engine.getState().getInventory().count(ItemType.SERUM) > 0);
        TestUtils.check("second pickup at same place finds nothing", engine.pickup().isEmpty());
    }

    private static void rescueOnlyAtSchoolAndOnce() {
        GameEngine engine = GameEngine.newRescueMission(SEED);
        TestUtils.check("cannot rescue from Hospital", !engine.rescue());
        walkToSchool(engine);
        TestUtils.checkEquals("reached School", "School", engine.getState().getPlayer().getLocation());
        TestUtils.check("rescue at School works", engine.rescue());
        GameState state = engine.getState();
        TestUtils.check("survivor is rescued", state.getSurvivor().isRescued());
        TestUtils.checkEquals("phase is ESCORTING", GamePhase.ESCORTING, state.getPhase());
        TestUtils.checkEquals("objective is now Stadium", "Stadium", state.getObjective());
        long version = state.getGraph().getVersion();
        TestUtils.check("rescue a second time fails", !engine.rescue());
        TestUtils.checkEquals("ambush does not happen twice", version, state.getGraph().getVersion());
    }

    private static void ambushChangesRoadsAndRoute() {
        GameEngine engine = GameEngine.newRescueMission(SEED);
        walkToSchool(engine);
        Graph graph = engine.getState().getGraph();
        TestUtils.checkEquals("before ambush School-Highway is SAFE (cleared on the way)",
                RoadStatus.SAFE, graph.getRoad("School", "Highway").getStatus());
        engine.rescue();
        TestUtils.check("ambush flag set", engine.getState().isAmbushTriggered());
        TestUtils.checkEquals("School-Stadium becomes BLOCKED",
                RoadStatus.BLOCKED, graph.getRoad("Stadium", "School").getStatus());
        TestUtils.checkEquals("School-Highway becomes INFESTED",
                RoadStatus.INFESTED, graph.getRoad("Highway", "School").getStatus());
        TestUtils.checkEquals("School-Highway has 5 zombies", 5, graph.getRoad("School", "Highway").getZombieCount());
        TestUtils.checkEquals("School-Airport is still BLOCKED",
                RoadStatus.BLOCKED, graph.getRoad("School", "Airport").getStatus());

        RouteResult route = engine.getState().getCurrentRoute();
        TestUtils.check("route was recalculated after ambush", route.getGraphVersion() == graph.getVersion());
        TestUtils.checkEquals("escape route leaves School through Highway", "Highway", route.getNodeIds().get(1));
        TestUtils.checkEquals("escape route ends at Stadium", "Stadium",
                route.getNodeIds().get(route.getNodeIds().size() - 1));
        TestUtils.checkEquals("moving onto the collapsed road is refused", MoveOutcome.BLOCKED, engine.move("Stadium"));
    }

    private static void routeValidity() {
        GameEngine engine = GameEngine.newRescueMission(SEED);
        RouteResult route = engine.planRoute(RouteObjective.FEWEST_EDGES);
        TestUtils.check("fresh route is valid", engine.isRouteStillValid(route));
        Graph graph = engine.getState().getGraph();
        // Đổi một road KHÔNG nằm trên route: version đổi nhưng route vẫn đi được
        graph.updateRoad("Harbor", "Church", RoadStatus.DANGEROUS, 2);
        TestUtils.check("route still valid when another road changes", engine.isRouteStillValid(route));
        String a = route.getNodeIds().get(0);
        String b = route.getNodeIds().get(1);
        graph.updateRoad(a, b, RoadStatus.BLOCKED, 0);
        TestUtils.check("route invalid when one of its roads is BLOCKED", !engine.isRouteStillValid(route));
        TestUtils.check("not-found route is not valid", !engine.isRouteStillValid(RouteResult.notFound()));
    }

    private static void useMedkitOutsideCombat() {
        GameEngine engine = GameEngine.newRescueMission(SEED);
        TestUtils.check("medkit not used at full HP", !engine.useItem(ItemType.MEDKIT));
        TestUtils.check("ammo cannot be used outside combat", !engine.useItem(ItemType.AMMO));
        engine.getState().getPlayer().setHp(30);
        int before = engine.getState().getInventory().count(ItemType.MEDKIT);
        TestUtils.check("medkit used when hurt", engine.useItem(ItemType.MEDKIT));
        TestUtils.checkEquals("medkit heals 40", 70, engine.getState().getPlayer().getHp());
        TestUtils.checkEquals("medkit removed from inventory", before - 1,
                engine.getState().getInventory().count(ItemType.MEDKIT));
    }

    private static void noGunMeansNoAmmo() {
        GameState state = RescueMission.newGame(SEED);
        state.getInventory().remove(ItemType.GUN, 1);
        GameEngine engine = new GameEngine(state, new combat.CombatEngine());
        engine.move("Store");
        TestUtils.checkEquals("without a gun the encounter gets 0 ammo", 0, state.getActiveEncounter().getAmmoCount());
        engine.combatAction(CombatAction.SHOOT);
        TestUtils.checkEquals("so shooting uses no ammo", 0, state.getActiveEncounter().getAmmoUsed());
    }

    /** Đi Hospital → Factory → Highway → School, đánh thắng các trận trên đường. */
    static void walkToSchool(GameEngine engine) {
        moveAndFight(engine, "Factory");
        moveAndFight(engine, "Highway");
        moveAndFight(engine, "School");
    }

    /** Đi sang node kề; nếu gặp zombie thì đánh tới khi xong rồi kết thúc trận. */
    static void moveAndFight(GameEngine engine, String destination) {
        if (engine.move(destination) == MoveOutcome.COMBAT_STARTED) {
            fightToTheEnd(engine);
            engine.finishEncounter();
        }
    }

    /** Chiến thuật đơn giản: mỗi 100 ms bắn, chém, máu thấp thì hồi. Dừng khi trận kết thúc. */
    static void fightToTheEnd(GameEngine engine) {
        int time = 0;
        while (!engine.getState().getActiveEncounter().isFinished() && time < MAX_FIGHT_MS) {
            CombatSnapshot snapshot = engine.combatAction(CombatAction.SHOOT);
            if (snapshot.getPlayerHp() < 40) {
                engine.combatAction(CombatAction.HEAL);
            }
            engine.combatAction(CombatAction.KNIFE);
            engine.tickCombat(STEP_MS);
            time += STEP_MS;
        }
    }

    private static boolean throwsUnsupported(Runnable action) {
        try {
            action.run();
            return false;
        } catch (UnsupportedOperationException expected) {
            return true;
        }
    }

    private static boolean throwsIllegalState(Runnable action) {
        try {
            action.run();
            return false;
        } catch (IllegalStateException expected) {
            return true;
        }
    }
}
