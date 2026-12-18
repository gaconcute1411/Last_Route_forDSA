package game;

import model.RoadStatus;

import java.util.List;

/**
 * Luật và dữ liệu cố định của MỘT màn chơi (D-08). Bất biến (immutable).
 *
 * <p>Không chứa Graph: bản đồ được tạo mới mỗi ván bằng {@link LevelCatalog#newGraph(int)},
 * để một ván làm sập road không ảnh hưởng ván sau.
 */
public final class LevelDefinition {

    /** Giá trị cho "không giới hạn" (xăng, hạn chờ của survivor). */
    public static final int UNLIMITED = 0;
    /** Máu còn ít nhất bao nhiêu khi thắng thì được thêm 1 sao. */
    public static final int HP_FOR_STAR = 50;

    /** Một survivor của màn: tên, nơi trú ẩn, hạn chót phải được đón (lượt), {@link #UNLIMITED} nếu không có hạn. */
    public static final class SurvivorSpec {
        private final String name;
        private final String location;
        private final int deadlineTurn;

        public SurvivorSpec(String name, String location, int deadlineTurn) {
            this.name = name;
            this.location = location;
            this.deadlineTurn = deadlineTurn;
        }

        public String getName() {
            return name;
        }

        public String getLocation() {
            return location;
        }

        public int getDeadlineTurn() {
            return deadlineTurn;
        }
    }

    /** Road đổi trạng thái ngay sau khi người chơi đi xong lượt {@code turn}. */
    public static final class RoadEvent {
        private final int turn;
        private final String from;
        private final String to;
        private final RoadStatus status;

        public RoadEvent(int turn, String from, String to, RoadStatus status) {
            this.turn = turn;
            this.from = from;
            this.to = to;
            this.status = status;
        }

        public int getTurn() {
            return turn;
        }

        public String getFrom() {
            return from;
        }

        public String getTo() {
            return to;
        }

        public RoadStatus getStatus() {
            return status;
        }
    }

    private final int number;
    private final String title;
    private final String dsaIdea;
    private final LevelAlgorithm algorithm;
    private final String start;
    private final String safeZone;
    private final List<SurvivorSpec> survivors;
    private final int vehicleCapacity;
    private final int fuel;
    private final List<RoadEvent> roadEvents;
    private final boolean ambushAfterRescue;
    private final List<String> lootLocations;
    private final int parTurns;

    /**
     * @param number            số thứ tự màn (1..5)
     * @param title             tên màn hiển thị
     * @param dsaIdea           một đoạn ngắn giới thiệu ý DSA của màn (hiện ở thẻ đầu màn)
     * @param algorithm         thuật toán bảng mô phỏng chiếu
     * @param start             nơi xuất phát
     * @param safeZone          đích, nơi thả survivor
     * @param survivors         survivor của màn (có thể rỗng)
     * @param vehicleCapacity   số survivor xe chở được cùng lúc (>= 1)
     * @param fuel              số road đi được, {@link #UNLIMITED} nếu không giới hạn
     * @param roadEvents        road đổi trạng thái theo lượt
     * @param ambushAfterRescue true nếu cứu người xong thì bị phục kích ({@link RescueMission#applyAmbush})
     * @param lootLocations     các địa điểm có đồ rơi
     * @param parTurns          số lượt chuẩn để được sao "nhanh"
     */
    public LevelDefinition(int number, String title, String dsaIdea, LevelAlgorithm algorithm,
                           String start, String safeZone, List<SurvivorSpec> survivors,
                           int vehicleCapacity, int fuel, List<RoadEvent> roadEvents,
                           boolean ambushAfterRescue, List<String> lootLocations, int parTurns) {
        if (title == null || dsaIdea == null || algorithm == null || start == null || safeZone == null
                || survivors == null || roadEvents == null || lootLocations == null) {
            throw new IllegalArgumentException("Thông tin màn không được null");
        }
        if (vehicleCapacity < 1 || fuel < 0 || parTurns < 1) {
            throw new IllegalArgumentException("vehicleCapacity, parTurns phải >= 1 và fuel >= 0");
        }
        this.number = number;
        this.title = title;
        this.dsaIdea = dsaIdea;
        this.algorithm = algorithm;
        this.start = start;
        this.safeZone = safeZone;
        this.survivors = List.copyOf(survivors);
        this.vehicleCapacity = vehicleCapacity;
        this.fuel = fuel;
        this.roadEvents = List.copyOf(roadEvents);
        this.ambushAfterRescue = ambushAfterRescue;
        this.lootLocations = List.copyOf(lootLocations);
        this.parTurns = parTurns;
    }

    public int getNumber() {
        return number;
    }

    public String getTitle() {
        return title;
    }

    public String getDsaIdea() {
        return dsaIdea;
    }

    public LevelAlgorithm getAlgorithm() {
        return algorithm;
    }

    public String getStart() {
        return start;
    }

    public String getSafeZone() {
        return safeZone;
    }

    public List<SurvivorSpec> getSurvivors() {
        return survivors;
    }

    public int getVehicleCapacity() {
        return vehicleCapacity;
    }

    /** Số road đi được trong cả màn, {@link #UNLIMITED} (0) nếu không giới hạn. */
    public int getFuel() {
        return fuel;
    }

    public List<RoadEvent> getRoadEvents() {
        return roadEvents;
    }

    public boolean isAmbushAfterRescue() {
        return ambushAfterRescue;
    }

    public List<String> getLootLocations() {
        return lootLocations;
    }

    public int getParTurns() {
        return parTurns;
    }

    /**
     * Số sao khi thắng: 1 sao vì thắng, +1 nếu máu còn từ {@link #HP_FOR_STAR} trở lên,
     * +1 nếu số lượt không quá {@link #getParTurns()}.
     *
     * @return 1..3
     */
    public int starsFor(int remainingHp, int turnsUsed) {
        int stars = 1;
        if (remainingHp >= HP_FOR_STAR) {
            stars++;
        }
        if (turnsUsed <= parTurns) {
            stars++;
        }
        return stars;
    }
}
