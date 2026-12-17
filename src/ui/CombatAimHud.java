package ui;

import combat.CombatEncounter;
import combat.CombatEngine;
import model.Zombie;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.util.List;
import java.util.Locale;

/**
 * Phần HUD trả lời câu hỏi "đòn này có trúng không?": radar khoảng cách và bảng vũ khí.
 *
 * <p>Mục tiêu, tầm và sát thương đều hỏi {@link CombatEngine}, không chép lại luật ở đây,
 * nên khi engine đổi số thì màn hình tự đúng theo.
 */
final class CombatAimHud {

    /** Một zombie trên radar: hướng (radian, 0 = thẳng trước mặt) và khoảng cách (mét). */
    record Blip(Zombie zombie, double bearing) {
    }

    private static final double RADAR_RANGE_M = 20;

    private CombatAimHud() {
    }

    /** Làm tròn LÊN 0,1 m: zombie ở 2,53 m hiện 2.6 chứ không hiện 2.5 như thể đã vào tầm dao. */
    static String meters(double distance) {
        return String.format(Locale.ROOT, "%.1f m", Math.ceil(distance * 10 - 1e-6) / 10);
    }

    /**
     * Radar nhìn từ trên xuống: người chơi ở giữa cạnh dưới, phía trước là hướng lên.
     * Vòng xanh là tầm dao; chấm có viền vàng là con súng sẽ bắn trúng.
     *
     * @param target zombie súng đang ngắm, {@code null} nếu không có
     */
    static void drawRadar(Graphics2D g, double x, double y, double w, double h, double u,
                          List<Blip> blips, Zombie target, double knifeRange) {
        UiTheme.drawFrame(g, x, y, w, h, UiTheme.PANEL_GLASS, UiTheme.BORDER);
        double centerX = x + w / 2;
        double centerY = y + h - 12 * u;
        double scale = (h - 34 * u) / RADAR_RANGE_M;
        Shape oldClip = g.getClip();
        g.clip(UiTheme.cutCorner(x, y, w, h, 10));
        g.setStroke(new BasicStroke((float) Math.max(1, u)));
        for (int meters = 5; meters <= RADAR_RANGE_M; meters += 5) {
            double r = meters * scale;
            g.setColor(UiTheme.BORDER);
            g.draw(new Arc2D.Double(centerX - r, centerY - r, 2 * r, 2 * r, 0, 180, Arc2D.OPEN));
        }
        double knife = knifeRange * scale;
        g.setColor(UiTheme.alpha(UiTheme.ACCENT, 90));
        g.fill(new Arc2D.Double(centerX - knife, centerY - knife, 2 * knife, 2 * knife, 0, 180, Arc2D.PIE));
        for (Blip blip : blips) {
            drawBlip(g, blip, target, centerX, centerY, scale, u);
        }
        g.setColor(UiTheme.PLAYER);
        g.fill(new Ellipse2D.Double(centerX - 4 * u, centerY - 4 * u, 8 * u, 8 * u));
        g.setClip(oldClip);
        drawText(g, "RADAR", x + 14 * u, y + 17 * u, 11 * u, UiTheme.TEXT_DIM);
        String range = "20 m";
        drawText(g, range, x + w - 12 * u - width(g, range), y + 17 * u, 11 * u, UiTheme.TEXT_DIM);
    }

    private static void drawBlip(Graphics2D g, Blip blip, Zombie target, double centerX, double centerY,
                                 double scale, double u) {
        double r = Math.min(RADAR_RANGE_M, blip.zombie().getDistanceToPlayer()) * scale;
        double px = centerX + r * Math.sin(blip.bearing());
        double py = centerY - r * Math.cos(blip.bearing());
        boolean isTarget = target != null && target.getId() == blip.zombie().getId();
        double size = isTarget ? 5 * u : 4 * u;
        g.setColor(UiTheme.RED);
        g.fill(new Ellipse2D.Double(px - size, py - size, 2 * size, 2 * size));
        if (isTarget) {
            g.setColor(UiTheme.GOLD);
            g.draw(new Ellipse2D.Double(px - size - 3 * u, py - size - 3 * u, 2 * size + 6 * u, 2 * size + 6 * u));
        }
    }

