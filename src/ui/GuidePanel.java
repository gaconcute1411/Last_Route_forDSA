package ui;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Màn hình hướng dẫn chơi (D-11): mục lục bên trái, trang đang đọc bên phải.
 * Lật trang bằng nút hoặc phím mũi tên, đóng bằng nút hoặc phím Esc.
 *
 * <p>Panel chỉ hiển thị {@link GuidePages}, không biết ván đang chơi. Bấm đóng thì gọi {@code onClose},
 * GameWindow quyết định quay về màn hình nào.
 */
public class GuidePanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final int MENU_WIDTH = 200;
    private static final int MARGIN = 28;
    private static final int COLUMN_GAP = 32;
    /** Ảnh và cột trái chiếm chừng này phần bề rộng trang. */
    private static final double LEFT_SHARE = 0.56;
    private static final int LINE_HEIGHT = 21;
    private static final int BLOCK_GAP = 9;
    /** Thứ vẽ ở lề (số, ảnh, màu) nằm trong ô rộng chừng này. */
    private static final int MARK_WIDTH = 40;
    private static final int ICON_SIZE = 32;
    private static final int KEY_COLUMN = 118;
    /** Phần đầu và vai của zombie trong ô đầu tiên của tấm ảnh nhiều ô. */
    private static final int FACE_X = 117;
    private static final int FACE_Y = 56;
    private static final int FACE_SIZE = 150;
    private static final Font TITLE_FONT = UiTheme.font(Font.BOLD, 24);
    private static final Font HEADING_FONT = UiTheme.font(Font.BOLD, 16);
    private static final Font TEXT_FONT = UiTheme.font(Font.PLAIN, 15);
    private static final Font MARK_FONT = UiTheme.font(Font.BOLD, 13);

    private final transient List<GuidePage> pages = GuidePages.all();
    private final transient Runnable onClose;
    private final List<ThemeButton> tabs = new ArrayList<>();
    private final ThemeButton previous = new ThemeButton("Trang trước", null);
    private final ThemeButton next = new ThemeButton("Trang sau", null);
    private final ThemeButton close = new ThemeButton("Đóng", null);
    private final PageView view = new PageView();
    private int index;

    /**
     * @param onClose chạy khi người chơi đóng hướng dẫn
     * @throws IllegalArgumentException nếu {@code onClose} null
     */
    public GuidePanel(Runnable onClose) {
        super(new BorderLayout());
        if (onClose == null) {
            throw new IllegalArgumentException("onClose không được null");
        }
        this.onClose = onClose;
        setBackground(UiTheme.BACKGROUND);
        setPreferredSize(new Dimension(1220, 760));
        setFocusable(true); // các nút không nhận focus nên panel phải tự nhận để phím tắt chạy
        add(buildMenu(), BorderLayout.WEST);
        add(view, BorderLayout.CENTER);
        add(buildBottom(), BorderLayout.SOUTH);
        bindKey("LEFT", () -> showPage(index - 1));
        bindKey("RIGHT", () -> showPage(index + 1));
        bindKey("ESCAPE", onClose);
        open(GuidePages.START_PAGE, "Đóng");
    }

    /**
     * Mở ở trang {@code page}, nút đóng ghi {@code closeText} (ví dụ "Vào trận").
     */
    public void open(int page, String closeText) {
        close.setText(closeText);
        showPage(page);
    }

    /** Lật tới trang {@code page}; số ngoài phạm vi thì giữ nguyên trang đang đọc. */
    public void showPage(int page) {
        if (page < 0 || page >= pages.size()) {
            return;
        }
        index = page;
        for (int i = 0; i < tabs.size(); i++) {
            tabs.get(i).setHighlighted(i == index);
        }
        previous.setEnabled(index > 0);
        next.setEnabled(index < pages.size() - 1);
        for (ThemeButton button : List.of(previous, next)) {
            button.setForeground(button.isEnabled() ? UiTheme.TEXT : UiTheme.BLOCKED);
        }
        view.repaint();
    }

    public int getPage() {
        return index;
    }

    public int getPageCount() {
        return pages.size();
    }

    /**
     * Chiều cao (pixel) mà trang đang đọc cần khi vẽ trên {@code g} với bề rộng {@code width}.
     * Dùng để kiểm tra chữ không tràn khỏi cửa sổ.
     */
    public int contentHeight(Graphics2D g, int width) {
        return view.drawPage(g, pages.get(index), width);
    }

    // =====================================================================
    //  Dựng giao diện
    // =====================================================================

    private JPanel buildMenu() {
        JPanel menu = new JPanel();
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBackground(UiTheme.PANEL);
        menu.setPreferredSize(new Dimension(MENU_WIDTH, 0));
        menu.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 2, UiTheme.BORDER),
                BorderFactory.createEmptyBorder(24, 14, 14, 14)));
        for (int i = 0; i < pages.size(); i++) {
            int page = i;
            ThemeButton tab = new ThemeButton(pages.get(i).getTab(), null);
            tab.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            tab.setAlignmentX(LEFT_ALIGNMENT);
            tab.setFocusable(false); // để Space không vô tình bấm lại mục lục
            tab.addActionListener(event -> showPage(page));
            tabs.add(tab);
            menu.add(tab);
            menu.add(Box.createVerticalStrut(8));
        }
        return menu;
    }

    private JPanel buildBottom() {
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        bottom.setBackground(UiTheme.PANEL);
        bottom.setBorder(BorderFactory.createMatteBorder(2, 0, 0, 0, UiTheme.BORDER));
        previous.addActionListener(event -> showPage(index - 1));
        next.addActionListener(event -> showPage(index + 1));
        close.addActionListener(event -> onClose.run());
        for (ThemeButton button : List.of(previous, next, close)) {
            button.setFocusable(false);
            bottom.add(button);
        }
        return bottom;
    }

    // Phím tắt chỉ chạy khi hướng dẫn đang hiện trên cửa sổ
    private void bindKey(String key, Runnable action) {
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), key);
        getActionMap().put(key, new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent event) {
                action.run();
            }
        });
    }

    // =====================================================================
    //  Vẽ trang
    // =====================================================================

    private final class PageView extends JComponent {

        private static final long serialVersionUID = 1L;

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            drawPage(g, pages.get(index), getWidth());
            g.dispose();
        }

        /** Vẽ cả trang, trả về chiều cao đã dùng. */
        private int drawPage(Graphics2D g, GuidePage page, int width) {
            UiTheme.useSmoothDrawing(g);
            g.setFont(TITLE_FONT);
            g.setColor(UiTheme.TEXT);
            g.drawString(page.getTitle(), MARGIN, 46);
            int top = 72;
            int leftWidth = (int) ((width - 2 * MARGIN - COLUMN_GAP) * LEFT_SHARE);
            int rightX = MARGIN + leftWidth + COLUMN_GAP;
            int leftBottom = top;
            if (page.getPicture() != null) {
                leftBottom = drawPicture(g, page, MARGIN, top, leftWidth) + 18;
            }
            leftBottom = drawBlocks(g, page.getLeft(), MARGIN, leftBottom, leftWidth);
            int rightBottom = drawBlocks(g, page.getRight(), rightX, top, width - MARGIN - rightX);
            return Math.max(leftBottom, rightBottom) + MARGIN / 2;
        }
    }

    // Ảnh chụp màn chơi co theo bề rộng cột, trên đó là các chấm đánh số
    private static int drawPicture(Graphics2D g, GuidePage page, int x, int y, int width) {
        BufferedImage picture = UiTheme.image(page.getPicture());
        if (picture == null) {
            return y;
        }
        double scale = width / (double) picture.getWidth();
        int height = (int) (picture.getHeight() * scale);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(picture, x, y, width, height, null);
        g.setColor(UiTheme.BORDER);
        g.setStroke(new BasicStroke(1f));
        g.drawRect(x, y, width, height);
        List<GuidePage.Marker> markers = page.getMarkers();
        for (int i = 0; i < markers.size(); i++) {
            GuidePage.Marker marker = markers.get(i);
            drawNumber(g, String.valueOf(i + 1), x + (int) (marker.x * scale), y + (int) (marker.y * scale));
        }
        return y + height;
    }

    private static int drawBlocks(Graphics2D g, List<GuidePage.Block> blocks, int x, int top, int width) {
        int y = top;
        for (GuidePage.Block block : blocks) {
            if (block.kind == GuidePage.Kind.HEADING) {
                y += y == top ? 0 : 8;
                g.setFont(HEADING_FONT);
                g.setColor(block.color);
                g.drawString(block.text, x, y + 16);
                y += 22 + BLOCK_GAP;
                continue;
            }
            int indent = indentOf(block.kind);
            g.setFont(TEXT_FONT);
            List<String> lines = LevelSelectPanel.wrap(block.text, g.getFontMetrics(), width - indent);
            int height = Math.max(lines.size() * LINE_HEIGHT, minHeightOf(block.kind));
            drawMark(g, block, x, y, height);
            g.setFont(TEXT_FONT);
            g.setColor(UiTheme.TEXT);
            int textY = y + (height - lines.size() * LINE_HEIGHT) / 2 + 15;
            for (String line : lines) {
                g.drawString(line, x + indent, textY);
                textY += LINE_HEIGHT;
            }
            y += height + BLOCK_GAP;
        }
        return y;
    }

    private static int indentOf(GuidePage.Kind kind) {
        if (kind == GuidePage.Kind.TEXT) {
            return 0;
        }
        return kind == GuidePage.Kind.KEY ? KEY_COLUMN : MARK_WIDTH + 6;
    }

    private static int minHeightOf(GuidePage.Kind kind) {
        switch (kind) {
            case ICON:
                return ICON_SIZE + 4;
            case KEY:
            case STEP:
                return 24;
            default:
                return LINE_HEIGHT;
        }
    }

    // Vẽ thứ ở lề trái của một dòng
    private static void drawMark(Graphics2D g, GuidePage.Block block, int x, int y, int height) {
        int middle = y + height / 2;
        switch (block.kind) {
            case STEP:
                drawNumber(g, block.mark, x + 14, y + 11);
                break;
            case KEY:
                drawKey(g, block.mark, x, middle);
                break;
            case ICON:
                drawPictogram(g, block.mark, x, middle - ICON_SIZE / 2);
                break;
            case COLOR:
                g.setColor(block.color);
                g.fillRoundRect(x, middle - 3, MARK_WIDTH - 8, 6, 6, 6);
                break;
            default:
                break;
        }
    }

    private static void drawNumber(Graphics2D g, String number, int centerX, int centerY) {
        g.setColor(Color.BLACK);
        g.fillOval(centerX - 13, centerY - 13, 26, 26);
        g.setColor(UiTheme.GOLD);
        g.fillOval(centerX - 11, centerY - 11, 22, 22);
        g.setColor(Color.BLACK);
        g.setFont(MARK_FONT);
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(number, centerX - metrics.stringWidth(number) / 2, centerY + 5);
    }

    private static void drawKey(Graphics2D g, String key, int x, int middle) {
        g.setFont(MARK_FONT);
        int width = g.getFontMetrics().stringWidth(key) + 20;
        UiTheme.drawFrame(g, x, middle - 12, width, 24, UiTheme.PANEL_LIGHT, UiTheme.ACCENT);
        g.setColor(UiTheme.ACCENT);
        g.drawString(key, x + 10, middle + 5);
    }

    // Ảnh zombie là tấm nhiều ô nên chỉ cắt khuôn mặt ở ô đầu, ảnh khác vẽ nguyên
    private static void drawPictogram(Graphics2D g, String path, int x, int y) {
        BufferedImage image = UiTheme.image(path);
        if (image != null && image.getWidth() > CombatArt.FRAME_W) {
            g.drawImage(image, x, y, x + ICON_SIZE, y + ICON_SIZE,
                    FACE_X, FACE_Y, FACE_X + FACE_SIZE, FACE_Y + FACE_SIZE, null);
        } else {
            UiTheme.drawIcon(g, image, x, y, ICON_SIZE);
        }
    }
}
