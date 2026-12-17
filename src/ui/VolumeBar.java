package ui;

import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/** Thanh chỉnh âm lượng: kéo hoặc lăn chuột để đổi, bấm hình cái loa để tắt/bật tiếng. */
final class VolumeBar extends JComponent {

    private static final long serialVersionUID = 1L;
    private static final int SPEAKER_WIDTH = 38;
    private static final int RIGHT_GAP = 14;
    private static final int WHEEL_STEP = 5;

    private boolean dragging;

    VolumeBar() {
        setPreferredSize(new Dimension(140, 40));
        setToolTipText("Kéo để chỉnh âm lượng, bấm cái loa để tắt/bật tiếng");
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                press(event.getX());
            }

            @Override
            public void mouseDragged(MouseEvent event) {
                if (dragging) {
                    change(volumeAt(event.getX()));
                }
            }

            @Override
            public void mouseReleased(MouseEvent event) {
                if (dragging) {
                    GameSound.play(GameSound.Sound.CLICK, 0.8); // nghe thử mức vừa chọn
                }
                dragging = false;
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent event) {
                change(GameSound.getVolume() - event.getWheelRotation() * WHEEL_STEP);
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(mouse);
    }

    private void press(int x) {
        if (x < SPEAKER_WIDTH) {
            GameSound.setMuted(!GameSound.isMuted());
            repaint();
        } else {
            dragging = true;
            change(volumeAt(x));
        }
    }

    private void change(int volume) {
        GameSound.setVolume(volume);
        repaint();
    }

    private int volumeAt(int x) {
        int width = getWidth() - SPEAKER_WIDTH - RIGHT_GAP;
        return (int) Math.round(100.0 * (x - SPEAKER_WIDTH) / Math.max(1, width));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        UiTheme.useSmoothDrawing(g);
        boolean silent = GameSound.isMuted() || GameSound.getVolume() == 0;
        UiTheme.drawFrame(g, 0, 0, getWidth() - 1, getHeight() - 2, UiTheme.PANEL_LIGHT, UiTheme.BORDER);
        drawSpeaker(g, 12, getHeight() / 2.0 - 1, silent);

        int width = getWidth() - SPEAKER_WIDTH - RIGHT_GAP;
        double filled = width * GameSound.getVolume() / 100.0;
        g.setFont(UiTheme.font(Font.BOLD, 12));
        g.setColor(silent ? UiTheme.TEXT_DIM : UiTheme.TEXT);
        g.drawString(silent ? "Tắt tiếng" : "Tiếng " + GameSound.getVolume() + "%", SPEAKER_WIDTH, 16);
        double y = getHeight() - 14;
        g.setColor(UiTheme.BORDER);
        g.fill(new RoundRectangle2D.Double(SPEAKER_WIDTH, y - 2, width, 4, 4, 4));
        g.setColor(silent ? UiTheme.TEXT_DIM : UiTheme.ACCENT);
        g.fill(new RoundRectangle2D.Double(SPEAKER_WIDTH, y - 2, filled, 4, 4, 4));
        g.fill(new Ellipse2D.Double(SPEAKER_WIDTH + filled - 6, y - 6, 12, 12));
        g.dispose();
    }

    private static void drawSpeaker(Graphics2D g, double x, double y, boolean silent) {
        g.setColor(silent ? UiTheme.TEXT_DIM : UiTheme.ACCENT);
        Path2D.Double box = new Path2D.Double();
        box.moveTo(x, y - 3);
        box.lineTo(x + 4, y - 3);
        box.lineTo(x + 9, y - 8);
        box.lineTo(x + 9, y + 8);
        box.lineTo(x + 4, y + 3);
        box.lineTo(x, y + 3);
        box.closePath();
        g.fill(box);
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (silent) {
            g.draw(new Line2D.Double(x + 12, y - 3, x + 18, y + 3));
            g.draw(new Line2D.Double(x + 18, y - 3, x + 12, y + 3));
        } else {
            g.draw(new Arc2D.Double(x + 7, y - 4, 8, 8, -50, 100, Arc2D.OPEN));
            g.draw(new Arc2D.Double(x + 4, y - 8, 16, 16, -50, 100, Arc2D.OPEN));
        }
    }
}
