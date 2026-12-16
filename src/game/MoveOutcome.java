package game;

/** Kết quả của {@link GameEngine#move}. */
public enum MoveOutcome {
    /** Đã tới node mới (road không có zombie). */
    MOVED,
    /** Road có zombie: đã mở trận combat, player CHƯA tới node mới. */
    COMBAT_STARTED,
    /** Không có road nối thẳng từ vị trí hiện tại tới node đó. */
    NOT_ADJACENT,
    /** Road bị BLOCKED, không đi được. */
    BLOCKED,
    /** Không được di chuyển lúc này (đang combat hoặc mission đã kết thúc). */
    NOT_ALLOWED
}
