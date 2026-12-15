package item;

/**
 * Các loại vật phẩm và số lượng tối đa mỗi loại trong balo.
 *
 * <p>Vũ khí (GUN, KNIFE) không bị tiêu hao khi dùng. Các loại còn lại là đồ tiêu hao,
 * tương ứng các field trong {@code combat.EncounterRequest}.
 * Vehicle không phải item (theo contract).
 */
public enum ItemType {
    GUN(1, true),
    KNIFE(1, true),
    AMMO(60, false),
    BOMB(3, false),
    MEDKIT(3, false),
    SERUM(2, false);

    private final int maxStack;
    private final boolean weapon;

    ItemType(int maxStack, boolean weapon) {
        this.maxStack = maxStack;
        this.weapon = weapon;
    }

    /** Số lượng tối đa của loại này trong balo. */
    public int getMaxStack() {
        return maxStack;
    }

    /** true nếu là vũ khí (không mất đi khi dùng). */
    public boolean isWeapon() {
        return weapon;
    }
}
