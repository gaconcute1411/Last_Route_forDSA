package model;

/**
 * Người chơi: đang đứng ở đâu và còn bao nhiêu máu.
 *
 * <p>Chỉ {@code GameEngine} được gọi các hàm thay đổi ({@link #moveTo}, {@link #setHp}, {@link #heal});
 * UI chỉ đọc.
 */
public class Player {

    public static final int MAX_HP = 100;

    private String location;
    private int hp;

    /**
     * @param location địa điểm xuất phát
     * @throws IllegalArgumentException nếu location null
     */
    public Player(String location) {
        moveTo(location);
        this.hp = MAX_HP;
    }

    public String getLocation() {
        return location;
    }

    public int getHp() {
        return hp;
    }

    public boolean isAlive() {
        return hp > 0;
    }

    /** Đặt vị trí mới. GameEngine kiểm tra road trước khi gọi. */
    public void moveTo(String newLocation) {
        if (newLocation == null) {
            throw new IllegalArgumentException("location không được null");
        }
        this.location = newLocation;
    }

    /** Đặt máu, tự giới hạn trong 0..MAX_HP (ví dụ lấy máu còn lại sau combat). */
    public void setHp(int newHp) {
        hp = Math.max(0, Math.min(MAX_HP, newHp));
    }

    /** Hồi máu, không vượt MAX_HP. */
    public void heal(int amount) {
        setHp(hp + amount);
    }

    @Override
    public String toString() {
        return "Player{" + location + ", hp=" + hp + "}";
    }
}
