import game.GameEngine;
import game.GameState;
import game.LevelAlgorithm;
import game.LevelCatalog;
import game.ProgressStore;
import graph.SearchStep;
import graph.SearchTrace;
import ui.AlgorithmPanel;
import ui.GameWindow;
import ui.LevelSelectPanel;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Test cho D-09: lưu tiến độ, màn hình chọn màn, trace của bảng mô phỏng theo từng màn. */
public final class LevelSelectTest {

    private LevelSelectTest() {
    }

    public static void run() {
        System.out.println("LevelSelectTest");
        Path folder = null;
        try {
            folder = Files.createTempDirectory("last-route-test");
            progressIsSaved(folder.resolve("progress.properties"));
            brokenFileStartsFresh(folder.resolve("broken.properties"));
            levelSelectPanel(folder.resolve("panel.properties"));
        } catch (IOException e) {
            TestUtils.check("temp folder can be created: " + e.getMessage(), false);
        } finally {
            deleteQuietly(folder);
        }
        tracePerLevel();
    }

    private static void progressIsSaved(Path file) {
        ProgressStore store = new ProgressStore(file);
        TestUtils.check("new store: level 1 open", store.isUnlocked(1));
        TestUtils.check("new store: level 2 locked", !store.isUnlocked(2));
        TestUtils.check("level 4 never unlocked", !store.isUnlocked(4));
        TestUtils.check("record win saves the file", store.recordWin(1, 2));
        TestUtils.check("winning level 1 opens level 2", store.isUnlocked(2));
        store.recordWin(1, 1);
        TestUtils.checkEquals("only the best stars are kept", 2, store.getStars(1));
        ProgressStore reloaded = new ProgressStore(file);
        TestUtils.checkEquals("stars survive a restart", 2, reloaded.getStars(1));
        TestUtils.check("unlock survives a restart", reloaded.isUnlocked(2) && !reloaded.isUnlocked(3));
        boolean thrown = false;
        try {
            store.recordWin(1, 4);
        } catch (IllegalArgumentException e) {
            thrown = true;
        }
        TestUtils.check("4 stars is rejected", thrown);
    }

    private static void brokenFileStartsFresh(Path file) throws IOException {
        Files.writeString(file, "level.1.stars=abc\nlevel.2.stars=9\n");
        ProgressStore store = new ProgressStore(file);
        TestUtils.checkEquals("bad number reads as 0 stars", 0, store.getStars(1));
        TestUtils.checkEquals("stars are capped at 3", 3, store.getStars(2));
    }

    private static void levelSelectPanel(Path file) {
        ProgressStore store = new ProgressStore(file);
        List<Integer> started = new ArrayList<>();
        LevelSelectPanel panel = new LevelSelectPanel(store, started::add, () -> { });
        panel.setSize(1220, 760);
        panel.showProgress(store);
        TestUtils.checkEquals("selects the highest open level", 1, panel.getSelectedLevel());
        TestUtils.check("locked level cannot be selected", !panel.selectLevel(3));
        store.recordWin(1, 3);
        store.recordWin(2, 1);
        panel.showProgress(store);
        TestUtils.checkEquals("after two wins level 3 is selected", 3, panel.getSelectedLevel());
        TestUtils.check("open level can be selected", panel.selectLevel(2));
        panel.startSelected();
        TestUtils.checkEquals("start reports the selected level", List.of(2), started);
        TestUtils.checkEquals("no card at the top-left corner", 0, panel.levelAt(1, 1));
        TestUtils.check("level select paints without errors", paints(panel));
    }

    private static void tracePerLevel() {
        for (int level = 1; level <= LevelCatalog.LEVEL_COUNT; level++) {
            GameState state = GameEngine.newLevel(level, 4L).getState();
            SearchTrace trace = GameWindow.traceFor(state);
            TestUtils.check("level " + level + ": trace has steps", !trace.getSteps().isEmpty());
            TestUtils.checkEquals("level " + level + ": trace ends with FOUND", SearchStep.Kind.FOUND,
                    trace.getSteps().get(trace.getSteps().size() - 1).getKind());
        }
        GameState level1 = GameEngine.newLevel(1, 4L).getState();
        TestUtils.checkEquals("level 1 trace route = suggested route length", 3,
                GameWindow.traceFor(level1).getResult().getHops());
        GameState level3 = GameEngine.newLevel(3, 4L).getState();
        List<SearchStep> sortSteps = GameWindow.traceFor(level3).getSteps();
        TestUtils.checkEquals("level 3 trace ends with the rescue order", "Cinema",
                sortSteps.get(sortSteps.size() - 1).getContainer().get(0));
        TestUtils.checkEquals("level 2 shows a stack", AlgorithmPanel.ContainerKind.STACK,
                GameWindow.containerKindFor(LevelAlgorithm.DFS_BACKTRACK));
        TestUtils.checkEquals("level 1 shows a queue", AlgorithmPanel.ContainerKind.QUEUE,
                GameWindow.containerKindFor(LevelAlgorithm.BFS_QUEUE));
    }

    private static boolean paints(LevelSelectPanel panel) {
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

    private static void deleteQuietly(Path folder) {
        if (folder == null) {
            return;
        }
        File[] files = folder.toFile().listFiles();
        if (files != null) {
            for (File file : files) {
                file.delete();
            }
        }
        folder.toFile().delete();
    }
}
