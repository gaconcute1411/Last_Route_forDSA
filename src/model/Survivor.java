package model;

/**
 * Người sống sót duy nhất của mission. Trước khi được cứu thì đứng yên ở nơi trú ẩn;
 * sau khi được cứu thì đi theo người chơi.
 *
 * <p>Chỉ {@code GameEngine} được gọi các hàm thay đổi; UI chỉ đọc.
 */
public class Survivor {

    public static final int MAX_HP = 100;

    private final String name;
    private String location;
    private int hp;
    private boolean rescued;

    /**
     * @param name     tên hiển thị
     * @param location nơi đang trú ẩn
     * @throws IllegalArgumentException nếu tham số null
     */
    public Survivor(String name, String location) {
        if (name == null || location == null) {
            throw new IllegalArgumentException("name và location không được null");
        }
        this.name = name;
        this.location = location;
        this.hp = MAX_HP;
        this.rescued = false;
    }

    public String getName() {
        return name;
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

    public boolean isRescued() {
        return rescued;
    }

    /** Đánh dấu đã được cứu; từ giờ đi theo người chơi. */
    public void markRescued() {
        rescued = true;
    }

    /** Đi theo người chơi tới địa điểm mới. */
    public void followTo(String newLocation) {
        if (newLocation == null) {
            throw new IllegalArgumentException("location không được null");
        }
        location = newLocation;
    }

    /** Mất máu, không xuống dưới 0. Số âm bị bỏ qua. */
    public void takeDamage(int amount) {
        if (amount > 0) {
            hp = Math.max(0, hp - amount);
        }
    }

    @Override
    public String toString() {
        return "Survivor{" + name + " at " + location + ", hp=" + hp + ", rescued=" + rescued + "}";
    }
}
