package combat;

import model.Zombie;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Bộ máy chiến đấu thuần logic (không phụ thuộc UI). Engine điều phối ba hệ thống độc lập:
 * <ul>
 *   <li>{@link ZombieAI}: chuyển trạng thái, di chuyển, gây sát thương của zombie;</li>
 *   <li>{@link NoiseSystem}: thanh tiếng ồn (tăng khi bắn/ném bom, giảm dần theo thời gian);</li>
 *   <li>{@link WaveManager}: hàng đợi zombie hữu hạn và nhịp thả zombie vào trận.</li>
 * </ul>
 * Engine tự giữ phần hành động của người chơi, hồi chiêu vũ khí, serum và xét thắng/thua.
 *
 * <p>Engine không giữ trạng thái: toàn bộ dữ liệu của trận nằm trong
 * {@link CombatEncounter}, nên một engine có thể phục vụ nhiều trận.
 *
 * <p>Độ khó: constructor mặc định dùng cấu hình NORMAL của cả ba hệ thống
 * ({@code ZombieAI.Config.normal()}, {@code NoiseSystem.Config.normal()},
 * {@code WaveManager.Config.normal()}). Muốn chỉnh NORMAL thì sửa giá trị trong các Config đó;
 * muốn độ khó khác thì dựng ba hệ thống với Config riêng rồi dùng constructor 3 tham số.
 * Muốn dùng hồ sơ theo màn: {@code new CombatEngine(CombatProfile.forLevel(n))}.
 *
 * <p>Quy ước đơn vị: khoảng cách tính theo "mét" game, tốc độ là mét/giây,
 * hồi chiêu của zombie tính bằng giây, còn deltaMs và các bộ đếm nội bộ tính bằng ms.
 */
public class CombatEngine {

    // ---------- Khởi tạo trận ----------
    private static final int DEFAULT_MAX_PLAYER_HP = 100;

    // ---------- Cập nhật theo thời gian ----------
    private static final long MAX_STEP_MS = 250L;

    // ---------- Hành động người chơi ----------
    private static final int SHOOT_DAMAGE = 35;
    private static final double KNIFE_RANGE = 2.5;
    private static final int KNIFE_DAMAGE = 50;
    private static final double BOMB_RADIUS = 8.0;
    private static final int BOMB_MAX_DAMAGE = 150;
    private static final int BOMB_MIN_DAMAGE = 60;
    /** Nhanh hơn WALKER và TANK, chậm hơn RUNNER: lùi không thoát được RUNNER. */
    private static final double MOVE_SPEED = 2.0;
    /** Chỉ tiến tối đa chừng này và chỉ lùi về tới chỗ xuất phát, nên không thể vừa lùi vừa bắn mãi. */
    private static final double MAX_ADVANCE = 8.0;
    /** Không bước xuyên qua zombie. */
    private static final double MIN_ZOMBIE_GAP = 1.0;
    private static final int MEDKIT_HEAL = 40;
    private static final long SERUM_DURATION_MS = 10_000L;
    private static final double SERUM_DAMAGE_MULTIPLIER = 0.5;

    // ---------- Hồi chiêu vũ khí (ms) ----------
    private static final long SHOOT_COOLDOWN_MS = 400L;
    private static final long KNIFE_COOLDOWN_MS = 600L;
    private static final long BOMB_COOLDOWN_MS = 1500L;

    private final ZombieAI zombieAI;
    private final NoiseSystem noiseSystem;
    private final WaveManager waveManager;

    /** Dùng cấu hình NORMAL cho cả ba hệ thống. */
    public CombatEngine() {
        this(new ZombieAI(), new NoiseSystem(), new WaveManager());
    }

    public CombatEngine(ZombieAI zombieAI, NoiseSystem noiseSystem, WaveManager waveManager) {
        this.zombieAI = Objects.requireNonNull(zombieAI, "zombieAI");
        this.noiseSystem = Objects.requireNonNull(noiseSystem, "noiseSystem");
        this.waveManager = Objects.requireNonNull(waveManager, "waveManager");
    }

