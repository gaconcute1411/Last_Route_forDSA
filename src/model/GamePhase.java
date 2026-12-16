package model;

/**
 * Giai đoạn của mission.
 *
 * <pre>
 * PREPARING --rescue()--> ESCORTING --tới Stadium--> WON
 *     |  ^                   |  ^
 *     v  | thắng combat      v  | thắng combat
 *    COMBAT  ---------------COMBAT ---thua---> LOST
 * </pre>
 */
public enum GamePhase {
    /** Chưa cứu survivor: đi tìm đồ và tới School. */
    PREPARING,
    /** Đã cứu survivor: hộ tống về Safe Zone. */
    ESCORTING,
    /** Đang đánh zombie trên một road; chưa tới node đích. */
    COMBAT,
    /** Thắng: player và survivor còn sống, cùng tới Safe Zone. */
    WON,
    /** Thua: player hoặc survivor chết. */
    LOST;

    /** {@code true} nếu mission đã kết thúc (WON hoặc LOST). */
    public boolean isOver() {
        return this == WON || this == LOST;
    }
}
