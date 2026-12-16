import item.InventorySorter;
import item.Item;
import item.ItemType;
import item.SortOrder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/** Test cho L-04: Insertion Sort trên danh sách đồ. */
public final class InventorySorterTest {

    private InventorySorterTest() {
    }

    public static void run() {
        System.out.println("InventorySorterTest");
        sortsByQuantityAndType();
        isStable();
        doesNotChangeInput();
        edgeCases();
        matchesLibrarySort();
    }

    private static void sortsByQuantityAndType() {
        Item serum = new Item(ItemType.SERUM, 1);
        Item ammo = new Item(ItemType.AMMO, 12);
        Item bomb = new Item(ItemType.BOMB, 2);
        List<Item> items = List.of(serum, ammo, bomb);
        TestUtils.checkEquals("BY_QUANTITY: 12, 2, 1", List.of(ammo, bomb, serum),
                InventorySorter.sort(items, SortOrder.BY_QUANTITY));
        TestUtils.checkEquals("BY_TYPE: AMMO, BOMB, SERUM", List.of(ammo, bomb, serum),
                InventorySorter.sort(items, SortOrder.BY_TYPE));
        TestUtils.checkEquals("BY_TYPE ignores quantity: GUN x1 before AMMO x12",
                List.of(new Item(ItemType.GUN, 1), ammo),
                InventorySorter.sort(List.of(ammo, new Item(ItemType.GUN, 1)), SortOrder.BY_TYPE));
    }

    private static void isStable() {
        List<Item> sameQuantity = List.of(new Item(ItemType.SERUM, 1),
                new Item(ItemType.GUN, 1), new Item(ItemType.KNIFE, 1));
        TestUtils.checkEquals("stable: equal quantities keep their original order", sameQuantity,
                InventorySorter.sort(sameQuantity, SortOrder.BY_QUANTITY));
    }

    private static void doesNotChangeInput() {
        List<Item> items = new ArrayList<>(List.of(new Item(ItemType.SERUM, 1), new Item(ItemType.AMMO, 9)));
        List<Item> before = new ArrayList<>(items);
        InventorySorter.sort(items, SortOrder.BY_QUANTITY);
        TestUtils.checkEquals("input list is not modified", before, items);
    }

    private static void edgeCases() {
        TestUtils.check("empty list -> empty list",
                InventorySorter.sort(List.of(), SortOrder.BY_TYPE).isEmpty());
        List<Item> one = List.of(new Item(ItemType.GUN, 1));
        TestUtils.checkEquals("single item unchanged", one, InventorySorter.sort(one, SortOrder.BY_QUANTITY));
        TestUtils.check("null list throws", throwsIae(null, SortOrder.BY_TYPE));
        TestUtils.check("null order throws", throwsIae(one, null));
    }

    // Đáp án độc lập: List.sort của Java cũng ổn định nên kết quả phải giống hệt
    private static void matchesLibrarySort() {
        Random random = new Random(7);
        Comparator<Item> byQuantity = Comparator.comparingInt(Item::getQuantity).reversed();
        Comparator<Item> byType = Comparator.comparing(Item::getType);
        boolean allMatch = true;
        for (int round = 0; round < 500; round++) {
            List<Item> items = randomItems(random);
            allMatch &= sameAsLibrary(items, SortOrder.BY_QUANTITY, byQuantity);
            allMatch &= sameAsLibrary(items, SortOrder.BY_TYPE, byType);
        }
        TestUtils.check("matches java List.sort on 500 random lists x 2 orders", allMatch);
    }

    private static List<Item> randomItems(Random random) {
        ItemType[] types = ItemType.values();
        List<Item> items = new ArrayList<>();
        int size = random.nextInt(20);
        for (int i = 0; i < size; i++) {
            items.add(new Item(types[random.nextInt(types.length)], 1 + random.nextInt(5)));
        }
        return items;
    }

    private static boolean sameAsLibrary(List<Item> items, SortOrder order, Comparator<Item> comparator) {
        List<Item> expected = new ArrayList<>(items);
        expected.sort(comparator);
        return expected.equals(InventorySorter.sort(items, order));
    }

    private static boolean throwsIae(List<Item> items, SortOrder order) {
        try {
            InventorySorter.sort(items, order);
            return false;
        } catch (IllegalArgumentException e) {
            return true;
        }
    }
}
