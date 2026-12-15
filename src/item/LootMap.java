package item;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Đồ đang nằm ở các địa điểm trong một lượt chơi. Mỗi địa điểm chỉ nhặt được MỘT lần.
 *
 * <p>Tạo bởi {@link ItemSpawner#spawn(long)}. GameEngine quyết định lúc nào người chơi được nhặt;
 * LootMap chỉ đảm bảo nhặt lại cùng chỗ thì không được gì. Mọi thao tác O(1).
 */
public class LootMap {

    private final Map<String, List<Item>> lootByLocation = new HashMap<>();
    private final Set<String> collected = new HashSet<>();

    /** @param loot địa điểm → danh sách đồ (được sao chép, sửa map gốc sau đó không ảnh hưởng) */
    public LootMap(Map<String, List<Item>> loot) {
        for (Map.Entry<String, List<Item>> entry : loot.entrySet()) {
            lootByLocation.put(entry.getKey(), List.copyOf(entry.getValue()));
        }
    }

    /** Xem đồ tại địa điểm mà không lấy (để UI hiển thị). Rỗng nếu không có hoặc đã nhặt. */
    public List<Item> peek(String location) {
        if (location == null || collected.contains(location)) {
            return List.of();
        }
        return lootByLocation.getOrDefault(location, List.of());
    }

    /** Lấy hết đồ tại địa điểm. Lần gọi sau cho cùng địa điểm trả danh sách rỗng. */
    public List<Item> collect(String location) {
        List<Item> loot = peek(location);
        if (!loot.isEmpty()) {
            collected.add(location);
        }
        return loot;
    }

    /** Địa điểm này đã bị nhặt chưa. */
    public boolean isCollected(String location) {
        return collected.contains(location);
    }

    /** Các địa điểm có đồ lúc bắt đầu lượt chơi. */
    public Set<String> getLocations() {
        return Set.copyOf(lootByLocation.keySet());
    }
}
