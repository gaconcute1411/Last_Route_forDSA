package ui;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Hiệu ứng khi bắn: chớp lửa vàng, tia lửa, khói ở đầu nòng và vỏ đạn văng ra. Chỉ để nhìn.
 *
 * <p>Toạ độ tính theo màn hình cao 600, gốc (0, 0) là đầu nòng lúc súng đứng yên.
 */
final class MuzzleFx {

    private static final double FLASH_MS = 90;
    private static final int SMOKE = 0;
    private static final int SPARK = 1;
    private static final int SHELL = 2;

    /** Một hạt khói, tia lửa hoặc vỏ đạn. Vận tốc tính theo đơn vị/giây. */
    private static final class Particle {
        int kind;
        double x;
        double y;
        double vx;
        double vy;
        double age;
        double life;
        double size;
    }

    private final List<Particle> particles = new ArrayList<>();
    private final Random random = new Random(99);
    private final BufferedImage smoke = makeSmoke();
    private double flashMs;
    private double flashTurn;

    /** Gọi đúng lúc viên đạn rời nòng. */
    void fire() {
        flashMs = FLASH_MS;
        flashTurn = random.nextDouble() * Math.PI;
        for (int i = 0; i < 16; i++) {
            add(SMOKE, between(-10, 10), between(-30, 4), between(-85, 85), between(-210, -30),
                    between(450, 1300), between(12, 30));
        }
        for (int i = 0; i < 14; i++) {
            double angle = between(0, Math.PI * 2);
            double speed = between(160, 420);
            add(SPARK, 0, 0, Math.cos(angle) * speed, Math.sin(angle) * speed - 60, between(110, 260), between(1.5, 3));
        }
        // vỏ đạn bật ra từ khe bên phải, thấp hơn đầu nòng
        add(SHELL, 14, 58, between(190, 270), between(-330, -260), 700, between(8, 10));
    }

    void update(double ms) {
        flashMs = Math.max(0, flashMs - ms);
        double dt = ms / 1000;
        for (Particle p : particles) {
            p.age += ms;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            if (p.kind == SMOKE) { // khói chậm dần rồi lơ lửng
                p.vx *= 0.97;
                p.vy *= 0.97;
            } else {
                p.vy += (p.kind == SHELL ? 1100 : 500) * dt;
            }
        }
        particles.removeIf(p -> p.age >= p.life);
    }

    /** Vỏ đạn bay phía sau súng nên vẽ trước, các phần còn lại vẽ sau súng. */
    void drawShells(Graphics2D g) {
        for (Particle p : particles) {
            if (p.kind == SHELL) {
                AffineTransform old = g.getTransform();
                g.translate(p.x, p.y);
                g.rotate(p.age / 45);
                g.setColor(new Color(214, 160, 60));
                g.fill(new RoundRectangle2D.Double(-p.size / 2, -2, p.size, 4.5, 2, 2));
                g.setColor(new Color(255, 226, 150));
                g.fill(new RoundRectangle2D.Double(-p.size / 2, -2, p.size, 1.6, 1, 1));
                g.setTransform(old);
            }
        }
    }

    void draw(Graphics2D g) {
        drawSmoke(g);
        if (flashMs > 0) {
            drawFlash(g, flashMs / FLASH_MS);
        }
        for (Particle p : particles) {
            if (p.kind == SPARK) {
                double left = 1 - p.age / p.life;
                g.setColor(new Color(255, 200 + (int) (40 * left), 90, (int) (255 * left)));
                g.setStroke(new BasicStroke((float) p.size, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Double(p.x, p.y, p.x - p.vx * 0.03, p.y - p.vy * 0.03));
            }
        }
    }

    private void drawSmoke(Graphics2D g) {
        Composite old = g.getComposite();
        for (Particle p : particles) {
            if (p.kind == SMOKE) {
                double progress = p.age / p.life;
                double radius = p.size * (1 + 2.6 * progress);
                g.setComposite(AlphaComposite.SrcOver.derive((float) (0.38 * (1 - progress))));
                g.drawImage(smoke, (int) (p.x - radius), (int) (p.y - radius), (int) (2 * radius), (int) (2 * radius), null);
            }
        }
        g.setComposite(old);
    }

    private void drawFlash(Graphics2D g, double power) {
        float glow = (float) (90 + 60 * power);
        g.setPaint(new RadialGradientPaint(0, 0, glow, new float[]{0f, 0.35f, 1f}, new Color[]{
                new Color(255, 225, 140, (int) (230 * power)), new Color(255, 170, 50, (int) (120 * power)),
                new Color(255, 130, 20, 0)}));
        g.fill(new Ellipse2D.Double(-glow, -glow, 2 * glow, 2 * glow));
        g.setColor(new Color(255, 178, 40, (int) (235 * power)));
        g.fill(star(62 * power + 18, 0.30, 7));
        g.setColor(new Color(255, 232, 130, (int) (245 * power)));
        g.fill(star(38 * power + 12, 0.38, 7));
        g.setColor(new Color(255, 255, 240, (int) (255 * power)));
        g.fill(new Ellipse2D.Double(-11, -11, 22, 22));
    }

    // Ngôi sao có cánh dài ngắn xen kẽ, mỗi phát xoay một góc khác nhau
    private Path2D star(double radius, double inner, int spikes) {
        Path2D.Double path = new Path2D.Double();
        for (int i = 0; i < spikes * 2; i++) {
            double angle = flashTurn + i * Math.PI / spikes;
            double r = i % 2 == 1 ? radius * inner : radius * (i % 4 == 0 ? 1 : 0.62);
            if (i == 0) {
                path.moveTo(Math.cos(angle) * r, Math.sin(angle) * r);
            } else {
                path.lineTo(Math.cos(angle) * r, Math.sin(angle) * r);
            }
        }
        path.closePath();
        return path;
    }

    private void add(int kind, double x, double y, double vx, double vy, double life, double size) {
        Particle p = new Particle();
        p.kind = kind;
        p.x = x;
        p.y = y;
        p.vx = vx;
        p.vy = vy;
        p.life = life;
        p.size = size;
        particles.add(p);
    }

    private double between(double min, double max) {
        return min + random.nextDouble() * (max - min);
    }

    private static BufferedImage makeSmoke() {
        BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = image.createGraphics();
        g.setPaint(new RadialGradientPaint(32, 32, 32, new float[]{0f, 0.5f, 1f}, new Color[]{
                new Color(215, 210, 205, 200), new Color(190, 186, 184, 90), new Color(180, 176, 176, 0)}));
        g.fillRect(0, 0, 64, 64);
        g.dispose();
        return image;
    }
}