    /** Dùng Config NORMAL của cả ba hệ thống, riêng ZombieAI và WaveManager theo profile. */
    public CombatEngine(CombatProfile profile) {
        this(new ZombieAI(profile), new NoiseSystem(), new WaveManager(profile));
    }

    /** Profile đang dùng của WaveManager (NORMAL nếu dựng bằng constructor cũ). */
    public CombatProfile getProfile() {
        return waveManager.getProfile();
    }

    /** Trận theo profile hiện tại có boss hay không (chưa có logic sinh boss). */
    public boolean hasBoss() {
        return waveManager.getProfile().hasBoss();
    }

    // =====================================================================
    //  API công khai
    // =====================================================================

    /**
     * Khởi tạo trận đấu: {@link WaveManager} sinh danh sách zombie theo số lượng, cấp độ và seed.
     * Một vài zombie đầu tiên xuất hiện ngay, số còn lại chờ trong hàng đợi.
     *
     * @throws IllegalArgumentException nếu zombieCount hoặc playerHp không dương,
     *                                  hoặc zombieCount vượt giới hạn của WaveManager
     */
    public CombatEncounter startEncounter(EncounterRequest request) {
        Objects.requireNonNull(request, "request");
        if (request.getZombieCount() <= 0) {
            throw new IllegalArgumentException("zombieCount phải > 0");
        }
        if (request.getPlayerHp() <= 0) {
            throw new IllegalArgumentException("playerHp phải > 0");
        }

        CombatEncounter encounter = new CombatEncounter();
        encounter.setStageLevel(request.getStageLevel());
        encounter.setMaxPlayerHp(Math.max(DEFAULT_MAX_PLAYER_HP, request.getPlayerHp()));
        encounter.setPlayerHp(request.getPlayerHp());
        encounter.setAmmoCount(request.getAmmoCount());
        encounter.setBombCount(request.getBombCount());
        encounter.setMedkitCount(request.getMedkitCount());
        encounter.setSerumCount(request.getSerumCount());

        waveManager.prepareWave(encounter, request.getZombieCount(), request.getSeed());
        return encounter;
    }

    /**
     * Cập nhật trận theo thời gian thực. Nếu đang pause hoặc đã kết thúc
     * (hay deltaMs không dương) thì trả về snapshot hiện tại, không thay đổi gì.
     */
    public CombatSnapshot tick(CombatEncounter encounter, long deltaMs) {
        Objects.requireNonNull(encounter, "encounter");
        if (encounter.isFinished() || encounter.isPaused() || deltaMs <= 0) {
            return snapshot(encounter);
        }

        // Chia nhỏ bước để deltaMs lớn không làm zombie "xuyên" qua người chơi.
        long remaining = deltaMs;
        while (remaining > 0 && !encounter.isFinished()) {
            long step = Math.min(remaining, MAX_STEP_MS);
            remaining -= step;
            advance(encounter, step);
            evaluateEnd(encounter);
        }
        return snapshot(encounter);
    }

    /**
     * Xử lý thao tác của người chơi. PAUSE luôn đảo trạng thái tạm dừng;
     * các hành động khác bị bỏ qua khi đang pause hoặc khi trận đã kết thúc.
     * Hành động không đủ điều kiện (hết đạn, không có mục tiêu, vũ khí còn hồi chiêu...)
     * bị bỏ qua và không tốn vật phẩm; hồi chiêu chỉ bắt đầu khi hành động thực sự được thực hiện.
     * Hồi chiêu giảm dần trong {@link #tick}, nên đứng yên khi đang pause.
     */
    public CombatSnapshot applyAction(CombatEncounter encounter, CombatAction action) {
        Objects.requireNonNull(encounter, "encounter");
        Objects.requireNonNull(action, "action");

        if (encounter.isFinished()) {
            return snapshot(encounter);
        }
        if (action == CombatAction.PAUSE) {
            encounter.setPaused(!encounter.isPaused());
            return snapshot(encounter);
        }
        if (encounter.isPaused()) {
            return snapshot(encounter);
        }

        switch (action) {
            case SHOOT:
                doShoot(encounter);
                break;
            case KNIFE:
                doKnife(encounter);
                break;
            case BOMB:
                doBomb(encounter);
                break;
            case HEAL:
                doHeal(encounter);
                break;
            case USE_SERUM:
                doUseSerum(encounter);
                break;
            default:
                break;
        }

        evaluateEnd(encounter);
        return snapshot(encounter);
    }

