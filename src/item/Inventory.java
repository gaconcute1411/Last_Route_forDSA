package item;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Balo của người chơi.
 *
 * <p>Lưu bằng {@code EnumMap<ItemType, Integer>} (loại → số lượng). EnumMap bên trong là
 * một mảng đánh chỉ số theo enum, nên thêm/dùng/đếm đều O(1) và luôn duyệt theo thứ tự enum.
 * (Nếu lưu {@code List<Item>} thì mỗi lần đếm phải duyệt cả list: O(n).)
 *
 * <p>Số lượng mỗi loại luôn nằm trong khoảng 0..{@link ItemType#getMaxStack()}.
 */
public class Inventory {

    private final Map<ItemType, Integer> counts = new EnumMap<>(ItemType.class);

    /** Đồ khởi đầu gợi ý: 1 súng, 1 dao, 12 đạn, 1 medkit. GameEngine quyết định có dùng hay không. */
    public static Inventory starterKit() {
        Inventory inventory = new Inventory();
        inventory.add(new Item(ItemType.GUN, 1));
        inventory.add(new Item(ItemType.KNIFE, 1));
        inventory.add(new Item(ItemType.AMMO, 12));
        inventory.add(new Item(ItemType.MEDKIT, 1));
        return inventory;
    }

    /**
     * Cất đồ vào balo. Nếu không đủ chỗ thì nhét được bao nhiêu nhét bấy nhiêu, phần thừa bỏ lại.
     * O(1).
     *
     * @return true nếu thêm được ít nhất 1; false nếu loại đó đã đầy
     */
    public boolean add(Item item) {
        if (item == null) {
            throw new IllegalArgumentException("item không được null");
        }
        ItemType type = item.getType();
        int space = spaceFor(type);
        if (space == 0) {
            return false;
        }
        int added = Math.min(space, item.getQuantity());
        counts.put(type, count(type) + added);
        return true;
    }

    /**
     * Dùng 1 món đồ tiêu hao (đạn, bom, medkit, serum). Vũ khí không bị dùng hết nên luôn trả false.
     * O(1).
     *
     * @return true nếu đã dùng; false nếu hết đồ hoặc là vũ khí
     */
    public boolean use(ItemType type) {
        requireType(type);
        if (type.isWeapon()) {
            return false;
        }
        return remove(type, 1);
    }

    /**
     * Bỏ {@code amount} món khỏi balo, ví dụ trừ số đạn đã bắn sau combat.
     * Không đủ thì không trừ gì cả (tất cả hoặc không). O(1).
     *
     * @return true nếu đã trừ; false nếu không đủ
     * @throws IllegalArgumentException nếu amount &lt;= 0
     */
    public boolean remove(ItemType type, int amount) {
        requireType(type);
        if (amount <= 0) {
            throw new IllegalArgumentException("amount phải > 0, nhận được " + amount);
        }
        int current = count(type);
        if (current < amount) {
            return false;
        }
        if (current == amount) {
            counts.remove(type); // không giữ loại có số lượng 0
        } else {
            counts.put(type, current - amount);
        }
        return true;
    }

    /** Số lượng hiện có của một loại, 0 nếu không có. O(1). */
    public int count(ItemType type) {
        requireType(type);
        Integer value = counts.get(type);
        return value == null ? 0 : value;
    }

    /** Còn chứa thêm được bao nhiêu món loại này. O(1). */
    public int spaceFor(ItemType type) {
        return type.getMaxStack() - count(type);
    }

    /**
     * Danh sách đồ đang có, theo thứ tự enum, không gồm loại có số lượng 0.
     * Trả bản sao chỉ đọc: sửa list này không ảnh hưởng balo. O(k), k = số loại.
     */
    public List<Item> getItems() {
        List<Item> items = new ArrayList<>();
        for (Map.Entry<ItemType, Integer> entry : counts.entrySet()) {
            items.add(new Item(entry.getKey(), entry.getValue()));
        }
        return Collections.unmodifiableList(items);
    }

    private static void requireType(ItemType type) {
        if (type == null) {
            throw new IllegalArgumentException("type không được null");
        }
    }

    @Override
    public String toString() {
        return "Inventory" + getItems();
    }
}
