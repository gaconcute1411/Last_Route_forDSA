import game.GameEngine;
import game.GameState;
import graph.RouteResult;
import model.GamePhase;
import ui.GameWindow;

import java.util.List;

/** Test cho L-04: route ghé tiếp tế hiện trên bản đồ. Không mở cửa sổ, chỉ gọi hàm chọn route. */
public final class GameWindowTest {

    private GameWindowTest() {
    }

    public static void run() {
        System.out.println("GameWindowTest");
        supplyRouteFollowsTheMission();
        supplyRouteAfterAmbush();
        noSupplyRouteAfterMissionEnds();
    }

    private static void supplyRouteFollowsTheMission() {
        GameEngine engine = GameEngine.newRescueMission(42L);
        GameState state = engine.getState();
        RouteResult direct = state.getCurrentRoute();
        TestUtils.check("no supply stop: shows the engine route", GameWindow.routeToShow(state, null) == direct);

        RouteResult viaStore = GameWindow.routeToShow(state, "Store");
        TestUtils.checkEquals("supply route: Hospital -> Store -> School",
                List.of("Hospital", "Apartment", "Store", "Apartment", "Police", "Highway", "School"),
                viaStore.getNodeIds());
        TestUtils.check("choosing a supply route does not change the game state",
                state.getCurrentRoute() == direct && state.getPlayer().getLocation().equals("Hospital")
                        && !state.getLootMap().isCollected("Store"));
        TestUtils.check("place without loot: shows the engine route",
                GameWindow.routeToShow(state, "School") == direct);

        engine.move("Apartment");
        RouteResult afterOneMove = GameWindow.routeToShow(state, "Store");
        TestUtils.checkEquals("after a move the route starts from the new location", "Apartment",
                afterOneMove.getNodeIds().get(0));
        TestUtils.checkEquals("and still goes to Store next", "Store", afterOneMove.getNodeIds().get(1));

        engine.move("Store");
        engine.pickup();
        TestUtils.check("after picking up: back to the engine route",
                GameWindow.routeToShow(state, "Store") == state.getCurrentRoute());
    }

    private static void supplyRouteAfterAmbush() {
        GameEngine engine = GameEngine.newRescueMission(42L);
        GameEngineTest.walkToSchool(engine);
        engine.rescue();
        List<String> nodes = GameWindow.routeToShow(engine.getState(), "Police").getNodeIds();
        TestUtils.check("after ambush: School -> Police -> Stadium avoids the collapsed road",
                nodes.get(0).equals("School") && nodes.get(1).equals("Highway")
                        && nodes.contains("Police") && nodes.get(nodes.size() - 1).equals("Stadium"));
    }

    private static void noSupplyRouteAfterMissionEnds() {
        GameEngine engine = GameEngine.newRescueMission(42L);
        GameEngineTest.walkToSchool(engine);
        engine.rescue();
        GameEngineTest.moveAndFight(engine, "Highway");
        GameEngineTest.moveAndFight(engine, "Stadium");
        TestUtils.checkEquals("mission is over", GamePhase.WON, engine.getState().getPhase());
        TestUtils.check("no route after the mission ends",
                GameWindow.routeToShow(engine.getState(), "Police") == null);
    }
}