    /** Giá trị truyền vào {@link #setAim} khi dưới tâm ngắm không có zombie nào. */
    public static final int NO_ZOMBIE = -1;

    /**
     * Chuyển trận sang chế độ tự ngắm: súng chỉ bắn trúng zombie có id này.
     * Trận chưa gọi hàm này lần nào thì súng tự chọn con gần nhất như trước.
     *
     * @param zombieId id zombie dưới tâm ngắm, hoặc {@link #NO_ZOMBIE}
     */
    public void setAim(CombatEncounter encounter, int zombieId) {
        Objects.requireNonNull(encounter, "encounter").setManualAim(true);
        encounter.setAimedZombieId(zombieId);
    }

    /**
     * Zombie sẽ trúng đạn nếu bắn ngay bây giờ. Chỉ đọc, dùng để UI chỉ đúng mục tiêu.
     * O(số zombie trên sân).
     *
     * @return bản sao của zombie, {@code null} nếu không có mục tiêu
     */
    public Zombie findShootTarget(CombatEncounter encounter) {
        return copyOrNull(shootTarget(Objects.requireNonNull(encounter, "encounter")));
    }

    /** Bản sao của zombie còn sống gần nhất (cũng là tâm nổ của bom), {@code null} nếu sân trống. */
    public Zombie findNearestZombie(CombatEncounter encounter) {
        return copyOrNull(nearestAlive(Objects.requireNonNull(encounter, "encounter"), Double.MAX_VALUE));
    }

    /**
     * Zombie sẽ trúng dao nếu chém ngay bây giờ: con dưới tâm ngắm nếu đã vào
     * {@link #getKnifeRange()}, không thì con gần nhất trong tầm đó.
     *
     * @return bản sao của zombie, {@code null} nếu chưa con nào vào tầm dao
     */
    public Zombie findKnifeTarget(CombatEncounter encounter) {
        return copyOrNull(knifeTarget(Objects.requireNonNull(encounter, "encounter")));
    }

    /**
     * Đặt hướng bước của người chơi: 1 tiến, -1 lùi, 0 đứng yên. Việc di chuyển diễn ra trong
     * {@link #tick}, nên đứng yên khi đang pause.
     */
    public void setMoveDirection(CombatEncounter encounter, int direction) {
        Objects.requireNonNull(encounter, "encounter").setMoveDirection(direction);
    }

    /** Số mét tối đa người chơi tiến được so với chỗ xuất phát. */
    public double getMaxAdvance() {
        return MAX_ADVANCE;
    }

    public int getShootDamage() {
        return SHOOT_DAMAGE;
    }

    public int getKnifeDamage() {
        return KNIFE_DAMAGE;
    }

    /** Tầm dao tính bằng mét game. */
    public double getKnifeRange() {
        return KNIFE_RANGE;
    }

    /**
     * Đóng gói kết quả cuối cùng của trận.
     *
     * @throws IllegalStateException nếu trận chưa kết thúc (còn zombie và người chơi còn máu)
     */
    public CombatResult finish(CombatEncounter encounter) {
        Objects.requireNonNull(encounter, "encounter");
        evaluateEnd(encounter);
        if (!encounter.isFinished()) {
            throw new IllegalStateException("Trận đấu chưa kết thúc: " + encounter);
        }
        return new CombatResult(
                encounter.isVictory(),
                encounter.getPlayerHp(),
                encounter.getAmmoUsed(),
                encounter.getBombsUsed(),
                encounter.getMedkitsUsed(),
                encounter.getSerumsUsed());
    }

    // =====================================================================
    //  Cập nhật theo thời gian
    // =====================================================================

