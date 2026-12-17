package ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Nút bấm bằng ảnh tấm kim loại. Vẫn là {@link JButton} bình thường (sự kiện, bàn phím),
 * chỉ thay phần vẽ: viền phát sáng khi rê chuột hoặc được chọn, lún 1px khi nhấn.
 */
class ThemeButton extends JButton {

    private static final long serialVersionUID = 1L;

    private static final BufferedImage NORMAL = UiTheme.image("ui/button_normal.png");
    private static final BufferedImage HOVER = UiTheme.image("ui/button_hover.png");
    /** Bề rộng (px trong ảnh gốc) của hai đầu nút: giữ nguyên, chỉ kéo giãn phần giữa. */
    private static final int CAP = 80;
    private static final int ICON_SIZE = 30;
    private static final int ICON_GAP = 6;

    private final transient BufferedImage picture;
    private boolean highlighted;
    private boolean wasPressed;

    /**
     * @param text    chữ trên nút
     * @param picture ảnh nhỏ bên trái chữ, {@code null} nếu không có
     */
    ThemeButton(String text, BufferedImage picture) {
        super(text);
        this.picture = picture;
        setFont(UiTheme.font(Font.BOLD, 13));
        setForeground(UiTheme.TEXT);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        setPreferredSize(new Dimension(140, 40));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        getModel().addChangeListener(event -> clickWhenPressed());
    }

    // Kêu ngay lúc nút lún xuống, giống nút bấm thật, không đợi tới khi nhả chuột
    private void clickWhenPressed() {
        boolean pressed = getModel().isPressed();
        if (pressed && !wasPressed) {
            GameSound.play(GameSound.Sound.CLICK, 0.8);
        }
        wasPressed = pressed;
    }

    /** Giữ nút sáng để báo lựa chọn hiện tại (ví dụ cách sắp xếp đang dùng). */
    void setHighlighted(boolean highlighted) {
        this.highlighted = highlighted;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        UiTheme.useSmoothDrawing(g);
        boolean glowing = isEnabled() && (highlighted || getModel().isRollover() || isFocusOwner());
        if (getModel().isArmed() && getModel().isPressed()) {
            g.translate(0, 1);
        }
        drawPlate(g, glowing);
        drawContent(g, glowing);
        g.dispose();
    }

    private void drawPlate(Graphics2D g, boolean glowing) {
        BufferedImage plate = glowing ? HOVER : NORMAL;
        int w = getWidth();
        int h = getHeight() - 1;
        if (plate == null) {
            UiTheme.drawFrame(g, 0, 0, w - 1, h - 1, UiTheme.PANEL_LIGHT,
                    glowing ? UiTheme.ACCENT : UiTheme.BORDER);
            return;
        }
        int imageW = plate.getWidth();
        int imageH = plate.getHeight();
        int cap = Math.min(w / 2, CAP * h / imageH);
        g.drawImage(plate, 0, 0, cap, h, 0, 0, CAP, imageH, null);
        g.drawImage(plate, cap, 0, w - cap, h, CAP, 0, imageW - CAP, imageH, null);
        g.drawImage(plate, w - cap, 0, w, h, imageW - CAP, 0, imageW, imageH, null);
    }

    private void drawContent(Graphics2D g, boolean glowing) {
        g.setFont(getFont());
        FontMetrics metrics = g.getFontMetrics();
        int iconSpace = picture == null ? 0 : ICON_SIZE + ICON_GAP;
        int x = (getWidth() - iconSpace - metrics.stringWidth(getText())) / 2;
        if (picture != null) {
            UiTheme.drawIcon(g, picture, x, (getHeight() - ICON_SIZE) / 2, ICON_SIZE);
            x += iconSpace;
        }
        int y = (getHeight() + metrics.getAscent() - metrics.getDescent()) / 2;
        g.setColor(Color.BLACK);
        g.drawString(getText(), x + 1, y + 1);
        g.setColor(glowing ? UiTheme.ACCENT : getForeground());
        g.drawString(getText(), x, y);
    }
}
