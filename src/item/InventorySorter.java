package item;

import java.util.ArrayList;
import java.util.List;

/**
 * Sắp xếp danh sách đồ bằng Insertion Sort (sắp xếp chèn) tự viết.
 *
 * <p>Chọn Insertion Sort vì balo rất ngắn (tối đa 6 loại), thuật toán đơn giản và ỔN ĐỊNH:
 * hai món bằng nhau giữ nguyên thứ tự ban đầu.
 */
public final class InventorySorter {

    private InventorySorter() {
        // class tiện ích, không tạo đối tượng
    }

    /**
     * Trả về danh sách MỚI đã sắp xếp; danh sách đầu vào không bị đổi.
     *
     * <p>Thời gian: O(n²) xấu nhất (ngược thứ tự), O(n) tốt nhất (đã sắp sẵn). Bộ nhớ: O(n) cho bản sao.
     *
     * @throws IllegalArgumentException nếu {@code items} hoặc {@code order} là null
     */
    public static List<Item> sort(List<Item> items, SortOrder order) {
        if (items == null || order == null) {
            throw new IllegalArgumentException("items và order không được null");
        }
        List<Item> sorted = new ArrayList<>(items);
        // Bất biến: trước mỗi vòng, đoạn [0 .. i-1] đã được sắp xếp
        for (int i = 1; i < sorted.size(); i++) {
            Item current = sorted.get(i);
            int position = i;
            // Dời các món phải đứng sau current sang phải 1 ô để lấy chỗ trống
            while (position > 0 && goesBefore(current, sorted.get(position - 1), order)) {
                sorted.set(position, sorted.get(position - 1));
                position--;
            }
            sorted.set(position, current);
        }
        return sorted;
    }

    /**
     * {@code a} có phải đứng TRƯỚC {@code b} không. Bằng nhau trả false,
     * nhờ vậy không dời các món bằng nhau và thuật toán ổn định.
     */
    private static boolean goesBefore(Item a, Item b, SortOrder order) {
        if (order == SortOrder.BY_QUANTITY) {
            return a.getQuantity() > b.getQuantity();
        }
        return a.getType().ordinal() < b.getType().ordinal();
    }
}