    /** Hai dòng súng và dao: có trúng không, trúng ai, mất bao nhiêu máu, còn thiếu bao xa. */
    static void drawWeapons(Graphics2D g, double x, double y, double w, double h, double u,
                            CombatEngine engine, CombatEncounter encounter) {
        Zombie gunTarget = engine.findShootTarget(encounter);
        Zombie knifeTarget = engine.findKnifeTarget(encounter);
        Zombie nearest = engine.findNearestZombie(encounter);
        UiTheme.drawFrame(g, x, y, w, h, UiTheme.PANEL_GLASS,
                knifeTarget != null ? UiTheme.ACCENT : UiTheme.BORDER);

        String gunText = "đưa dấu + vào zombie";
        boolean gunHits = false;
        if (encounter.getAmmoCount() <= 0) {
            gunText = "hết đạn";
        } else if (gunTarget != null) {
            gunHits = true;
            gunText = "TRÚNG  -" + engine.getShootDamage() + "  (" + meters(gunTarget.getDistanceToPlayer()) + ")";
        }
        drawWeaponLine(g, x, y + 24 * u, w, u, "1  SÚNG", gunText, gunHits,
                encounter.getShootCooldownMs() <= 0);

        String knifeText = "không có mục tiêu";
        if (knifeTarget != null) {
            knifeText = "TRÚNG  -" + engine.getKnifeDamage() + "  ("
                    + meters(knifeTarget.getDistanceToPlayer()) + ")";
        } else if (nearest != null) {
            knifeText = "còn xa " + meters(nearest.getDistanceToPlayer() - engine.getKnifeRange());
        }
        drawWeaponLine(g, x, y + 48 * u, w, u, "2  DAO", knifeText, knifeTarget != null,
                encounter.getKnifeCooldownMs() <= 0);
        String moveText = String.format(Locale.ROOT, "đã tiến %.1f / %.0f m",
                encounter.getPlayerAdvance(), engine.getMaxAdvance());
        drawWeaponLine(g, x, y + 72 * u, w, u, "W/S  BƯỚC", moveText, encounter.getMoveDirection() != 0, true);
    }

    // Đèn xanh: bấm bây giờ là trúng; vàng: đang hồi chiêu; xám: chưa đánh được
    private static void drawWeaponLine(Graphics2D g, double x, double y, double w, double u,
                                       String name, String result, boolean hits, boolean ready) {
        Color color = UiTheme.BLOCKED;
        if (hits) {
            color = ready ? UiTheme.ACCENT : UiTheme.DANGER;
        }
        g.setColor(color);
        g.fill(new Ellipse2D.Double(x + 12 * u, y - 9 * u, 9 * u, 9 * u));
        drawText(g, name, x + 28 * u, y, 12 * u, UiTheme.TEXT_DIM);
        drawText(g, result, x + 118 * u, y, 13 * u, hits ? UiTheme.TEXT : UiTheme.TEXT_DIM);
    }

    /** Dấu + ở tâm ngắm. Xám: đánh bây giờ không trúng ai; có màu kèm chấm giữa: sẽ trúng. */
    static void drawCrosshair(Graphics2D g, double x, double y, double u, boolean hits, double recoil) {
        double gap = 5 + 9 * recoil; // súng giật thì dấu + nở ra rồi khép lại
        Color color = hits ? UiTheme.ACCENT : UiTheme.TEXT;
        for (int pass = 0; pass < 2; pass++) { // nét đen dày làm viền, rồi nét màu
            g.setStroke(new BasicStroke((float) ((pass == 0 ? 5 : 2.4) * u)));
            g.setColor(pass == 0 ? new Color(0, 0, 0, 170) : color);
            for (int side = -1; side <= 1; side += 2) {
                g.draw(new Line2D.Double(x + side * gap * u, y, x + side * (gap + 10) * u, y));
                g.draw(new Line2D.Double(x, y + side * gap * u, x, y + side * (gap + 10) * u));
            }
        }
        if (hits) {
            g.fill(new Ellipse2D.Double(x - 2.5 * u, y - 2.5 * u, 5 * u, 5 * u));
        }
    }

    private static int width(Graphics2D g, String text) {
        FontMetrics metrics = g.getFontMetrics();
        return metrics.stringWidth(text);
    }

    private static void drawText(Graphics2D g, String text, double x, double y, double size, Color color) {
        g.setFont(UiTheme.font(Font.BOLD, (int) Math.max(9, Math.round(size))));
        g.setColor(color);
        g.drawString(text, (float) x, (float) y);
    }
}
