import combat.CombatEngine;
import combat.CombatProfile;
import game.GameEngine;
import game.GameState;
import game.LevelAlgorithm;
import game.LevelCatalog;
import game.LevelDefinition;
import graph.Graph;
import item.Inventory;
import item.ItemSpawner;
import model.GamePhase;
import model.Player;
import model.RoadStatus;
import model.Survivor;

import java.util.List;

/** Test cho hệ thống 3 màn trong GameEngine (D-08). */
public final class LevelTest {

    private LevelTest() {
    }

    public static void run() {
        System.out.println("LevelTest");
        catalog();
        level1WanderingRunsOutOfFuel();
        level1WinsWithLastFuel();
        level2DfsRouteGivesThreeStars();
        level3DeadlineLoses();
        level3FifoVehicle();
        vehicleCapacity();
        classicMissionUnchanged();
    }

    private static void catalog() {
        for (int level = 1; level <= LevelCatalog.LEVEL_COUNT; level++) {
            GameEngine engine = GameEngine.newLevel(level, 7L);
            GameState state = engine.getState();
            TestUtils.checkEquals("level " + level + ": player at start", state.getLevel().getStart(),
                    state.getPlayer().getLocation());
            TestUtils.check("level " + level + ": has a route at start", state.getCurrentRoute().isReachable());
            TestUtils.checkEquals("level " + level + ": combat uses the level profile",
                    CombatProfile.forLevel(level), engine.getCombatEngine().getProfile());
            TestUtils.checkEquals("level " + level + ": no stars before winning", 0, engine.getStars());
        }
        TestUtils.checkEquals("level 1 shows BFS", LevelAlgorithm.BFS_QUEUE, LevelCatalog.create(1).getAlgorithm());
        TestUtils.checkEquals("level 3 shows the rescue order", LevelAlgorithm.RESCUE_ORDER,
                LevelCatalog.create(3).getAlgorithm());
        TestUtils.checkEquals("level 1 fuel = fewest roads + 1", 4, LevelCatalog.create(1).getFuel());
        TestUtils.checkEquals("level 1 suggests the BFS route (fewest roads)", 3,
                GameEngine.newLevel(1, 1L).getState().getCurrentRoute().getHops());
        TestUtils.checkEquals("level 3 suggests the shortest way to the most urgent survivor",
                List.of("Garage", "Pool", "Cinema"), GameEngine.newLevel(3, 1L).getState().getCurrentRoute().getNodeIds());
        TestUtils.check("level 0 is rejected", throwsIllegalArgument(() -> GameEngine.newLevel(0, 1L)));
        TestUtils.check("level 4 is rejected", throwsIllegalArgument(() -> LevelCatalog.create(4)));
    }

    private static void level1WanderingRunsOutOfFuel() {
        GameEngine engine = GameEngine.newLevel(1, 1L);
        String[] steps = {"Pharmacy", "Hospital", "Pharmacy"};
        for (String step : steps) {
            engine.move(step);
        }
        TestUtils.checkEquals("level 1: 1 fuel left after 3 roads", 1, engine.getState().getFuelLeft());
        TestUtils.checkEquals("level 1: still playing", GamePhase.PREPARING, engine.getState().getPhase());
        engine.move("Hospital");
        TestUtils.checkEquals("level 1: out of fuel = LOST", GamePhase.LOST, engine.getState().getPhase());
    }

    private static void level1WinsWithLastFuel() {
        GameEngine engine = GameEngine.newLevel(1, 1L);
        String[] safeRoute = {"Pharmacy", "Market", "Bridge", "Checkpoint"};
        for (String step : safeRoute) {
            engine.move(step);
        }
        TestUtils.checkEquals("level 1: reaching the goal with the last fuel wins", GamePhase.WON,
                engine.getState().getPhase());
        TestUtils.checkEquals("level 1: 4 turns > par 3 gives 2 stars", 2, engine.getStars());
    }

    private static void level2DfsRouteGivesThreeStars() {
        GameEngine engine = GameEngine.newLevel(2, 1L);
        TestUtils.checkEquals("level 2: suggested route is the DFS route",
                List.of("Camp", "Subway", "Tunnel", "Farm", "Shelter"),
                engine.getState().getCurrentRoute().getNodeIds());
        for (String step : List.of("Subway", "Tunnel", "Farm", "Shelter")) {
            engine.move(step);
        }
        TestUtils.checkEquals("level 2: WON", GamePhase.WON, engine.getState().getPhase());
        TestUtils.checkEquals("level 2: full HP and par turns = 3 stars", 3, engine.getStars());
    }

