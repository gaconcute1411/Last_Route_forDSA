import game.GameEngine;
import game.GameState;
import game.LevelCatalog;
import game.RescueMission;
import graph.DFS;
import ui.CityMapPanel;

import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Test cho D-04: CityMapPanel. Không mở cửa sổ: vẽ vào ảnh và giả lập cú bấm chuột bằng code. */
public final class CityMapPanelTest {

    private CityMapPanelTest() {
    }

    public static void run() {
        System.out.println("CityMapPanelTest");
        List<String> clicks = new ArrayList<>();
        CityMapPanel panel = new CityMapPanel(clicks::add);
        panel.setSize(840, 520);
        TestUtils.check("no state yet: no node anywhere", panel.nodeAt(100, 100) == null);

        GameState state = RescueMission.newGame(1L);
        panel.showState(state);

        Point hospital = panel.screenPosition("Hospital");
        TestUtils.check("every node has a screen position inside the panel", allInside(panel, state));
        TestUtils.checkEquals("nodeAt finds Hospital at its position", "Hospital", panel.nodeAt(hospital.x, hospital.y));
        TestUtils.checkEquals("nodeAt works near the edge of the circle", "Hospital",
                panel.nodeAt(hospital.x + CityMapPanel.NODE_RADIUS - 1, hospital.y));
        TestUtils.check("empty space is not a node", panel.nodeAt(1, 1) == null);
        TestUtils.check("unknown node has no position", panel.screenPosition("Mars") == null);

        press(panel, hospital);
        press(panel, new Point(1, 1));
        TestUtils.checkEquals("click on a node reports its name once", List.of("Hospital"), clicks);
        TestUtils.checkEquals("clicking does not move the player (GameEngine decides)",
                "Hospital", state.getPlayer().getLocation());

        List<String> route = new ArrayList<>(List.of("Hospital", "Factory"));
        panel.setRoute(route);
        route.add("Highway");
        TestUtils.checkEquals("route overlay keeps its own copy", List.of("Hospital", "Factory"), panel.getRoute());
        panel.setRoute(null);
        TestUtils.check("null clears the route", panel.getRoute().isEmpty());

        panel.showWarning("AMBUSH");
        TestUtils.checkEquals("warning is shown", "AMBUSH", panel.getWarning());
        TestUtils.check("panel paints without errors", paints(panel));

        RescueMission.applyAmbush(state.getGraph()); // road đổi trạng thái: vẫn vẽ được
        panel.setSize(400, 260);
        Point small = panel.screenPosition("Hospital");
        TestUtils.check("map scales with panel size", small.x < hospital.x || small.y < hospital.y);
        TestUtils.check("panel still paints after resize", paints(panel));
        algorithmHooks();
    }

    // D-08: hook tô node đã thăm, đánh số Queue/Stack, tô vùng liên thông; vẽ được mọi màn
    private static void algorithmHooks() {
        CityMapPanel panel = new CityMapPanel(name -> { });
        panel.setSize(880, 610);
        for (int level = 1; level <= LevelCatalog.LEVEL_COUNT; level++) {
            GameState state = GameEngine.newLevel(level, 3L).getState();
            panel.showState(state);
            panel.setRegions(DFS.connectedComponents(state.getGraph()));
            panel.setHighlight(Set.of(state.getPlayer().getLocation()), List.of(state.getPlayer().getLocation()));
            TestUtils.check("level " + level + ": map with highlights paints without errors", paints(panel));
            TestUtils.check("level " + level + ": every node inside the panel", allInside(panel, state));
        }
        TestUtils.checkEquals("highlight is kept", Set.of("Hospital"), panel.getHighlighted());
        TestUtils.checkEquals("one region on a connected map", 1, panel.getRegions().size());
        panel.setHighlight(null, null);
        panel.setRegions(null);
        TestUtils.check("null clears the highlight", panel.getHighlighted().isEmpty());
        TestUtils.check("null clears the regions", panel.getRegions().isEmpty());
    }

    private static boolean allInside(CityMapPanel panel, GameState state) {
        for (String name : state.getGraph().getNodeNames()) {
            Point p = panel.screenPosition(name);
            if (p.x < 0 || p.y < 0 || p.x > panel.getWidth() || p.y > panel.getHeight()) {
                return false;
            }
        }
        return true;
    }

    private static void press(CityMapPanel panel, Point p) {
        panel.dispatchEvent(new MouseEvent(panel, MouseEvent.MOUSE_PRESSED, 0, 0, p.x, p.y, 1, false));
    }

    private static boolean paints(CityMapPanel panel) {
        BufferedImage image = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            panel.paint(g);
            return true;
        } catch (RuntimeException e) {
            System.out.println("         " + e);
            return false;
        } finally {
            g.dispose();
        }
    }
}
