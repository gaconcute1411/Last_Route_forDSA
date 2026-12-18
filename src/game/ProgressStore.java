package game;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Tiến độ 5 màn (D-09): số sao tốt nhất của mỗi màn, lưu vào file bằng {@link Properties}
 * (dạng {@code level.1.stars=3}).
 *
 * <p>Luật mở màn: màn 1 luôn mở; màn n mở khi màn n - 1 đã thắng (có ít nhất 1 sao).
 */
public class ProgressStore {

    /** File lưu mặc định trong thư mục người dùng. */
    public static final Path DEFAULT_FILE = Paths.get(System.getProperty("user.home"), ".last_route_progress.properties");
    private static final String KEY_PREFIX = "level.";
    private static final String KEY_SUFFIX = ".stars";

    private final Path file;
    private final Properties properties = new Properties();

    /**
     * Đọc tiến độ từ {@code file}. File chưa có hoặc đọc lỗi thì bắt đầu từ đầu (mọi màn 0 sao).
     *
     * @throws IllegalArgumentException nếu file null
     */
    public ProgressStore(Path file) {
        if (file == null) {
            throw new IllegalArgumentException("file không được null");
        }
        this.file = file;
        if (Files.exists(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                properties.load(in);
            } catch (IOException e) {
                properties.clear(); // file hỏng: chơi lại từ đầu thay vì làm game không mở được
            }
        }
    }

    /** Số sao tốt nhất của màn (0 nếu chưa thắng hoặc dữ liệu trong file không hợp lệ). */
    public int getStars(int level) {
        String value = properties.getProperty(key(level), "0");
        try {
            int stars = Integer.parseInt(value.trim());
            return Math.max(0, Math.min(3, stars));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** {@code true} nếu màn đã mở: màn 1, hoặc màn trước đã thắng. Ngoài 1..5 là false. */
    public boolean isUnlocked(int level) {
        if (level < 1 || level > LevelCatalog.LEVEL_COUNT) {
            return false;
        }
        return level == 1 || getStars(level - 1) > 0;
    }

    /**
     * Ghi kết quả một ván thắng, chỉ giữ số sao cao nhất, rồi lưu file.
     *
     * @param stars 1..3
     * @return {@code true} nếu lưu file thành công (dù không có kỷ lục mới)
     * @throws IllegalArgumentException nếu level ngoài 1..5 hoặc stars ngoài 1..3
     */
    public boolean recordWin(int level, int stars) {
        if (level < 1 || level > LevelCatalog.LEVEL_COUNT || stars < 1 || stars > 3) {
            throw new IllegalArgumentException("level 1.." + LevelCatalog.LEVEL_COUNT + ", stars 1..3");
        }
        if (stars > getStars(level)) {
            properties.setProperty(key(level), String.valueOf(stars));
        }
        return save();
    }

    private boolean save() {
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (OutputStream out = Files.newOutputStream(file)) {
                properties.store(out, "Last Route - tien do 5 man");
            }
            return true;
        } catch (IOException e) {
            return false; // không lưu được thì vẫn chơi tiếp, chỉ mất tiến độ khi tắt game
        }
    }

    private static String key(int level) {
        return KEY_PREFIX + level + KEY_SUFFIX;
    }
}
