import graph.BFS;
import graph.DFS;
import graph.Graph;
import graph.LevelMaps;
import graph.RouteStrategy;
import graph.SearchStep;
import graph.SearchTrace;
import ui.AlgorithmPanel;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/** Test cho bảng mô phỏng thuật toán (L-08). Không mở cửa sổ. */
public final class AlgorithmPanelTest {

    private AlgorithmPanelTest() {
    }

    public static void run() {
        System.out.println("AlgorithmPanelTest");
        stepsThroughWholeTrace();
        descriptions();
        doesNotChangeGraph();
    }

    private static void stepsThroughWholeTrace() {
        List<SearchStep> seen = new ArrayList<>();
        AlgorithmPanel panel = new AlgorithmPanel(step -> seen.add(step));
        panel.setSize(470, 150);
        TestUtils.check("no trace: no step", panel.getStep() == null && !panel.next());
        TestUtils.check("paints without a trace", paints(panel));

        SearchTrace trace = BFS.trace(LevelMaps.level1(), "Hospital", "Checkpoint", RouteStrategy.EMERGENCY);
        panel.setTrace(trace, "BFS", AlgorithmPanel.ContainerKind.QUEUE);
        int moves = 0;
        while (panel.next()) {
            moves++;
        }
        TestUtils.checkEquals("next() walks through every step", trace.getSteps().size() - 1, moves);
        TestUtils.checkEquals("stops at the last step", SearchStep.Kind.FOUND, panel.getStep().getKind());
        TestUtils.checkEquals("listener hears every step once", trace.getSteps().size(), seen.size());
        TestUtils.check("paints at the last step", paints(panel));
        panel.reset();
        TestUtils.checkEquals("reset goes back to step 0", 0, panel.getStepIndex());
        panel.setTrace(null, null, null);
        TestUtils.check("null trace clears the panel", panel.getStep() == null);
    }

    private static void descriptions() {
        SearchStep visit = new SearchStep(SearchStep.Kind.VISIT, "A", List.of("A"), List.of("A"));
        TestUtils.check("queue visit mentions the head",
                AlgorithmPanel.describe(visit, AlgorithmPanel.ContainerKind.QUEUE).contains("ĐẦU"));
        TestUtils.check("stack visit mentions the top",
                AlgorithmPanel.describe(visit, AlgorithmPanel.ContainerKind.STACK).contains("ĐỈNH"));
        TestUtils.check("null step has a message", !AlgorithmPanel.describe(null, AlgorithmPanel.ContainerKind.LIST).isEmpty());
    }

    private static void doesNotChangeGraph() {
        Graph g = LevelMaps.level2();
        long version = g.getVersion();
        AlgorithmPanel panel = new AlgorithmPanel(step -> { });
        panel.setTrace(DFS.traceLowestZombies(g, "Camp", "Shelter"), "DFS", AlgorithmPanel.ContainerKind.STACK);
        while (panel.next()) {
            // chạy hết các bước
        }
        TestUtils.checkEquals("stepping never changes the map", version, g.getVersion());
    }

    private static boolean paints(AlgorithmPanel panel) {
        BufferedImage image = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            panel.paint(g);
            return true;
        } catch (RuntimeException e) {
            e.printStackTrace();
            return false;
        } finally {
            g.dispose();
        }
    }
}
