import game.GameEngine;
import game.GameState;
import game.LevelCatalog;
import model.GamePhase;
import model.Survivor;
import ui.GuidePage;
import ui.GuidePages;
import ui.GuidePanel;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;

/** Test cho D-11: đường đi mẫu trong hướng dẫn phải thắng thật, trang nào cũng đủ ảnh và vừa cửa sổ. */
public final class GuideTest {

    private static final int PAGE_WIDTH = 1020;
    /** Cửa sổ cao 760, trừ thanh nút phía dưới. */
    private static final int PAGE_HEIGHT = 696;

    private GuideTest() {
    }

    public static void run() {
        System.out.println("GuideTest");
        sampleRoutesWin();
        quietRouteOfLevel1();
        detourOfLevel3();
        pagesMatchTheirNumbers();
        picturesExist();
        pagesFitTheWindow();
        turningPages();
    }

    private static void sampleRoutesWin() {
        for (int level = 1; level <= LevelCatalog.LEVEL_COUNT; level++) {
            GameEngine engine = GameEngine.newLevel(level, 42L);
            follow(engine, GuidePages.sampleRoute(level));
            GameState state = engine.getState();
            TestUtils.checkEquals("level " + level + ": the sample route wins", GamePhase.WON, state.getPhase());
            TestUtils.check("level " + level + ": within the par turns",
                    state.getTurn() <= state.getLevel().getParTurns());
        }
    }

    private static void quietRouteOfLevel1() {
        GameEngine engine = GameEngine.newLevel(1, 42L);
        for (String place : GuidePages.quietRouteOfLevel1()) {
            engine.move(place); // không đánh trận nào: gặp zombie thì kẹt lại và test fail
        }
        TestUtils.checkEquals("level 1: the quiet route wins without a fight", GamePhase.WON,
                engine.getState().getPhase());
        TestUtils.checkEquals("level 1: the quiet route earns 2 stars", 2, engine.getStars());
    }

    // Trang màn 3 nói vòng qua Mart vẫn kịp đón An, chỉ mất sao về lượt
    private static void detourOfLevel3() {
        GameEngine engine = GameEngine.newLevel(3, 42L);
        follow(engine, GuidePages.sampleRoute(3).subList(0, 5));
        int hpBefore = engine.getState().getPlayer().getHp();
        for (String place : List.of("Mart", "Lab", "Bank")) {
            engine.move(place);
        }
        engine.rescue();
        for (String place : List.of("Lab", "Mart", "Fort")) {
            engine.move(place);
        }
        TestUtils.checkEquals("level 3: the detour through Mart wins", GamePhase.WON, engine.getState().getPhase());
        TestUtils.check("level 3: the detour has no fight and goes over the par turns",
                engine.getState().getPlayer().getHp() == hpBefore
                        && engine.getState().getTurn() > engine.getState().getLevel().getParTurns());
    }

    // Đi theo đường mẫu, tới chỗ có người chờ thì cứu, gặp zombie thì đánh
    private static void follow(GameEngine engine, List<String> route) {
        for (String place : route) {
            GameEngineTest.moveAndFight(engine, place);
            for (Survivor survivor : engine.getState().getWaitingSurvivors()) {
                if (survivor.getLocation().equals(place)) {
                    engine.rescue();
                    break;
                }
            }
        }
    }

    private static void pagesMatchTheirNumbers() {
        List<GuidePage> pages = GuidePages.all();
        TestUtils.checkEquals("combat page number", "Đánh zombie", pages.get(GuidePages.COMBAT_PAGE).getTab());
        for (int level = 1; level <= LevelCatalog.LEVEL_COUNT; level++) {
            TestUtils.checkEquals("page of level " + level, "Màn " + level,
                    pages.get(GuidePages.FIRST_LEVEL_PAGE + level - 1).getTab());
        }
    }

    private static void picturesExist() {
        for (GuidePage page : GuidePages.all()) {
            for (String path : page.getImagePaths()) {
                TestUtils.check("picture exists: " + path, new File("assets/game/" + path).isFile());
            }
        }
    }

    private static void pagesFitTheWindow() {
        GuidePanel panel = new GuidePanel(() -> { });
        BufferedImage canvas = new BufferedImage(PAGE_WIDTH, PAGE_HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = canvas.createGraphics();
        for (int page = 0; page < panel.getPageCount(); page++) {
            panel.showPage(page);
            int height = panel.contentHeight(g, PAGE_WIDTH);
            TestUtils.check("page " + (page + 1) + " fits the window (" + height + " px)", height <= PAGE_HEIGHT);
        }
        g.dispose();
    }

    private static void turningPages() {
        GuidePanel panel = new GuidePanel(() -> { });
        panel.showPage(-1);
        TestUtils.checkEquals("no page before the first", 0, panel.getPage());
        panel.showPage(panel.getPageCount());
        TestUtils.checkEquals("no page after the last", 0, panel.getPage());
        panel.open(GuidePages.COMBAT_PAGE, "Vào trận");
        TestUtils.checkEquals("opens at the requested page", GuidePages.COMBAT_PAGE, panel.getPage());
    }
}
