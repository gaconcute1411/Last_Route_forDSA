package item;

/**
 * Một món đồ: loại + số lượng. Chỉ đọc (immutable): tạo xong không sửa được,
 * nên có thể đưa cho UI mà không sợ bị thay đổi.
 */
public final class Item {

    private final ItemType type;
    private final int quantity;

    /**
     * @throws IllegalArgumentException nếu type null hoặc quantity &lt;= 0
     */
    public Item(ItemType type, int quantity) {
        if (type == null) {
            throw new IllegalArgumentException("type không được null");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity phải > 0, nhận được " + quantity);
        }
        this.type = type;
        this.quantity = quantity;
    }

    public ItemType getType() {
        return type;
    }

    public int getQuantity() {
        return quantity;
    }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof Item)) {
            return false;
        }
        Item that = (Item) other;
        return type == that.type && quantity == that.quantity;
    }

    @Override
    public int hashCode() {
        return type.hashCode() * 31 + quantity;
    }

    @Override
    public String toString() {
        return type + " x" + quantity;
    }
}