    private void advance(CombatEncounter e, long stepMs) {
        if (e.isSerumActive()) {
            e.setSerumRemainingMs(e.getSerumRemainingMs() - stepMs);
        }

        e.setShootCooldownMs(e.getShootCooldownMs() - stepMs);
        e.setKnifeCooldownMs(e.getKnifeCooldownMs() - stepMs);
        e.setBombCooldownMs(e.getBombCooldownMs() - stepMs);

        movePlayer(e, stepMs);
        noiseSystem.update(e, stepMs);
        waveManager.update(e, stepMs, noiseSystem);

        double damageMultiplier = e.isSerumActive() ? SERUM_DAMAGE_MULTIPLIER : 1.0;
        for (Zombie zombie : e.getActiveZombies()) {
            if (e.getPlayerHp() <= 0) {
                break;
            }
            int damage = zombieAI.update(zombie, stepMs, noiseSystem.getLevel(e),
                    e.getStageLevel(), damageMultiplier);
            if (damage > 0) {
                e.setPlayerHp(e.getPlayerHp() - damage);
            }
        }
    }

    /** Người chơi tiến d mét thì mọi zombie trên sân gần lại d mét; lùi thì ngược lại. O(số zombie). */
    private void movePlayer(CombatEncounter e, long stepMs) {
        double step = MOVE_SPEED * stepMs / 1000.0;
        double moved = 0;
        if (e.getMoveDirection() > 0) {
            moved = Math.min(step, MAX_ADVANCE - e.getPlayerAdvance());
            Zombie nearest = nearestAlive(e, Double.MAX_VALUE);
            if (nearest != null) {
                moved = Math.min(moved, nearest.getDistanceToPlayer() - MIN_ZOMBIE_GAP);
            }
            moved = Math.max(0, moved);
        } else if (e.getMoveDirection() < 0) {
            moved = -Math.min(step, e.getPlayerAdvance());
        }
        e.setPlayerAdvance(e.getPlayerAdvance() + moved);
        for (Zombie zombie : e.getActiveZombies()) {
            zombie.setDistanceToPlayer(zombie.getDistanceToPlayer() - moved);
        }
    }

    // =====================================================================
    //  Hành động của người chơi
    // =====================================================================

    private void doShoot(CombatEncounter e) {
        if (e.getShootCooldownMs() > 0 || e.getAmmoCount() <= 0) {
            return;
        }
        Zombie target = shootTarget(e);
        if (target == null) {
            return;
        }
        e.setAmmoCount(e.getAmmoCount() - 1);
        e.setAmmoUsed(e.getAmmoUsed() + 1);
        noiseSystem.onShoot(e);
        e.setShootCooldownMs(SHOOT_COOLDOWN_MS);
        zombieAI.takeDamage(target, SHOOT_DAMAGE);
    }

    private void doKnife(CombatEncounter e) {
        if (e.getKnifeCooldownMs() > 0) {
            return;
        }
        Zombie target = knifeTarget(e);
        if (target == null) {
            return;
        }
        noiseSystem.onKnife(e);
        e.setKnifeCooldownMs(KNIFE_COOLDOWN_MS);
        zombieAI.takeDamage(target, KNIFE_DAMAGE);
    }

    /**
     * Ném bom vào zombie gần nhất. Zombie nào cách tâm nổ không quá BOMB_RADIUS
     * đều chịu sát thương, giảm dần từ BOMB_MAX_DAMAGE ở tâm xuống BOMB_MIN_DAMAGE ở rìa.
     */
    private void doBomb(CombatEncounter e) {
        if (e.getBombCooldownMs() > 0 || e.getBombCount() <= 0) {
            return;
        }
        Zombie center = nearestAlive(e, Double.MAX_VALUE);
        if (center == null) {
            return;
        }
        e.setBombCount(e.getBombCount() - 1);
        e.setBombsUsed(e.getBombsUsed() + 1);
        noiseSystem.onBomb(e);
        e.setBombCooldownMs(BOMB_COOLDOWN_MS);

        double blastPoint = center.getDistanceToPlayer();
        for (Zombie zombie : e.getActiveZombies()) {
            if (zombie.isDead()) {
                continue;
            }
            double offset = Math.abs(zombie.getDistanceToPlayer() - blastPoint);
            if (offset <= BOMB_RADIUS) {
                double ratio = offset / BOMB_RADIUS;
                int damage = (int) Math.round(
                        BOMB_MAX_DAMAGE - (BOMB_MAX_DAMAGE - BOMB_MIN_DAMAGE) * ratio);
                zombieAI.takeDamage(zombie, damage);
            }
        }
    }

