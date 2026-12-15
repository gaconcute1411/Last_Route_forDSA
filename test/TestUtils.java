import java.util.Objects;

/**
 * Bộ kiểm thử tối giản, không cần thư viện ngoài (thay cho JUnit).
 * Mỗi test gọi {@link #check}; cuối cùng {@link #summary} in kết quả.
 */
public final class TestUtils {

    private static int passed = 0;
    private static int failed = 0;

    private TestUtils() {
    }

    /** Kiểm tra một điều kiện đúng. */
    public static void check(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("  [PASS] " + name);
        } else {
            failed++;
            System.out.println("  [FAIL] " + name);
        }
    }

    /** Kiểm tra hai giá trị bằng nhau (so sánh bằng equals). */
    public static void checkEquals(String name, Object expected, Object actual) {
        if (Objects.equals(expected, actual)) {
            passed++;
            System.out.println("  [PASS] " + name);
        } else {
            failed++;
            System.out.println("  [FAIL] " + name);
            System.out.println("         expected: " + expected);
            System.out.println("         actual:   " + actual);
        }
    }

    /** In tổng kết, trả về true nếu không có test nào fail. */
    public static boolean summary() {
        int total = passed + failed;
        System.out.println();
        System.out.println("==============================");
        System.out.println(" RESULT: " + passed + "/" + total + " passed"
                + (failed > 0 ? ", " + failed + " FAILED" : ""));
        System.out.println("==============================");
        return failed == 0;
    }
}
