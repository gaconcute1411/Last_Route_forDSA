package item;

/** Cách sắp xếp đồ trong balo. */
public enum SortOrder {
    /** Theo loại, đúng thứ tự khai báo trong {@link ItemType} (GUN, KNIFE, AMMO, ...). */
    BY_TYPE,
    /** Theo số lượng, nhiều nhất đứng đầu. */
    BY_QUANTITY
}