    private void doHeal(CombatEncounter e) {
        if (e.getMedkitCount() <= 0 || e.getPlayerHp() >= e.getMaxPlayerHp()) {
            return;
        }
        e.setMedkitCount(e.getMedkitCount() - 1);
        e.setMedkitsUsed(e.getMedkitsUsed() + 1);
        e.setPlayerHp(e.getPlayerHp() + MEDKIT_HEAL);
    }

    /**
     * Serum: trong SERUM_DURATION_MS, sát thương zombie gây ra giảm một nửa.
     * Không dùng chồng khi hiệu lực còn đang chạy (không tốn serum).
     */
    private void doUseSerum(CombatEncounter e) {
        if (e.getSerumCount() <= 0 || e.isSerumActive()) {
            return;
        }
        e.setSerumCount(e.getSerumCount() - 1);
        e.setSerumsUsed(e.getSerumsUsed() + 1);
        e.setSerumRemainingMs(SERUM_DURATION_MS);
    }

    // =====================================================================
    //  Tiện ích nội bộ
    // =====================================================================

    private static Zombie copyOrNull(Zombie zombie) {
        return zombie == null ? null : zombie.copy();
    }

    private Zombie shootTarget(CombatEncounter e) {
        if (!e.isManualAim()) {
            return nearestAlive(e, Double.MAX_VALUE);
        }
        for (Zombie zombie : e.getActiveZombies()) {
            if (!zombie.isDead() && zombie.getId() == e.getAimedZombieId()) {
                return zombie;
            }
        }
        return null;
    }

    private Zombie knifeTarget(CombatEncounter e) {
        Zombie aimed = shootTarget(e);
        if (aimed != null && aimed.getDistanceToPlayer() <= KNIFE_RANGE) {
            return aimed;
        }
        return nearestAlive(e, KNIFE_RANGE);
    }

    private Zombie nearestAlive(CombatEncounter e, double maxDistance) {
        Zombie nearest = null;
        for (Zombie zombie : e.getActiveZombies()) {
            if (zombie.isDead() || zombie.getDistanceToPlayer() > maxDistance) {
                continue;
            }
            if (nearest == null
                    || zombie.getDistanceToPlayer() < nearest.getDistanceToPlayer()) {
                nearest = zombie;
            }
        }
        return nearest;
    }

    /** Dọn zombie đã chết và xác định thắng/thua. Người chơi chết được ưu tiên xét trước. */
    private void evaluateEnd(CombatEncounter e) {
        e.getActiveZombies().removeIf(zombie -> {
            if (zombie.isDead()) {
                zombie.setState(Zombie.State.DEAD);
                return true;
            }
            return false;
        });

        if (e.isFinished()) {
            return;
        }
        if (e.getPlayerHp() <= 0) {
            e.setFinished(true);
            e.setVictory(false);
        } else if (e.getRemainingTotalZombies() == 0) {
            e.setFinished(true);
            e.setVictory(true);
        }
    }

    private CombatSnapshot snapshot(CombatEncounter e) {
        return new CombatSnapshot(
                e.getPlayerHp(),
                e.getActiveZombies(),
                previewUpcoming(e),
                e.getRemainingTotalZombies(),
                noiseSystem.getLevel(e),
                e.getAmmoCount(),
                e.isPaused(),
                e.isFinished(),
                e.isVictory());
    }

    /**
     * Xem trước tối đa UPCOMING_PREVIEW_LIMIT zombie đầu hàng đợi theo thứ tự sẽ xuất hiện.
     * Chỉ duyệt bằng iterator, không poll nên hàng đợi thật không đổi;
     * CombatSnapshot sẽ sao chép từng con.
     */
    private static List<Zombie> previewUpcoming(CombatEncounter e) {
        List<Zombie> preview = new ArrayList<>(CombatSnapshot.UPCOMING_PREVIEW_LIMIT);
        for (Zombie zombie : e.getSpawnQueue()) {
            if (preview.size() >= CombatSnapshot.UPCOMING_PREVIEW_LIMIT) {
                break;
            }
            preview.add(zombie);
        }
        return preview;
    }
}