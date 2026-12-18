package combat;

import model.Zombie;
import model.ZombieType;

import java.io.PrintStream;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Bộ kiểm thử độc lập (thuần Java, không dùng JUnit) cho hệ thống Combat - nhiệm vụ P-05.
 *
 * <p>Chạy 6 kịch bản bắt buộc của nhóm và in {@code [PASS]} / {@code [FAIL]} kèm chi tiết
 * từng phép kiểm tra. Kết thúc bằng mã thoát 0 nếu tất cả đạt, 1 nếu có kịch bản lỗi.
 *
 * <p>Cách chạy (từ thư mục gốc của project):
 * <pre>
 *   javac -encoding UTF-8 -d out $(find src -name "*.java")
 *   java  -Dfile.encoding=UTF-8 -cp out combat.CombatTestRunner
 * </pre>
 *
 * <p>Mọi giá trị kỳ vọng được đọc từ chính cấu hình NORMAL ({@link ZombieType},
 * {@link NoiseSystem.Config}, {@link WaveManager.Config}) thay vì ghi cứng,
 * nên khi cân bằng lại NORMAL thì test vẫn đúng.
 *
 * <p>Lưu ý: {@link CombatSnapshot#getActiveZombies()} trả về danh sách mới nhưng vẫn
 * trỏ tới cùng các đối tượng {@link Zombie}. Vì vậy test luôn chép giá trị (số, enum)
 * ra biến cục bộ trước khi so sánh "trước / sau".
 */
public class CombatTestRunner {

    private static final double EPS = 1e-9;

    private static int passedCount = 0;
    private static int failedCount = 0;

    // =====================================================================
    //  Khung kiểm thử tối giản
    // =====================================================================

    /** Gom các phép kiểm tra của một kịch bản; kịch bản đạt khi mọi phép kiểm tra đều đạt. */
    private static final class Check {
        private final List<String> lines = new ArrayList<>();
        private boolean ok = true;

        void that(boolean condition, String description) {
            lines.add((condition ? "      ok    " : "      FAIL  ") + description);
            if (!condition) {
                ok = false;
            }
        }

        void info(String text) {
            lines.add("      ...   " + text);
        }
    }

    private interface Scenario {
        void run(Check c) throws Exception;
    }

    private static void runScenario(int number, String title, Scenario scenario) {
        Check c = new Check();
        try {
            scenario.run(c);
        } catch (Throwable t) {
            c.that(false, "Ngoại lệ ngoài dự kiến: " + t);
            StackTraceElement[] st = t.getStackTrace();
            for (int i = 0; i < Math.min(4, st.length); i++) {
                c.info("   tại " + st[i]);
            }
        }
        if (c.ok) {
            passedCount++;
        } else {
            failedCount++;
        }
        System.out.println((c.ok ? "[PASS] " : "[FAIL] ") + "Kịch bản " + number + ": " + title);
        for (String line : c.lines) {
            System.out.println(line);
        }
        System.out.println();
    }

    // =====================================================================
    //  Điểm vào
    // =====================================================================

    public static boolean run() {
        passedCount = 0;
        failedCount = 0;

        try {
            System.setOut(new PrintStream(System.out, true, "UTF-8"));
        } catch (UnsupportedEncodingException ignored) {
            // dùng encoding mặc định của console
        }

        System.out.println("=== COMBAT TEST RUNNER (P-05) ===");
        System.out.println();

        runScenario(1, "Ba loại zombie khác nhau; tự tiến lại gần và gây sát thương khi vào tầm đánh",
                CombatTestRunner::scenarioZombieTypesAndChase);
        runScenario(2, "Bắn súng / ném bom tăng Noise; Noise cao thả zombie sớm hơn; không spawn vô hạn",
                CombatTestRunner::scenarioNoiseAndWave);
        runScenario(3, "Bộ đếm zombie còn lại giảm 3 -> 2 -> 1 -> 0 và thắng khi hết zombie",
                CombatTestRunner::scenarioCounterAndVictory);
        runScenario(4, "PAUSE: tick() không đổi HP / khoảng cách zombie và chặn thao tác tấn công",
                CombatTestRunner::scenarioPause);
        runScenario(5, "Máu người chơi về 0 thì trận kết thúc với victory = false",
                CombatTestRunner::scenarioPlayerDeath);
        runScenario(6, "Cùng seed luôn sinh danh sách zombie giống hệt nhau",
                CombatTestRunner::scenarioSeedDeterminism);

        System.out.println("=== TỔNG KẾT: " + passedCount + " PASS, " + failedCount + " FAIL (trên "
                + (passedCount + failedCount) + " kịch bản) ===");
        return failedCount == 0;
    }

    /** Chạy runner độc lập và trả mã thoát khác 0 nếu có kịch bản thất bại. */
    public static void main(String[] args) {
        System.exit(run() ? 0 : 1);
    }

    // =====================================================================
    //  Kịch bản 1: ba loại zombie + tự tiến lại gần + gây sát thương
    // =====================================================================

    private static void scenarioZombieTypesAndChase(Check c) {
        ZombieType walker = ZombieType.WALKER;
        ZombieType runner = ZombieType.RUNNER;
        ZombieType tank = ZombieType.TANK;

        // --- 1a. Chỉ số của ba loại phải khác nhau ---
        c.that(walker.getMaxHp() != runner.getMaxHp() && runner.getMaxHp() != tank.getMaxHp()
                        && walker.getMaxHp() != tank.getMaxHp(),
                f("HP khác nhau: WALKER=%d, RUNNER=%d, TANK=%d",
                        walker.getMaxHp(), runner.getMaxHp(), tank.getMaxHp()));
        c.that(walker.getSpeed() != runner.getSpeed() && runner.getSpeed() != tank.getSpeed()
                        && walker.getSpeed() != tank.getSpeed(),
                f("Tốc độ khác nhau: WALKER=%.2f, RUNNER=%.2f, TANK=%.2f",
                        walker.getSpeed(), runner.getSpeed(), tank.getSpeed()));
        c.that(walker.getDamage() != runner.getDamage() && runner.getDamage() != tank.getDamage()
                        && walker.getDamage() != tank.getDamage(),
                f("Sát thương khác nhau: WALKER=%d, RUNNER=%d, TANK=%d",
                        walker.getDamage(), runner.getDamage(), tank.getDamage()));
        c.that(tank.getMaxHp() > walker.getMaxHp() && walker.getMaxHp() > runner.getMaxHp(),
                "Vai trò HP: TANK > WALKER > RUNNER");
        c.that(runner.getSpeed() > walker.getSpeed() && walker.getSpeed() > tank.getSpeed(),
                "Vai trò tốc độ: RUNNER > WALKER > TANK");
        c.that(tank.getDamage() > walker.getDamage() && walker.getDamage() > runner.getDamage(),
                "Vai trò sát thương: TANK > WALKER > RUNNER");

        // --- 1b. Mỗi loại tự tiến lại gần và cắn đúng sát thương khi vào tầm ---
        final double startDistance = 5.0;
        double[] arrivalSec = new double[ZombieType.values().length];

        for (ZombieType type : ZombieType.values()) {
            CombatEngine engine = new CombatEngine();
            CombatEncounter e = newEncounter(engine, 1, 1, 1L, 100, 0, 0, 0, 0);
            Zombie z = new Zombie(1, type, startDistance);
            placeOnly(e, z);

            int hpBefore = e.getPlayerHp();
            Set<Zombie.State> seenStates = EnumSet.noneOf(Zombie.State.class);
            seenStates.add(z.getState());
            double previous = startDistance;
            boolean neverRetreats = true;
            long elapsedMs = 0;

            while (elapsedMs < 20_000 && e.getPlayerHp() == hpBefore) {
                engine.tick(e, 50);
                elapsedMs += 50;
                seenStates.add(z.getState());
                if (z.getDistanceToPlayer() > previous + EPS) {
                    neverRetreats = false;
                }
                previous = z.getDistanceToPlayer();
            }

            int dealt = hpBefore - e.getPlayerHp();
            arrivalSec[type.ordinal()] = elapsedMs / 1000.0;

            c.that(neverRetreats && z.getDistanceToPlayer() < startDistance,
                    f("%s tiến lại gần: %.1f m -> %.2f m (không lùi)",
                            type, startDistance, z.getDistanceToPlayer()));
            c.that(z.getDistanceToPlayer() <= type.getAttackRange() + EPS,
                    f("%s dừng trong tầm đánh %.1f m", type, type.getAttackRange()));
            c.that(seenStates.contains(Zombie.State.CHASE) && seenStates.contains(Zombie.State.ATTACK),
                    f("%s đi qua trạng thái %s", type, seenStates));
            c.that(dealt == type.getDamage(),
                    f("%s cắn người chơi đúng %d sát thương (thực tế %d) sau %.2f s",
                            type, type.getDamage(), dealt, elapsedMs / 1000.0));
        }

        c.that(arrivalSec[ZombieType.RUNNER.ordinal()] < arrivalSec[ZombieType.WALKER.ordinal()]
                        && arrivalSec[ZombieType.WALKER.ordinal()] < arrivalSec[ZombieType.TANK.ordinal()],
                f("Thứ tự tới nơi theo tốc độ: RUNNER %.2fs < WALKER %.2fs < TANK %.2fs",
                        arrivalSec[ZombieType.RUNNER.ordinal()],
                        arrivalSec[ZombieType.WALKER.ordinal()],
                        arrivalSec[ZombieType.TANK.ordinal()]));

        // --- 1c. Zombie chết không được tấn công ---
        ZombieAI ai = new ZombieAI();
        Zombie corpse = new Zombie(99, ZombieType.TANK, 0, Zombie.State.DEAD, 0.5, 0.0);
        c.that(ai.update(corpse, 1000, 0, 1, 1.0) == 0 && corpse.getState() == Zombie.State.DEAD,
                "Zombie đã chết không gây sát thương và vẫn ở trạng thái DEAD");
    }

    // =====================================================================
    //  Kịch bản 2: Noise + WaveManager + không spawn vô hạn
    // =====================================================================

    private static void scenarioNoiseAndWave(Check c) {
        NoiseSystem.Config noiseCfg = NoiseSystem.Config.normal();

        // --- 2a. Bắn súng và ném bom làm tăng Noise ---
        CombatEngine engine = new CombatEngine();
        CombatEncounter e = newEncounter(engine, 10, 1, 7L, 100, 20, 3, 0, 0);
        int n0 = e.getNoiseLevel();

        CombatSnapshot afterShoot = engine.applyAction(e, CombatAction.SHOOT);
        int expectedAfterShoot = Math.min(noiseCfg.getMaxNoise(), n0 + noiseCfg.getShootNoise());
        c.that(afterShoot.getNoiseLevel() == expectedAfterShoot && e.getAmmoUsed() == 1,
                f("Bắn súng: Noise %d -> %d (kỳ vọng +%d), tốn 1 đạn",
                        n0, afterShoot.getNoiseLevel(), noiseCfg.getShootNoise()));

        CombatSnapshot afterBomb = engine.applyAction(e, CombatAction.BOMB);
        int expectedAfterBomb = Math.min(noiseCfg.getMaxNoise(), expectedAfterShoot + noiseCfg.getBombNoise());
        c.that(afterBomb.getNoiseLevel() == expectedAfterBomb && e.getBombsUsed() == 1,
                f("Ném bom: Noise %d -> %d (kỳ vọng +%d), tốn 1 bom",
                        expectedAfterShoot, afterBomb.getNoiseLevel(), noiseCfg.getBombNoise()));
        c.that(noiseCfg.getBombNoise() > noiseCfg.getShootNoise(),
                f("Bom ồn hơn súng (%d > %d)", noiseCfg.getBombNoise(), noiseCfg.getShootNoise()));

        NoiseSystem noise = new NoiseSystem();
        CombatEncounter capped = new CombatEncounter();
        noise.add(capped, 10_000);
        c.that(noise.getLevel(capped) == noise.getMaxNoise(),
                f("Noise bị chặn trần %d (thực tế %d)", noise.getMaxNoise(), noise.getLevel(capped)));

        CombatEncounter decaying = newEncounter(engine, 3, 1, 3L, 100, 0, 0, 0, 0);
        noise.add(decaying, 50);
        engine.tick(decaying, 2 * noiseCfg.getDecayIntervalMs());
        int expectedDecay = 50 - 2 * noiseCfg.getDecayPerInterval();
        c.that(decaying.getNoiseLevel() == expectedDecay,
                f("Noise giảm dần theo thời gian: 50 -> %d sau 2 chu kỳ (kỳ vọng %d)",
                        decaying.getNoiseLevel(), expectedDecay));

        // --- 2b. Noise cao => WaveManager thả zombie sớm hơn ---
        WaveManager wm = new WaveManager();
        long quietInterval = wm.getSpawnIntervalMs(5, 0);
        long noisyInterval = wm.getSpawnIntervalMs(5, expectedAfterBomb);
        c.that(noisyInterval < quietInterval,
                f("Nhịp thả (stage 5): ồn 0 = %d ms, ồn %d = %d ms (ồn cao => ngắn hơn)",
                        quietInterval, expectedAfterBomb, noisyInterval));

        long quietTime = timeUntilActiveReaches(6, false);
        long noisyTime = timeUntilActiveReaches(6, true);
        c.that(noisyTime < quietTime,
                f("Thả đủ 6 zombie ra sân: yên tĩnh %d ms, ồn %d ms (ồn cao => sớm hơn)",
                        quietTime, noisyTime));
        c.info("(Mức ồn được giữ nguyên trong phép đo này để so sánh công bằng; WaveManager đọc Noise"
                + " để tính nhịp cho lần thả KẾ TIẾP sau mỗi lần thả.)");

        // --- 2c. Không bao giờ vượt quá số lượng ban đầu ---
        final int total = 8;
        CombatEngine engine2 = new CombatEngine();
        WaveManager wm2 = new WaveManager();
        CombatEncounter big = newEncounter(engine2, total, 1, 11L, 1_000_000, 0, 0, 0, 0);

        Set<Integer> idsEverSeen = new HashSet<>();
        int maxTotalSeen = 0;
        int maxActiveSeen = 0;
        int previousQueue = big.getSpawnQueue().size();
        boolean queueNeverGrows = true;
        int iterations = 0;

        while (!big.isFinished() && iterations < 10_000) {
            big.setNoiseLevel(100);               // luôn ồn tối đa để ép thả dồn dập
            engine2.tick(big, 100);
            iterations++;

            for (Zombie z : big.getActiveZombies()) {
                idsEverSeen.add(z.getId());
            }
            maxTotalSeen = Math.max(maxTotalSeen, big.getRemainingTotalZombies());
            maxActiveSeen = Math.max(maxActiveSeen, big.getActiveZombies().size());
            if (big.getSpawnQueue().size() > previousQueue) {
                queueNeverGrows = false;
            }
            previousQueue = big.getSpawnQueue().size();

            // mô phỏng người chơi hạ từng zombie để hàng đợi được xả dần
            if (!big.getActiveZombies().isEmpty()) {
                big.getActiveZombies().get(0).setCurrentHp(0);
            }
        }
        engine2.tick(big, 100); // dọn zombie cuối cùng nếu còn

        c.that(maxTotalSeen <= total,
                f("Tổng zombie (đang hoạt động + hàng đợi) không vượt %d: lớn nhất = %d",
                        total, maxTotalSeen));
        c.that(queueNeverGrows, "Hàng đợi chỉ giảm, không bao giờ tăng trở lại");
        c.that(maxActiveSeen <= wm2.getMaxActive(1),
                f("Số zombie cùng lúc trên sân <= %d (lớn nhất = %d)", wm2.getMaxActive(1), maxActiveSeen));
        c.that(idsEverSeen.size() == total,
                f("Đúng %d zombie (ID duy nhất) từng xuất hiện, không hơn không kém (thực tế %d)",
                        total, idsEverSeen.size()));
        c.that(big.isFinished() && big.isVictory() && big.getRemainingTotalZombies() == 0,
                "Hạ hết số zombie ban đầu thì trận kết thúc và không còn zombie nào xuất hiện thêm");

        engine2.tick(big, 30_000);
        c.that(big.getRemainingTotalZombies() == 0 && big.getActiveZombies().isEmpty()
                        && big.getSpawnQueue().isEmpty(),
                "Tick thêm 30 s sau khi xong: không sinh thêm zombie");
    }

    /** Số ms cần để số zombie trên sân đạt {@code target}, mô phỏng chỉ riêng WaveManager (stage 5). */
    private static long timeUntilActiveReaches(int target, boolean noisy) {
        WaveManager wm = new WaveManager();
        NoiseSystem ns = new NoiseSystem();
        CombatEncounter e = new CombatEncounter();
        e.setStageLevel(5);
        wm.prepareWave(e, 12, 99L);
        if (noisy) {
            ns.onShoot(e);
            ns.onBomb(e);
        }
        long t = 0;
        while (e.getActiveZombies().size() < target && t < 120_000) {
            wm.update(e, 100, ns);
            t += 100;
        }
        return t;
    }

    // =====================================================================
    //  Kịch bản 3: bộ đếm 3 -> 2 -> 1 -> 0 và victory
    // =====================================================================

    private static void scenarioCounterAndVictory(Check c) {
        // --- 3a. Ba zombie, hạ từng con ---
        CombatEngine engine = new CombatEngine();
        CombatEncounter e = newEncounter(engine, 3, 1, 2024L, 100, 10, 0, 0, 0);

        CombatSnapshot start = engine.tick(e, 0);
        c.that(start.getRemainingTotalZombies() == 3,
                f("Bộ đếm ban đầu = 3 (thực tế %d)", start.getRemainingTotalZombies()));

        for (Zombie z : e.getActiveZombies()) {
            z.setCurrentHp(30); // một phát bắn (35 sát thương) là đủ hạ
        }

        int[] expected = {2, 1, 0};
        StringBuilder trace = new StringBuilder("3");
        boolean sequenceOk = true;
        CombatSnapshot last = start;
        for (int i = 0; i < expected.length; i++) {
            last = engine.applyAction(e, CombatAction.SHOOT);
            trace.append(" -> ").append(last.getRemainingTotalZombies());
            if (last.getRemainingTotalZombies() != expected[i]) {
                sequenceOk = false;
            }
            if (i < expected.length - 1) {
                c.that(!last.isFinished(), f("Còn %d zombie thì trận chưa kết thúc", expected[i]));
                CombatSnapshot waited = engine.tick(e, 500); // chờ hết hồi chiêu súng
                if (waited.getRemainingTotalZombies() != expected[i]) {
                    sequenceOk = false;
                }
            }
        }
        c.that(sequenceOk, "Bộ đếm giảm chuẩn xác theo thực tế: " + trace);
        c.that(last.isFinished() && last.isVictory(),
                "Hết zombie => snapshot finished = true, victory = true");

        CombatResult result = engine.finish(e);
        c.that(result.isVictory() && result.getRemainingPlayerHp() == 100 && result.getAmmoUsed() == 3,
                f("CombatResult: %s", result));

        // --- 3b. Bộ đếm tính cả zombie đang chờ trong hàng đợi ---
        CombatEncounter q = newEncounter(engine, 5, 1, 77L, 100, 10, 0, 0, 0);
        int active = q.getActiveZombies().size();
        int queued = q.getSpawnQueue().size();
        c.that(q.getRemainingTotalZombies() == 5 && active + queued == 5 && queued > 0,
                f("5 zombie: %d trên sân + %d trong hàng đợi = bộ đếm %d", active, queued,
                        q.getRemainingTotalZombies()));

        for (Zombie z : q.getActiveZombies()) {
            z.setCurrentHp(30);
        }
        CombatSnapshot afterKill = engine.applyAction(q, CombatAction.SHOOT);
        c.that(afterKill.getRemainingTotalZombies() == 4 && !afterKill.isFinished(),
                f("Hạ 1 con: bộ đếm 5 -> %d, trận chưa kết thúc", afterKill.getRemainingTotalZombies()));

        boolean threw = false;
        try {
            engine.finish(q);
        } catch (IllegalStateException expectedException) {
            threw = true;
        }
        c.that(threw, "finish() khi trận chưa kết thúc ném IllegalStateException");
    }

    // =====================================================================
    //  Kịch bản 4: PAUSE
    // =====================================================================

    private static void scenarioPause(Check c) {
        CombatEngine engine = new CombatEngine();
        CombatEncounter e = newEncounter(engine, 4, 1, 5L, 100, 10, 2, 1, 1);

        // za: đã sát người chơi, sẵn sàng cắn ngay nếu thời gian chạy.
        // zb: đang đuổi từ xa, khoảng cách sẽ giảm nếu thời gian chạy.
        Zombie za = new Zombie(1, ZombieType.WALKER, ZombieType.WALKER.getMaxHp(),
                Zombie.State.ATTACK, 1.0, 0.0);
        Zombie zb = new Zombie(2, ZombieType.RUNNER, ZombieType.RUNNER.getMaxHp(),
                Zombie.State.CHASE, 8.0, 0.0);
        placeOnly(e, za, zb);
        e.getSpawnQueue().add(new Zombie(3, ZombieType.TANK, 14.0));

        engine.applyAction(e, CombatAction.SHOOT); // tạo ra Noise > 0 và hồi chiêu súng > 0
        CombatSnapshot paused = engine.applyAction(e, CombatAction.PAUSE);
        c.that(paused.isPaused() && e.isPaused(), "PAUSE => trận ở trạng thái tạm dừng");

        // chụp trạng thái (chép giá trị, không giữ tham chiếu)
        int hp = e.getPlayerHp();
        double distA = za.getDistanceToPlayer();
        double distB = zb.getDistanceToPlayer();
        Zombie.State stateA = za.getState();
        Zombie.State stateB = zb.getState();
        int hpA = za.getCurrentHp();
        int hpB = zb.getCurrentHp();
        double cdA = za.getAttackCooldown();
        int noiseBefore = e.getNoiseLevel();
        int ammo = e.getAmmoCount();
        int bombs = e.getBombCount();
        int medkits = e.getMedkitCount();
        int serums = e.getSerumCount();
        int queueSize = e.getSpawnQueue().size();
        int activeSize = e.getActiveZombies().size();
        long shootCd = e.getShootCooldownMs();
        long decayTimer = e.getNoiseDecayMs();
        long spawnTimer = e.getSpawnTimerMs();

        // tick nhiều lần với nhiều độ dài khác nhau khi đang pause
        CombatSnapshot s = null;
        for (long delta : new long[]{1, 16, 250, 1000, 5000, 60_000}) {
            s = engine.tick(e, delta);
        }

        c.that(e.getPlayerHp() == hp && s.getPlayerHp() == hp,
                f("tick() khi pause: HP người chơi giữ nguyên %d (thực tế %d)", hp, e.getPlayerHp()));
        c.that(za.getDistanceToPlayer() == distA && zb.getDistanceToPlayer() == distB,
                f("Khoảng cách zombie không đổi: %.2f / %.2f (thực tế %.2f / %.2f)",
                        distA, distB, za.getDistanceToPlayer(), zb.getDistanceToPlayer()));
        c.that(za.getState() == stateA && zb.getState() == stateB && za.getAttackCooldown() == cdA,
                "Trạng thái AI và hồi chiêu cắn của zombie đứng yên");
        c.that(e.getNoiseLevel() == noiseBefore && e.getNoiseDecayMs() == decayTimer
                        && e.getSpawnTimerMs() == spawnTimer && e.getShootCooldownMs() == shootCd,
                "Noise, bộ đếm giảm ồn, đồng hồ thả quái và hồi chiêu súng đứng yên");
        c.that(e.getSpawnQueue().size() == queueSize && e.getActiveZombies().size() == activeSize,
                f("Không thả thêm / không mất zombie (sân %d, hàng đợi %d)", activeSize, queueSize));

        // thử mọi thao tác tấn công khi đang pause
        for (CombatAction action : new CombatAction[]{CombatAction.SHOOT, CombatAction.KNIFE,
                CombatAction.BOMB, CombatAction.HEAL, CombatAction.USE_SERUM}) {
            engine.applyAction(e, action);
        }
        c.that(za.getCurrentHp() == hpA && zb.getCurrentHp() == hpB,
                f("Chặn SHOOT/KNIFE/BOMB: HP zombie giữ nguyên %d / %d", hpA, hpB));
        c.that(e.getAmmoCount() == ammo && e.getBombCount() == bombs
                        && e.getMedkitCount() == medkits && e.getSerumCount() == serums,
                f("Không tốn vật phẩm khi pause: đạn %d, bom %d, medkit %d, serum %d",
                        e.getAmmoCount(), e.getBombCount(), e.getMedkitCount(), e.getSerumCount()));
        c.that(e.getNoiseLevel() == noiseBefore, "Thao tác bị chặn không làm tăng Noise");
        c.that(e.getPlayerHp() == hp, "HP người chơi vẫn nguyên sau khi thử mọi thao tác");

        // bỏ pause => mọi thứ chạy lại (chứng minh pause mới là nguyên nhân đứng yên)
        CombatSnapshot resumed = engine.applyAction(e, CombatAction.PAUSE);
        c.that(!resumed.isPaused(), "PAUSE lần hai => tiếp tục trận");
        engine.tick(e, 200);
        c.that(e.getPlayerHp() < hp,
                f("Sau khi tiếp tục, zombie sát người chơi cắn ngay: HP %d -> %d", hp, e.getPlayerHp()));
        c.that(zb.getDistanceToPlayer() < distB,
                f("Sau khi tiếp tục, zombie đuổi theo lại tiến gần: %.2f -> %.2f m",
                        distB, zb.getDistanceToPlayer()));
    }

    // =====================================================================
    //  Kịch bản 5: HP = 0 => thua
    // =====================================================================

    private static void scenarioPlayerDeath(Check c) {
        // --- 5a. Một cú cắn đủ lấy hết máu, trong khi vẫn còn zombie trong hàng đợi ---
        CombatEngine engine = new CombatEngine();
        CombatEncounter e = newEncounter(engine, 5, 1, 31L, 10, 5, 0, 1, 0);
        Zombie tank = new Zombie(1, ZombieType.TANK, ZombieType.TANK.getMaxHp(),
                Zombie.State.ATTACK, 1.0, 0.0);
        e.setActiveZombies(Arrays.asList(tank));

        CombatSnapshot s = engine.tick(e, 100);
        c.that(s.getPlayerHp() == 0, f("HP người chơi về 0 (thực tế %d)", s.getPlayerHp()));
        c.that(s.isFinished() && !s.isVictory(),
                f("Trận kết thúc với victory = false (finished=%s, victory=%s)",
                        s.isFinished(), s.isVictory()));
        c.that(s.getRemainingTotalZombies() > 0,
                f("Vẫn còn %d zombie nhưng không được tính là thắng", s.getRemainingTotalZombies()));

        CombatResult r = engine.finish(e);
        c.that(!r.isVictory() && r.getRemainingPlayerHp() == 0,
                f("CombatResult: %s", r));

        // sau khi thua, trận bị khóa
        engine.applyAction(e, CombatAction.HEAL);
        engine.tick(e, 5000);
        c.that(e.getPlayerHp() == 0 && e.getMedkitCount() == 1 && !e.isVictory(),
                "Sau khi thua: HEAL / tick không hồi sinh, không đổi kết quả");

        // --- 5b. Bị cắn dần cho tới chết ---
        CombatEncounter slow = newEncounter(engine, 1, 1, 41L, 100, 0, 0, 0, 0);
        Zombie walker = new Zombie(1, ZombieType.WALKER, ZombieType.WALKER.getMaxHp(),
                Zombie.State.ATTACK, 1.0, 0.0);
        placeOnly(slow, walker);

        int minHp = slow.getPlayerHp();
        int bites = 0;
        int lastHp = slow.getPlayerHp();
        long elapsed = 0;
        while (!slow.isFinished() && elapsed < 120_000) {
            engine.tick(slow, 100);
            elapsed += 100;
            if (slow.getPlayerHp() < lastHp) {
                bites++;
            }
            lastHp = slow.getPlayerHp();
            minHp = Math.min(minHp, slow.getPlayerHp());
        }
        int expectedBites = (int) Math.ceil(100.0 / ZombieType.WALKER.getDamage());
        c.that(slow.isFinished() && !slow.isVictory() && slow.getPlayerHp() == 0,
                f("Bị cắn dần: HP về 0 sau %d cú cắn (kỳ vọng %d), ~%.1f s, victory = false",
                        bites, expectedBites, elapsed / 1000.0));
        c.that(minHp >= 0, "HP không bao giờ âm (thấp nhất = " + minHp + ")");
    }

    // =====================================================================
    //  Kịch bản 6: cùng seed => cùng danh sách zombie
    // =====================================================================

    private static void scenarioSeedDeterminism(Check c) {
        final int count = 50;
        final int stage = 3;
        final long seed = 12345L;

        CombatEncounter a = newEncounter(new CombatEngine(), count, stage, seed, 100, 0, 0, 0, 0);
        CombatEncounter b = newEncounter(new CombatEngine(), count, stage, seed, 100, 0, 0, 0, 0);
        List<String> dumpA = dump(a);
        List<String> dumpB = dump(b);

        c.that(dumpA.size() == count && dumpA.equals(dumpB),
                f("Cùng seed %d, stage %d, %d zombie: hai danh sách giống hệt (loại + khoảng cách + thứ tự)",
                        seed, stage, count));

        Set<ZombieType> typesUsed = EnumSet.noneOf(ZombieType.class);
        for (Zombie z : concat(a)) {
            typesUsed.add(z.getType());
        }
        c.that(typesUsed.size() > 1,
                "Danh sách có nhiều loại zombie (chứng minh so sánh không tầm thường): " + typesUsed);

        CombatEncounter other = newEncounter(new CombatEngine(), count, stage, seed + 1, 100, 0, 0, 0, 0);
        c.that(!dumpA.equals(dump(other)),
                f("Seed khác (%d) cho danh sách khác", seed + 1));

        // lặp 20 lần vẫn y hệt
        boolean stable = true;
        for (int i = 0; i < 20; i++) {
            CombatEncounter again = newEncounter(new CombatEngine(), count, stage, seed, 100, 0, 0, 0, 0);
            if (!dumpA.equals(dump(again))) {
                stable = false;
            }
        }
        c.that(stable, "Lặp lại 20 lần với cùng seed: luôn cho cùng một danh sách");

        // cả diễn biến trận cũng tái lập khi cùng seed + cùng chuỗi thao tác
        String runOne = simulate(seed);
        String runTwo = simulate(seed);
        c.that(runOne.equals(runTwo), "Cùng seed + cùng chuỗi thao tác => cùng kết quả cuối: " + runOne);
    }

    /** Chạy một kịch bản thao tác cố định và trả về chuỗi tóm tắt trạng thái cuối. */
    private static String simulate(long seed) {
        CombatEngine engine = new CombatEngine();
        CombatEncounter e = newEncounter(engine, 12, 2, seed, 1_000_000, 200, 3, 0, 0);
        for (int step = 0; step < 200 && !e.isFinished(); step++) {
            engine.tick(e, 100);
            if (step % 5 == 0) {
                engine.applyAction(e, CombatAction.SHOOT);
            }
            if (step % 40 == 0) {
                engine.applyAction(e, CombatAction.BOMB);
            }
        }
        return "hp=" + e.getPlayerHp() + ", remaining=" + e.getRemainingTotalZombies()
                + ", noise=" + e.getNoiseLevel() + ", ammoUsed=" + e.getAmmoUsed()
                + ", bombsUsed=" + e.getBombsUsed() + ", finished=" + e.isFinished()
                + ", " + dump(e).hashCode();
    }

    // =====================================================================
    //  Tiện ích
    // =====================================================================

    private static CombatEncounter newEncounter(CombatEngine engine, int zombies, int stage, long seed,
                                                int hp, int ammo, int bombs, int medkits, int serums) {
        return engine.startEncounter(new EncounterRequest(
                zombies, stage, seed, hp, ammo, bombs, medkits, serums));
    }

    /** Thay toàn bộ zombie trên sân bằng danh sách cho trước và xóa hàng đợi (để kiểm soát kịch bản). */
    private static void placeOnly(CombatEncounter e, Zombie... zombies) {
        e.setActiveZombies(Arrays.asList(zombies));
        e.getSpawnQueue().clear();
    }

    private static List<Zombie> concat(CombatEncounter e) {
        List<Zombie> all = new ArrayList<>(e.getActiveZombies());
        all.addAll(e.getSpawnQueue());
        return all;
    }

    /** Chuỗi mô tả đầy đủ (sân rồi hàng đợi) để so sánh hai trận có giống nhau không. */
    private static List<String> dump(CombatEncounter e) {
        List<String> out = new ArrayList<>();
        for (Zombie z : e.getActiveZombies()) {
            out.add("A#" + z.getId() + ":" + z.getType() + ":" + z.getDistanceToPlayer());
        }
        for (Zombie z : e.getSpawnQueue()) {
            out.add("Q#" + z.getId() + ":" + z.getType() + ":" + z.getDistanceToPlayer());
        }
        return out;
    }

    private static String f(String format, Object... args) {
        return String.format(Locale.ROOT, format, args);
    }
}