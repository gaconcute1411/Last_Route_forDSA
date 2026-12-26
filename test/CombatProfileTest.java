import combat.CombatProfile;

/** Kiểm tra cấu hình độ khó và bối cảnh của ba màn combat. */
public final class CombatProfileTest {

    private static final int[][] EXPECTED_RATIOS = {
            {77, 20, 3},
            {70, 23, 7},
            {56, 29, 15}
    };

    private static final int[] EXPECTED_MAX_ZOMBIES = {4, 5, 6};
    private static final double[] EXPECTED_DETECTION_RANGES = {6.0, 6.5, 7.5};

    private CombatProfileTest() {
    }

    /** Kiểm tra tỷ lệ zombie, giới hạn sân, tầm phát hiện và level không hợp lệ. */
    public static void run() {
        System.out.println("CombatProfileTest");
        checkLevels();
        checkNoNightOrBoss();
        checkInvalidLevels();
    }

    private static void checkLevels() {
        for (int level = CombatProfile.MIN_LEVEL; level <= CombatProfile.MAX_LEVEL; level++) {
            CombatProfile profile = CombatProfile.forLevel(level);
            int[] expectedRatio = EXPECTED_RATIOS[level - 1];
            String prefix = "level " + level + " ";

            TestUtils.checkEquals(prefix + "WALKER ratio", expectedRatio[0],
                    profile.getWalkerPercent());
            TestUtils.checkEquals(prefix + "RUNNER ratio", expectedRatio[1],
                    profile.getRunnerPercent());
            TestUtils.checkEquals(prefix + "TANK ratio", expectedRatio[2],
                    profile.getTankPercent());
            TestUtils.checkEquals(prefix + "maxZombies", EXPECTED_MAX_ZOMBIES[level - 1],
                    profile.getMaxZombies());
            TestUtils.checkEquals(prefix + "detectionRange", EXPECTED_DETECTION_RANGES[level - 1],
                    profile.getDetectionRange());
        }
    }

    // 3 màn đều ban ngày và không có boss; hai tính năng này chỉ bật bằng hồ sơ tùy chỉnh
    private static void checkNoNightOrBoss() {
        for (int level = CombatProfile.MIN_LEVEL; level <= CombatProfile.MAX_LEVEL; level++) {
            CombatProfile profile = CombatProfile.forLevel(level);
            TestUtils.check("level " + level + " is by day without a boss", !profile.isNight() && !profile.hasBoss());
        }
    }

    private static void checkInvalidLevels() {
        checkRejectedLevel(CombatProfile.MIN_LEVEL - 1);
        checkRejectedLevel(CombatProfile.MAX_LEVEL + 1);
    }

    private static void checkRejectedLevel(int level) {
        boolean rejected = false;
        try {
            CombatProfile.forLevel(level);
        } catch (IllegalArgumentException expected) {
            rejected = true;
        }
        TestUtils.check("level " + level + " is rejected", rejected);
    }
}
