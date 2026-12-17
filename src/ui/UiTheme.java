package ui;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

/**
 * Phong cách chung của mọi màn hình: màu, font, ảnh giao diện và vài hình vẽ dùng lại
 * (khung vát góc, thanh máu chia đốt).
 *
 * <p>Chỉ phục vụ hiển thị, không biết gì về luật chơi. Mọi hàm gọi trên luồng giao diện (EDT).
 */
final class UiTheme {

    static final Color BACKGROUND = new Color(0x0B0F14);
    static final Color PANEL = new Color(0x131A22);
    static final Color PANEL_LIGHT = new Color(0x1A2430);
    static final Color BORDER = new Color(0x2C3B4A);
    static final Color TEXT = new Color(0xE2E8F0);
    static final Color TEXT_DIM = new Color(0x8A9BAC);
    static final Color ACCENT = new Color(0x00E5A0);
    static final Color GOLD = new Color(0xFFCE76);
    static final Color DANGER = new Color(0xF59E0B);
    static final Color RED = new Color(0xEF4444);
    static final Color BLOCKED = new Color(0x64748B);
    static final Color PLAYER = new Color(0x4DA3FF);
    static final Color SURVIVOR = new Color(0xFF7EB6);
    static final Color PANEL_GLASS = new Color(11, 15, 20, 205);

    private static final String FONT_FAMILY = chooseFontFamily();
    private static final BasicStroke THIN = new BasicStroke(1f);
    private static final int BAR_SEGMENTS = 20;
    private static final Map<String, BufferedImage> IMAGES = new HashMap<>();

    private UiTheme() {
    }

    // Bahnschrift có sẵn trên Windows; máy khác thì dùng font không chân mặc định
    private static String chooseFontFamily() {
        String wanted = "Bahnschrift";
        if (new Font(wanted, Font.PLAIN, 12).getFamily().equalsIgnoreCase(wanted)) {
            return wanted;
        }
        return Font.SANS_SERIF;
    }

    static Font font(int style, int size) {
        return new Font(FONT_FAMILY, style, size);
    }

    /** Cùng màu nhưng đổi độ trong suốt; {@code alpha} ngoài 0..255 sẽ được kéo về biên. */
    static Color alpha(Color color, int alpha) {
        int safeAlpha = Math.max(0, Math.min(255, alpha));
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), safeAlpha);
    }

    /** Xanh khi còn nhiều máu, vàng khi vừa, đỏ khi nguy hiểm. */
    static Color hpColor(double ratio) {
        if (ratio > 0.5) {
            return ACCENT;
        }
        return ratio > 0.25 ? DANGER : RED;
    }

    static void useSmoothDrawing(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    }

    /**
     * Ảnh trong {@code assets/game/}, đọc đĩa một lần rồi nhớ lại.
     *
     * @param path ví dụ {@code "ui/icon_rescue.png"}
     * @return {@code null} nếu thiếu file; nơi gọi phải vẽ được khi không có ảnh
     */
    static BufferedImage image(String path) {
        if (!IMAGES.containsKey(path)) {
            IMAGES.put(path, readImage("assets/game/" + path));
        }
        return IMAGES.get(path);
    }

    private static BufferedImage readImage(String path) {
        URL url = UiTheme.class.getResource("/" + path);
        try {
            if (url != null) {
                return ImageIO.read(url);
            }
            return ImageIO.read(new File(path));
        } catch (IOException error) {
            System.err.println("Không đọc được " + path + ". Dùng hình dự phòng.");
            return null;
        }
    }

    /** Vẽ ảnh vừa khít một ô vuông; bỏ qua nếu ảnh null. */
    static void drawIcon(Graphics2D g, Image icon, int x, int y, int size) {
        if (icon != null) {
            g.drawImage(icon, x, y, size, size, null);
        }
    }

    /** Hình chữ nhật vát góc trên trái và dưới phải, dùng cho mọi khung. */
    static Path2D cutCorner(double x, double y, double w, double h, double cut) {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(x + cut, y);
        path.lineTo(x + w, y);
        path.lineTo(x + w, y + h - cut);
        path.lineTo(x + w - cut, y + h);
        path.lineTo(x, y + h);
        path.lineTo(x, y + cut);
        path.closePath();
        return path;
    }

    /** Khung nền vát góc có viền mảnh. */
    static void drawFrame(Graphics2D g, double x, double y, double w, double h, Color fill, Color border) {
        Path2D shape = cutCorner(x, y, w, h, Math.min(10, h / 4));
        g.setColor(fill);
        g.fill(shape);
        g.setColor(border);
        g.setStroke(THIN);
        g.draw(shape);
    }

    /**
     * Thanh chia đốt. Phần {@code trail} lớn hơn {@code ratio} tô sáng để thấy lượng vừa mất.
     *
     * @param ratio giá trị thật, 0..1
     * @param trail giá trị đang đuổi theo, 0..1
     */
    static void drawSegmentBar(Graphics2D g, double x, double y, double w, double h,
                               double ratio, double trail, Color color) {
        double step = w / BAR_SEGMENTS;
        for (int i = 0; i < BAR_SEGMENTS; i++) {
            double position = (i + 0.5) / BAR_SEGMENTS;
            // Còn chút máu thì đốt đầu tiên vẫn sáng, để không nhầm với đã chết
            boolean filled = position <= ratio || (i == 0 && ratio > 0);
            if (filled) {
                g.setColor(color);
            } else if (position <= trail) {
                g.setColor(TEXT);
            } else {
                g.setColor(BORDER);
            }
            g.fill(new Rectangle2D.Double(x + i * step, y, step - 2, h));
        }
    }
}
