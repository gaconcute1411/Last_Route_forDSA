import item.Inventory;
import item.Item;
import item.ItemSpawner;
import item.ItemType;
import item.LootMap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Test cho L-03: ItemSpawner (sinh đồ theo seed) + LootMap (mỗi chỗ nhặt một lần). */
public final class ItemSpawnerTest {

    private ItemSpawnerTest() {
    }

    public static void run() {
        System.out.println("ItemSpawnerTest");
        sameSeedSameLoot();
        differentSeedDifferentLoot();
        onlyConfiguredLocationsHaveLoot();
        storeAlwaysHasAmmo();
        lootRespectsRules();
        weightedPickMatchesWeights();
        collectOnlyOnce();
        peekDoesNotTake();
        unknownLocationAndReadOnly();
        missionPickupUseCase();
    }

    private static void sameSeedSameLoot() {
        TestUtils.checkEquals("same seed -> same loot everywhere",
                snapshot(ItemSpawner.spawn(42L)), snapshot(ItemSpawner.spawn(42L)));
    }

    private static void differentSeedDifferentLoot() {
        TestUtils.check("seed 1 and seed 2 give different loot",
                !snapshot(ItemSpawner.spawn(1L)).equals(snapshot(ItemSpawner.spawn(2L))));
    }

    private static void onlyConfiguredLocationsHaveLoot() {
        LootMap loot = ItemSpawner.spawn(7L);
        TestUtils.checkEquals("loot locations = 6 configured places",
                List.of("Apartment", "Factory", "Harbor", "Hospital", "Police", "Store"),
                ItemSpawner.lootLocations());
        TestUtils.check("School / Stadium have no loot",
                loot.peek("School").isEmpty() && loot.peek("Stadium").isEmpty());
    }

    // Mission demo cần Store luôn có đạn: kiểm tra trên 1.000 seed
    private static void storeAlwaysHasAmmo() {
        boolean ok = true;
        for (long seed = 0; seed < 1000; seed++) {
            if (amount(ItemSpawner.spawn(seed).peek("Store"), ItemType.AMMO) < 10) {
                ok = false;
            }
        }
        TestUtils.check("Store always has >= 10 AMMO (1000 seeds)", ok);
    }

    // Trên 1.000 seed: mọi địa điểm đều có đồ, không loại nào lặp lại trong một chỗ, Police luôn có GUN
    private static void lootRespectsRules() {
        boolean nonEmpty = true;
        boolean merged = true;
        boolean policeGun = true;
        for (long seed = 0; seed < 1000; seed++) {
            LootMap loot = ItemSpawner.spawn(seed);
            for (String location : ItemSpawner.lootLocations()) {
                List<Item> items = loot.peek(location);
                if (items.isEmpty()) {
                    nonEmpty = false;
                }
                List<ItemType> seen = new ArrayList<>();
                for (Item item : items) {
                    if (seen.contains(item.getType())) {
                        merged = false;
                    }
                    seen.add(item.getType());
                }
            }
            if (amount(loot.peek("Police"), ItemType.GUN) != 1) {
                policeGun = false;
            }
        }
        TestUtils.check("every loot location has at least one item (1000 seeds)", nonEmpty);
        TestUtils.check("same type is merged into one Item per location", merged);
        TestUtils.check("Police always has exactly 1 GUN", policeGun);
    }

