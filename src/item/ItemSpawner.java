package item;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

/**
 * Sinh vật phẩm cho các địa điểm khi bắt đầu lượt chơi.
 *
 * <p>Dùng {@code Random(seed)}: cùng seed → cùng cách bố trí đồ, nên test lặp lại được.
 * Class không giữ trạng thái; trạng thái "đã nhặt" nằm trong {@link LootMap}.
 *
 * <p>Mỗi địa điểm có một bảng đồ rơi: vài món LUÔN có + một số lần quay ngẫu nhiên theo trọng số.
 */
public final class ItemSpawner {

    /** Bảng đồ rơi của một địa điểm. */
    private static class LootProfile {
        final List<Item> guaranteed;
        final ItemType[] types;
        final int[] weights;   // cùng chỉ số với types, tổng = 100 (đơn vị %)
        final int rolls;       // số lần quay ngẫu nhiên

        LootProfile(List<Item> guaranteed, ItemType[] types, int[] weights, int rolls) {
            this.guaranteed = guaranteed;
            this.types = types;
            this.weights = weights;
            this.rolls = rolls;
        }
    }

    // TreeMap: duyệt địa điểm theo thứ tự tên cố định. Nếu duyệt theo HashMap,
    // thứ tự gọi rng có thể khác nhau → cùng seed nhưng khác kết quả.
    private static final Map<String, LootProfile> PROFILES = new TreeMap<>();

    static {
        ItemType[] common = {ItemType.AMMO, ItemType.MEDKIT, ItemType.KNIFE};
        int[] commonWeights = {50, 30, 20};

        PROFILES.put("Store", new LootProfile(
                List.of(new Item(ItemType.AMMO, 10)),
                new ItemType[]{ItemType.AMMO, ItemType.MEDKIT, ItemType.BOMB, ItemType.SERUM},
                new int[]{40, 30, 15, 15}, 2));
        PROFILES.put("Police", new LootProfile(
                List.of(new Item(ItemType.GUN, 1)),
                new ItemType[]{ItemType.AMMO, ItemType.BOMB, ItemType.MEDKIT},
                new int[]{60, 30, 10}, 2));
        PROFILES.put("Hospital", new LootProfile(
                List.of(new Item(ItemType.MEDKIT, 1)),
                new ItemType[]{ItemType.MEDKIT, ItemType.SERUM, ItemType.AMMO},
                new int[]{50, 40, 10}, 1));
        PROFILES.put("Apartment", new LootProfile(List.of(), common, commonWeights, 1));
        PROFILES.put("Factory", new LootProfile(List.of(), common, commonWeights, 1));
        PROFILES.put("Harbor", new LootProfile(List.of(), common, commonWeights, 1));
    }

    /** Số đạn một lần quay trúng AMMO: từ MIN đến MAX. Các loại khác mỗi lần 1 món. */
    private static final int AMMO_MIN = 5;
    private static final int AMMO_MAX = 12;

    private ItemSpawner() {
        // class tiện ích, không tạo đối tượng
    }

    /**
     * Sinh đồ cho mọi địa điểm có bảng đồ rơi. Cùng seed luôn cho cùng kết quả.
     * O(P * R * k): P địa điểm, R lần quay, k loại trong bảng (đều rất nhỏ).
     */
    public static LootMap spawn(long seed) {
        Random rng = new Random(seed);
        Map<String, List<Item>> loot = new TreeMap<>();
        for (Map.Entry<String, LootProfile> entry : PROFILES.entrySet()) {
            loot.put(entry.getKey(), rollLocation(entry.getValue(), rng));
        }
        return new LootMap(loot);
    }

    /** Tên các địa điểm có đồ (theo thứ tự chữ cái). */
    public static List<String> lootLocations() {
        return List.copyOf(PROFILES.keySet());
    }

    /**
     * Chọn ngẫu nhiên một loại theo trọng số, bằng tổng cộng dồn.
     *
     * <p>Ví dụ trọng số {40, 30, 15, 15}: quay r trong [0, 100).
     * r &lt; 40 → loại 0; 40 ≤ r &lt; 70 → loại 1; 70 ≤ r &lt; 85 → loại 2; còn lại → loại 3.
     * O(k), k = số loại.
     */
    public static ItemType pickWeighted(ItemType[] types, int[] weights, Random rng) {
        int total = 0;
        for (int weight : weights) {
            total += weight;
        }
        int r = rng.nextInt(total);
        int cumulative = 0;
        for (int i = 0; i < types.length; i++) {
            cumulative += weights[i];
            if (r < cumulative) {
                return types[i];
            }
        }
        throw new IllegalStateException("Không thể xảy ra nếu weights đều > 0");
    }

    // Đồ luôn có + các lần quay, gộp cùng loại lại (ví dụ AMMO 10 + AMMO 7 → AMMO 17).
    private static List<Item> rollLocation(LootProfile profile, Random rng) {
        Map<ItemType, Integer> totals = new EnumMap<>(ItemType.class);
        for (Item item : profile.guaranteed) {
            addTo(totals, item.getType(), item.getQuantity());
        }
        for (int i = 0; i < profile.rolls; i++) {
            ItemType type = pickWeighted(profile.types, profile.weights, rng);
            int quantity = (type == ItemType.AMMO) ? AMMO_MIN + rng.nextInt(AMMO_MAX - AMMO_MIN + 1) : 1;
            addTo(totals, type, quantity);
        }

        List<Item> items = new ArrayList<>();
        for (Map.Entry<ItemType, Integer> entry : totals.entrySet()) {
            items.add(new Item(entry.getKey(), entry.getValue()));
        }
        return items;
    }

    private static void addTo(Map<ItemType, Integer> totals, ItemType type, int quantity) {
        Integer current = totals.get(type);
        totals.put(type, current == null ? quantity : current + quantity);
    }
}
