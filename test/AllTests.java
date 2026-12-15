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

        if (!TestUtils.summary()) {
            System.exit(1);
        }
    }
}