    private static void level3DeadlineLoses() {
        GameEngine engine = GameEngine.newLevel(3, 1L);
        TestUtils.checkEquals("level 3: most urgent survivor first", "Cinema", engine.getState().getObjective());
        engine.move("Bakery");
        engine.move("Bank");
        TestUtils.check("level 3: picks up An", engine.rescue());
        engine.move("Lab");
        engine.move("Hotel");
        TestUtils.checkEquals("level 3: Bình can still wait at turn 4", GamePhase.ESCORTING, engine.getState().getPhase());
        engine.move("Pool");
        TestUtils.checkEquals("level 3: Bình not picked up by turn 4 = LOST", GamePhase.LOST,
                engine.getState().getPhase());
    }

    private static void level3FifoVehicle() {
        GameEngine engine = GameEngine.newLevel(3, 2L);
        GameState state = engine.getState();
        GameEngineTest.moveAndFight(engine, "Pool");
        GameEngineTest.moveAndFight(engine, "Cinema");
        TestUtils.check("level 3: picks up Bình", engine.rescue());
        TestUtils.checkEquals("level 3: next target is Chi (6 turns) before An (9 turns)", "Dock", state.getObjective());
        GameEngineTest.moveAndFight(engine, "Zoo");
        GameEngineTest.moveAndFight(engine, "Dock");
        TestUtils.check("level 3: picks up Chi", engine.rescue());
        TestUtils.checkEquals("level 3: vehicle queue in boarding order", "Bình,Chi", names(state.getVehicle()));
        TestUtils.checkEquals("level 3: full vehicle heads to Fort", "Fort", state.getObjective());
        GameEngineTest.moveAndFight(engine, "Fort");
        TestUtils.checkEquals("level 3: first in, first out", "Bình,Chi", names(state.getDelivered()));
        TestUtils.check("level 3: vehicle empty after unloading", state.getVehicle().isEmpty());
        TestUtils.checkEquals("level 3: not won while An waits", GamePhase.PREPARING, state.getPhase());
        for (String step : List.of("Mart", "Lab", "Bank")) {
            GameEngineTest.moveAndFight(engine, step);
        }
        TestUtils.check("level 3: picks up An", engine.rescue());
        for (String step : List.of("Lab", "Mart", "Fort")) {
            GameEngineTest.moveAndFight(engine, step);
        }
        TestUtils.checkEquals("level 3: all three delivered = WON", GamePhase.WON, state.getPhase());
    }

    private static String names(List<Survivor> survivors) {
        StringBuilder text = new StringBuilder();
        for (Survivor survivor : survivors) {
            if (text.length() > 0) {
                text.append(',');
            }
            text.append(survivor.getName());
        }
        return text.toString();
    }

    // Xe chở 1 người, hai người chờ cùng một chỗ: chỉ đón được người đầu
    private static void vehicleCapacity() {
        Graph graph = new Graph();
        graph.addNode("A");
        graph.addNode("B");
        graph.addRoad("A", "B", RoadStatus.SAFE, 1);
        LevelDefinition level = new LevelDefinition(9, "Test", "Test", LevelAlgorithm.BFS_QUEUE, "A", "A",
                List.of(new LevelDefinition.SurvivorSpec("X", "B", 0), new LevelDefinition.SurvivorSpec("Y", "B", 0)),
                1, LevelDefinition.UNLIMITED, false, List.of(), 1);
        GameState state = new GameState(level, graph, new Player("A"),
                List.of(new Survivor("X", "B"), new Survivor("Y", "B")), new Inventory(),
                ItemSpawner.spawn(1L, List.of()), 1L);
        GameEngine engine = new GameEngine(state, new CombatEngine());
        engine.move("B");
        TestUtils.check("capacity 1: first rescue works", engine.rescue());
        TestUtils.check("capacity 1: second rescue refused", !engine.rescue());
        engine.move("A");
        TestUtils.checkEquals("capacity 1: one delivered, not won yet", GamePhase.PREPARING, state.getPhase());
        engine.move("B");
        TestUtils.check("capacity 1: second trip picks up Y", engine.rescue());
        engine.move("A");
        TestUtils.checkEquals("capacity 1: both delivered = WON", GamePhase.WON, state.getPhase());
    }

    private static void classicMissionUnchanged() {
        GameEngine engine = GameEngine.newRescueMission(1L);
        TestUtils.checkEquals("classic mission is not one of the 3 levels", LevelCatalog.RESCUE_MISSION_NUMBER,
                engine.getState().getLevel().getNumber());
        TestUtils.check("classic mission keeps NORMAL combat", engine.getCombatEngine().getProfile().isLegacy());
    }

    private static boolean throwsIllegalArgument(Runnable action) {
        try {
            action.run();
            return false;
        } catch (IllegalArgumentException expected) {
            return true;
        }
    }
}
