package ui;

import game.LevelCatalog;
import game.LevelDefinition;
import game.ProgressStore;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * Màn hình chọn màn (D-09): 3 thẻ màn (khóa/mở, sao 1–3), bên dưới là thẻ giới thiệu ý DSA của màn
 * đang chọn, nút "Hướng dẫn chơi" và nút "Bắt đầu".
 *
 * <p>Panel chỉ đọc {@link ProgressStore} và {@link LevelCatalog}; bấm "Bắt đầu" thì báo cho
 * {@link StartListener}, GameWindow tạo ván mới.
 */
public class LevelSelectPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final int CARD_WIDTH = 150;
    private static final int CARD_HEIGHT = 120;
    private static final int CARD_GAP = 16;
    private static final int CARDS_TOP = 90;
    private static final Font TITLE_FONT = UiTheme.font(Font.BOLD, 30);
    private static final Font CARD_FONT = UiTheme.font(Font.BOLD, 15);
    private static final Font SMALL_FONT = UiTheme.font(Font.PLAIN, 13);
    private static final Font STAR_FONT = UiTheme.font(Font.BOLD, 22);

    /** Nơi nhận yêu cầu bắt đầu một màn. */
    public interface StartListener {
        void onStart(int level);
    }

    private final transient StartListener listener;
    private transient ProgressStore progress;
    private int selected = 1;

    /**
     * @param onGuide chạy khi bấm "Hướng dẫn chơi"
     * @throws IllegalArgumentException nếu tham số null
     */
    public LevelSelectPanel(ProgressStore progress, StartListener listener, Runnable onGuide) {
        if (progress == null || listener == null || onGuide == null) {
            throw new IllegalArgumentException("progress, listener và onGuide không được null");
        }
        this.progress = progress;
        this.listener = listener;
        setLayout(new BorderLayout());
        setBackground(UiTheme.BACKGROUND);
        setPreferredSize(new Dimension(1220, 760));
        ThemeButton start = new ThemeButton("Bắt đầu", UiTheme.image("ui/icon_new_game.png"));
        start.setPreferredSize(new Dimension(200, 46));
        start.addActionListener(event -> startSelected());
        ThemeButton guide = new ThemeButton("Hướng dẫn chơi", null);
        guide.setPreferredSize(new Dimension(200, 46));
        guide.addActionListener(event -> onGuide.run());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 0));
        bottom.setOpaque(false);
        bottom.setBorder(BorderFactory.createEmptyBorder(0, 0, 40, 0));
        bottom.add(guide);
        bottom.add(start);
        add(bottom, BorderLayout.SOUTH);
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                selectAt(event.getX(), event.getY());
            }

            @Override
            public void mouseMoved(MouseEvent event) {
                boolean onCard = levelAt(event.getX(), event.getY()) > 0;
                setCursor(Cursor.getPredefinedCursor(onCard ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    /** Vẽ lại theo tiến độ mới (sau khi thắng một màn); tự chọn màn mở cao nhất. */
    public void showProgress(ProgressStore newProgress) {
        if (newProgress != null) {
            progress = newProgress;
        }
        selected = 1;
        for (int level = 1; level <= LevelCatalog.LEVEL_COUNT; level++) {
            if (progress.isUnlocked(level)) {
                selected = level;
            }
        }
        repaint();
    }

    /**
     * Chọn một màn. Màn đang khóa thì không chọn được.
     *
     * @return {@code true} nếu đã chọn
     */
    public boolean selectLevel(int level) {
        if (!progress.isUnlocked(level)) {
            return false;
        }
        selected = level;
        repaint();
        return true;
    }

    public int getSelectedLevel() {
        return selected;
    }

    /** Bắt đầu màn đang chọn (như bấm nút "Bắt đầu"). */
    public void startSelected() {
        listener.onStart(selected);
    }

    private void selectAt(int x, int y) {
        int level = levelAt(x, y);
        if (level > 0 && selectLevel(level)) {
            GameSound.play(GameSound.Sound.CLICK, 0.8);
        }
    }

    /** Màn có thẻ nằm ở điểm (x, y), 0 nếu không có. */
    public int levelAt(int x, int y) {
        for (int level = 1; level <= LevelCatalog.LEVEL_COUNT; level++) {
            int left = cardLeft(level);
            if (x >= left && x < left + CARD_WIDTH && y >= CARDS_TOP && y < CARDS_TOP + CARD_HEIGHT) {
                return level;
            }
        }
        return 0;
    }

    private int cardLeft(int level) {
        int total = LevelCatalog.LEVEL_COUNT * CARD_WIDTH + (LevelCatalog.LEVEL_COUNT - 1) * CARD_GAP;
        return (getWidth() - total) / 2 + (level - 1) * (CARD_WIDTH + CARD_GAP);
    }

    // =====================================================================
    //  Vẽ
    // =====================================================================

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        UiTheme.useSmoothDrawing(g);
        g.setFont(TITLE_FONT);
        g.setColor(UiTheme.TEXT);
        String title = "LAST ROUTE · CHỌN MÀN";
        g.drawString(title, (getWidth() - g.getFontMetrics().stringWidth(title)) / 2, 54);
        for (int level = 1; level <= LevelCatalog.LEVEL_COUNT; level++) {
            drawCard(g, level);
        }
        drawIntro(g, LevelCatalog.create(selected), CARDS_TOP + CARD_HEIGHT + 40);
        g.dispose();
    }

    private void drawCard(Graphics2D g, int level) {
        int x = cardLeft(level);
        boolean unlocked = progress.isUnlocked(level);
        boolean isSelected = level == selected;
        Color border = isSelected ? UiTheme.GOLD : UiTheme.BORDER;
        UiTheme.drawFrame(g, x, CARDS_TOP, CARD_WIDTH, CARD_HEIGHT,
                isSelected ? UiTheme.alpha(UiTheme.GOLD, 40) : UiTheme.PANEL_LIGHT, border);
        g.setFont(CARD_FONT);
        g.setColor(unlocked ? UiTheme.TEXT : UiTheme.TEXT_DIM);
        g.drawString("MÀN " + level, x + 14, CARDS_TOP + 28);
        g.setFont(SMALL_FONT);
        g.drawString(LevelCatalog.create(level).getTitle(), x + 14, CARDS_TOP + 50);
        g.setFont(STAR_FONT);
        if (!unlocked) {
            g.setColor(UiTheme.TEXT_DIM);
            g.drawString("KHÓA", x + 14, CARDS_TOP + 96);
            return;
        }
        int stars = progress.getStars(level);
        for (int i = 0; i < 3; i++) {
            g.setColor(i < stars ? UiTheme.GOLD : UiTheme.BORDER);
            g.drawString("★", x + 14 + i * 30, CARDS_TOP + 96);
        }
    }

    // Thẻ giới thiệu ý DSA của màn đang chọn
    private void drawIntro(Graphics2D g, LevelDefinition level, int top) {
        int width = Math.min(820, getWidth() - 80);
        int left = (getWidth() - width) / 2;
        UiTheme.drawFrame(g, left, top, width, 160, UiTheme.PANEL, UiTheme.BORDER);
        g.setFont(CARD_FONT);
        g.setColor(UiTheme.GOLD);
        g.drawString("MÀN " + level.getNumber() + ": " + level.getTitle().toUpperCase(), left + 20, top + 32);
        g.setFont(SMALL_FONT);
        g.setColor(UiTheme.TEXT);
        int y = top + 60;
        for (String line : wrap(level.getDsaIdea(), g.getFontMetrics(), width - 40)) {
            g.drawString(line, left + 20, y);
            y += 20;
        }
        g.setColor(UiTheme.TEXT_DIM);
        y += 10;
        g.drawString("Xuất phát: " + level.getStart() + "   ·   Đích: " + level.getSafeZone()
                + "   ·   Survivor: " + level.getSurvivors().size()
                + "   ·   Lượt chuẩn: " + level.getParTurns(), left + 20, y);
        g.drawString("Sao: 1 khi thắng, +1 nếu còn từ " + LevelDefinition.HP_FOR_STAR
                + " máu, +1 nếu không quá số lượt chuẩn.", left + 20, y + 22);
    }

    /** Ngắt đoạn văn thành các dòng không rộng quá {@code width} pixel. */
    static List<String> wrap(String text, FontMetrics metrics, int width) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (metrics.stringWidth(candidate) > width && line.length() > 0) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (line.length() > 0) {
            lines.add(line.toString());
        }
        return lines;
    }
}
