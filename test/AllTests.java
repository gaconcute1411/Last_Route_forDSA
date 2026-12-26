import combat.CombatTestRunner;

/** Chạy toàn bộ test. Thoát với mã 1 nếu có test fail (dùng được cho CI). */
public final class AllTests {

    private AllTests() {
    }

    public static void main(String[] args) {
        BFSTest.run();
        System.out.println();
        DFSTest.run();
        System.out.println();
        UseCaseL01Test.run();
        System.out.println();
        RoutePlannerTest.run();
        System.out.println();
        InventoryTest.run();
        System.out.println();
        ItemSpawnerTest.run();
        System.out.println();
        SupplyRouteTest.run();
        System.out.println();
        LevelMapsTest.run();
        System.out.println();
        SearchTraceTest.run();
        System.out.println();
        RescueOrderTest.run();
        System.out.println();
        InventorySorterTest.run();
        System.out.println();
        InventoryPanelTest.run();
        System.out.println();
        SpriteTest.run();
        SoundTest.run();
        System.out.println();
        GraphTest.run();
        System.out.println();
        GameStateTest.run();
        System.out.println();
        CityMapPanelTest.run();
        System.out.println();
        AlgorithmPanelTest.run();
        System.out.println();
        GameEngineTest.run();
        System.out.println();
        MissionTest.run();
        System.out.println();
        LevelTest.run();
        System.out.println();
        GameWindowTest.run();
        System.out.println();
        LevelSelectTest.run();
        System.out.println();
        GuideTest.run();
        System.out.println();
        CombatTargetTest.run();
        System.out.println();
        CombatMoveTest.run();
        System.out.println();
        CombatControlsTest.run();
        System.out.println();
        TestUtils.check("CombatTestRunner scenarios pass", CombatTestRunner.run());
        System.out.println();
        CombatProfileTest.run();

        if (!TestUtils.summary()) {
            System.exit(1);
        }
    }
}
