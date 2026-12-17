package ui;

import game.GameState;
import model.GamePhase;
import model.Player;
import model.Survivor;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Bảng tình trạng: giai đoạn, máu của người chơi và người sống sót, mục tiêu, route gợi ý.
 * Chỉ đọc {@link GameState}. Khi mất máu, phần vừa mất tụt dần để người chơi kịp nhận ra.
 */
class StatusPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final int FRAME_MS = 33;
    /** Mỗi khung hình thanh máu cũ đi được 15% quãng còn lại tới máu thật. */
    private static final double TRAIL_SPEED = 0.15;
    private static final int CARD_HEIGHT = 52;
    private static final Font TITLE_FONT = UiTheme.font(Font.BOLD, 20);
    private static final Font NAME_FONT = UiTheme.font(Font.BOLD, 13);
    private static final Font SMALL_FONT = UiTheme.font(Font.PLAIN, 12);

    private transient GameState state;
    private String routeText = "";
    private double playerTrail = 1;
    private double survivorTrail = 1;
    private final Timer trailTimer = new Timer(FRAME_MS, event -> moveTrails());

    StatusPanel() {
        setOpaque(false);
        setPreferredSize(new Dimension(316, 210));
    }

    /** Hiện trạng thái mới cùng mô tả route đã soạn sẵn. */
    void showState(GameState newState, String newRouteText) {
        state = newState;
        routeText = newRouteText;
        // Hồi máu (hoặc ván mới) thì thanh cũ nhảy lên ngay, chỉ lúc mất máu mới tụt dần
        playerTrail = Math.max(playerTrail, playerRatio());
        survivorTrail = Math.max(survivorTrail, survivorRatio());
        trailTimer.start();
        repaint();
    }

    private double playerRatio() {
        return state.getPlayer().getHp() / (double) Player.MAX_HP;
    }

    private double survivorRatio() {
        return state.getSurvivor().getHp() / (double) Survivor.MAX_HP;
    }

    private void moveTrails() {
        playerTrail += (playerRatio() - playerTrail) * TRAIL_SPEED;
        survivorTrail += (survivorRatio() - survivorTrail) * TRAIL_SPEED;
        boolean arrived = playerTrail - playerRatio() < 0.005 && survivorTrail - survivorRatio() < 0.005;
        if (arrived) {
            trailTimer.stop();
        }
        repaint();
    }

    @Override
    public void removeNotify() {
        trailTimer.stop();
        super.removeNotify();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (state == null) {
            return;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        UiTheme.useSmoothDrawing(g);
        drawHeader(g);
        Survivor survivor = state.getSurvivor();
        String place = survivor.isRescued() ? "đi cùng bạn" : "chờ ở " + survivor.getLocation();
        drawPerson(g, 36, "PLAYER", "Bạn · " + state.getPlayer().getLocation(), UiTheme.PLAYER,
                state.getPlayer().getHp(), playerRatio(), playerTrail);
        drawPerson(g, 36 + CARD_HEIGHT + 6, "SURVIVOR", survivor.getName() + " · " + place, UiTheme.SURVIVOR,
                survivor.getHp(), survivorRatio(), survivorTrail);
        drawMission(g, 36 + 2 * (CARD_HEIGHT + 6));
        g.dispose();
    }

    private void drawHeader(Graphics2D g) {
        g.setFont(TITLE_FONT);
        g.setColor(UiTheme.TEXT);
        g.drawString("LAST ROUTE", 2, 22);
        String phase = phaseName(state.getPhase());
        g.setFont(NAME_FONT);
        int width = g.getFontMetrics().stringWidth(phase) + 20;
        Color color = phaseColor(state.getPhase());
        UiTheme.drawFrame(g, getWidth() - width - 1, 4, width, 22, UiTheme.alpha(color, 40), color);
        g.setColor(color);
        g.drawString(phase, getWidth() - width + 9, 20);
    }

    private void drawPerson(Graphics2D g, int y, String sheet, String name, Color color,
                            int hp, double ratio, double trail) {
        int w = getWidth();
        UiTheme.drawFrame(g, 0, y, w - 1, CARD_HEIGHT, UiTheme.PANEL_LIGHT, UiTheme.BORDER);
        g.setColor(color);
        g.fillRect(0, y + 12, 3, CARD_HEIGHT - 12);
        BufferedImage image = UiTheme.image("characters/" + sheet + ".png");
        if (image != null) { // ô đầu tiên, chỉ lấy phần đầu và vai làm chân dung
            int top = sheet.equals("SURVIVOR") ? 30 : 10; // tóc Mai dựng cao nên mặt nằm thấp hơn
            g.drawImage(image, 10, y + 5, 54, y + CARD_HEIGHT - 3, 74, top, 182, top + 108, null);
        }
        g.setFont(NAME_FONT);
        g.setColor(UiTheme.TEXT);
        g.drawString(name, 64, y + 20);
        String hpText = String.valueOf(hp);
        g.setColor(UiTheme.hpColor(ratio));
        g.drawString(hpText, w - 12 - g.getFontMetrics().stringWidth(hpText), y + 20);
        UiTheme.drawSegmentBar(g, 64, y + 30, w - 74, 11, ratio, trail, UiTheme.hpColor(ratio));
    }

    private void drawMission(Graphics2D g, int y) {
        drawLine(g, y + 18, "MỤC TIÊU", state.getObjective(), UiTheme.GOLD);
        drawLine(g, y + 40, "ROUTE", routeText, UiTheme.ACCENT);
    }

    private static void drawLine(Graphics2D g, int y, String label, String value, Color color) {
        g.setFont(SMALL_FONT);
        g.setColor(UiTheme.TEXT_DIM);
        g.drawString(label, 2, y);
        g.setFont(NAME_FONT);
        g.setColor(color);
        g.drawString(value, 72, y);
    }

    private static String phaseName(GamePhase phase) {
        switch (phase) {
            case PREPARING:
                return "TÌM KIẾM";
            case ESCORTING:
                return "HỘ TỐNG";
            case COMBAT:
                return "GIAO TRANH";
            case WON:
                return "CHIẾN THẮNG";
            default:
                return "THẤT BẠI";
        }
    }

    private static Color phaseColor(GamePhase phase) {
        switch (phase) {
            case ESCORTING:
                return UiTheme.GOLD;
            case COMBAT:
            case LOST:
                return UiTheme.RED;
            default:
                return UiTheme.ACCENT;
        }
    }
}
