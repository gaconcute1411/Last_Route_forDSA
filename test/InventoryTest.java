import combat.CombatResult;
import item.Inventory;
import item.Item;
import item.ItemType;

import java.util.List;

/** Test cho L-03: Item + Inventory. */
public final class InventoryTest {

    private InventoryTest() {
    }

    public static void run() {
        System.out.println("InventoryTest");
        itemRejectsInvalidInput();
        addAndCount();
        addStacksSameType();
        addRespectsMaxStack();
        useConsumables();
        weaponsAreNotUsedUp();
        removeIsAllOrNothing();
        getItemsIsOrderedAndReadOnly();
        starterKit();
        applyCombatResultUseCase();
    }

    private static void itemRejectsInvalidInput() {
        TestUtils.check("Item quantity 0 throws", throwsIae(() -> new Item(ItemType.AMMO, 0)));
        TestUtils.check("Item negative quantity throws", throwsIae(() -> new Item(ItemType.AMMO, -3)));
        TestUtils.check("Item null type throws", throwsIae(() -> new Item(null, 1)));
        TestUtils.check("Inventory.add(null) throws", throwsIae(() -> new Inventory().add(null)));
    }

    private static void addAndCount() {
        Inventory inv = new Inventory();
        TestUtils.checkEquals("empty inventory has 0 ammo", 0, inv.count(ItemType.AMMO));
        TestUtils.check("add 5 ammo returns true", inv.add(new Item(ItemType.AMMO, 5)));
        TestUtils.checkEquals("count ammo = 5", 5, inv.count(ItemType.AMMO));
    }

    private static void addStacksSameType() {
        Inventory inv = new Inventory();
        inv.add(new Item(ItemType.AMMO, 5));
        inv.add(new Item(ItemType.AMMO, 7));
        TestUtils.checkEquals("same type stacks: 5 + 7 = 12", 12, inv.count(ItemType.AMMO));
    }

    private static void addRespectsMaxStack() {
        Inventory inv = new Inventory();
        inv.add(new Item(ItemType.AMMO, 50));
        TestUtils.check("partial add: 50 + 20 ammo returns true", inv.add(new Item(ItemType.AMMO, 20)));
        TestUtils.checkEquals("partial add: ammo capped at 60", 60, inv.count(ItemType.AMMO));
        TestUtils.check("full: adding more ammo returns false", !inv.add(new Item(ItemType.AMMO, 1)));
        TestUtils.checkEquals("spaceFor ammo when full = 0", 0, inv.spaceFor(ItemType.AMMO));

        inv.add(new Item(ItemType.GUN, 1));
        TestUtils.check("second gun rejected (max 1)", !inv.add(new Item(ItemType.GUN, 1)));
    }

    private static void useConsumables() {
        Inventory inv = new Inventory();
        inv.add(new Item(ItemType.MEDKIT, 1));
        TestUtils.check("use medkit when have 1 -> true", inv.use(ItemType.MEDKIT));
        TestUtils.check("use medkit when have 0 -> false", !inv.use(ItemType.MEDKIT));
        TestUtils.checkEquals("count never goes negative", 0, inv.count(ItemType.MEDKIT));
    }

    private static void weaponsAreNotUsedUp() {
        Inventory inv = new Inventory();
        inv.add(new Item(ItemType.KNIFE, 1));
        TestUtils.check("use(KNIFE) returns false (weapons are not consumed)", !inv.use(ItemType.KNIFE));
        TestUtils.checkEquals("knife still in inventory", 1, inv.count(ItemType.KNIFE));
    }

    private static void removeIsAllOrNothing() {
        Inventory inv = new Inventory();
        inv.add(new Item(ItemType.AMMO, 10));
        TestUtils.check("remove 15 of 10 ammo -> false", !inv.remove(ItemType.AMMO, 15));
        TestUtils.checkEquals("failed remove takes nothing", 10, inv.count(ItemType.AMMO));
        TestUtils.check("remove 10 of 10 ammo -> true", inv.remove(ItemType.AMMO, 10));
        TestUtils.check("type with 0 left disappears from getItems", inv.getItems().isEmpty());
        TestUtils.check("remove amount 0 throws", throwsIae(() -> inv.remove(ItemType.AMMO, 0)));
    }

    private static void getItemsIsOrderedAndReadOnly() {
        Inventory inv = new Inventory();
        inv.add(new Item(ItemType.SERUM, 1));  // thêm theo thứ tự lộn xộn
        inv.add(new Item(ItemType.AMMO, 8));
        inv.add(new Item(ItemType.GUN, 1));
        TestUtils.checkEquals("getItems follows enum order (GUN, AMMO, SERUM)",
                List.of(new Item(ItemType.GUN, 1), new Item(ItemType.AMMO, 8), new Item(ItemType.SERUM, 1)),
                inv.getItems());

        boolean readOnly;
        try {
            inv.getItems().clear();
            readOnly = false;
        } catch (UnsupportedOperationException e) {
            readOnly = true;
        }
        TestUtils.check("getItems list cannot be modified", readOnly);
        TestUtils.checkEquals("inventory unchanged after trying to modify the list", 3, inv.getItems().size());
    }

    private static void starterKit() {
        Inventory kit = Inventory.starterKit();
        TestUtils.checkEquals("starter kit = GUN, KNIFE, 12 AMMO, 1 MEDKIT",
                List.of(new Item(ItemType.GUN, 1), new Item(ItemType.KNIFE, 1),
                        new Item(ItemType.AMMO, 12), new Item(ItemType.MEDKIT, 1)),
                kit.getItems());
    }

    // Use case: lấy số đồ cho trận đánh → sau trận trừ phần đã dùng theo CombatResult
    private static void applyCombatResultUseCase() {
        Inventory inv = Inventory.starterKit();
        inv.add(new Item(ItemType.BOMB, 2));

        // CombatResult(victory, hpLeft, ammoUsed, bombsUsed, medkitsUsed, serumsUsed)
        CombatResult result = new CombatResult(true, 70, 5, 1, 1, 0);
        boolean ok = inv.remove(ItemType.AMMO, result.getAmmoUsed())
                && inv.remove(ItemType.BOMB, result.getBombsUsed())
                && inv.remove(ItemType.MEDKIT, result.getMedkitsUsed());

        TestUtils.check("apply CombatResult: all removals succeed", ok);
        TestUtils.check("apply CombatResult: 7 ammo, 1 bomb, 0 medkit left",
                inv.count(ItemType.AMMO) == 7 && inv.count(ItemType.BOMB) == 1 && inv.count(ItemType.MEDKIT) == 0);
    }

    private static boolean throwsIae(Runnable action) {
        try {
            action.run();
            return false;
        } catch (IllegalArgumentException e) {
            return true;
        }
    }
}