    // Oracle thống kê: 10.000 lần quay, tần suất mỗi loại lệch không quá 2% so với trọng số.
    // Seed cố định → kết quả xác định, không bị fail ngẫu nhiên.
    private static void weightedPickMatchesWeights() {
        ItemType[] types = {ItemType.AMMO, ItemType.MEDKIT, ItemType.BOMB, ItemType.SERUM};
        int[] weights = {40, 30, 15, 15};
        int trials = 10_000;
        Map<ItemType, Integer> hits = new HashMap<>();
        Random rng = new Random(2026L);
        for (int i = 0; i < trials; i++) {
            ItemType picked = ItemSpawner.pickWeighted(types, weights, rng);
            hits.put(picked, hits.getOrDefault(picked, 0) + 1);
        }
        boolean ok = true;
        StringBuilder detail = new StringBuilder();
        for (int i = 0; i < types.length; i++) {
            double percent = 100.0 * hits.getOrDefault(types[i], 0) / trials;
            detail.append(types[i]).append('=').append(String.format("%.1f", percent)).append("% ");
            if (Math.abs(percent - weights[i]) > 2.0) {
                ok = false;
            }
        }
        TestUtils.check("weighted pick frequencies within 2% of 40/30/15/15 (" + detail.toString().trim() + ")", ok);
    }

    private static void collectOnlyOnce() {
        LootMap loot = ItemSpawner.spawn(5L);
        List<Item> first = loot.collect("Store");
        TestUtils.check("first collect at Store returns items", !first.isEmpty());
        TestUtils.check("Store marked as collected", loot.isCollected("Store"));
        TestUtils.check("second collect at Store returns nothing", loot.collect("Store").isEmpty());
        TestUtils.check("collecting Store does not touch Police", !loot.peek("Police").isEmpty());
    }

    private static void peekDoesNotTake() {
        LootMap loot = ItemSpawner.spawn(5L);
        List<Item> seen = loot.peek("Hospital");
        TestUtils.checkEquals("peek twice shows the same items", seen, loot.peek("Hospital"));
        TestUtils.check("peek does not mark as collected", !loot.isCollected("Hospital"));
        TestUtils.checkEquals("collect after peek gets the peeked items", seen, loot.collect("Hospital"));
    }

    private static void unknownLocationAndReadOnly() {
        LootMap loot = ItemSpawner.spawn(5L);
        TestUtils.check("unknown / null location -> empty, not collected",
                loot.collect("Mars").isEmpty() && loot.collect(null).isEmpty() && !loot.isCollected("Mars"));

        boolean readOnly;
        try {
            loot.peek("Store").clear();
            readOnly = false;
        } catch (UnsupportedOperationException e) {
            readOnly = true;
        }
        TestUtils.check("loot list cannot be modified from outside", readOnly);

        Map<String, List<Item>> source = new HashMap<>();
        List<Item> mutable = new ArrayList<>(List.of(new Item(ItemType.BOMB, 1)));
        source.put("Depot", mutable);
        LootMap copy = new LootMap(source);
        mutable.add(new Item(ItemType.SERUM, 1));
        TestUtils.checkEquals("LootMap copies its input", 1, copy.peek("Depot").size());
    }

    // Use case: spawn → đến Store nhặt → cất balo → quay lại Store không được gì
    private static void missionPickupUseCase() {
        LootMap loot = ItemSpawner.spawn(2026L);
        Inventory inv = Inventory.starterKit();
        int ammoBefore = inv.count(ItemType.AMMO);
        int storeAmmo = amount(loot.peek("Store"), ItemType.AMMO);

        for (Item item : loot.collect("Store")) {
            inv.add(item);
        }
        TestUtils.checkEquals("pickup at Store adds its ammo to the backpack",
                Math.min(60, ammoBefore + storeAmmo), inv.count(ItemType.AMMO));

        int ammoAfterFirst = inv.count(ItemType.AMMO);
        for (Item item : loot.collect("Store")) {
            inv.add(item);
        }
        TestUtils.checkEquals("second visit to Store adds nothing", ammoAfterFirst, inv.count(ItemType.AMMO));
    }

    // ---------- Helpers ----------

    private static Map<String, List<Item>> snapshot(LootMap loot) {
        Map<String, List<Item>> out = new HashMap<>();
        for (String location : ItemSpawner.lootLocations()) {
            out.put(location, loot.peek(location));
        }
        return out;
    }

    private static int amount(List<Item> items, ItemType type) {
        int total = 0;
        for (Item item : items) {
            if (item.getType() == type) {
                total += item.getQuantity();
            }
        }
        return total;
    }
}
