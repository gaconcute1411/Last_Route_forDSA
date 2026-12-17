package ui;

import model.Zombie;
import model.ZombieType;

import javax.imageio.ImageIO;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/** Bộ ảnh cố định dùng chung cho các trận. Không đọc file trong vòng vẽ. */
final class CombatArt {
    private final Map<String, BufferedImage> street = new HashMap<>();
    /** Ô ảnh zombie: người đứng cao 370 px, bàn chân ở (192, 436). */
    static final int FRAME_W = 384;
    static final int FRAME_H = 448;
    static final int BODY_H = 370;
    static final int FOOT_Y = 436;
    /** Thứ tự ảnh cho một chu kỳ bước: chân trái trước, rồi chân phải trước. Ba ảnh còn lại trùng tư thế. */
    private static final int[] WALK = {0, 4, 0, 7, 5, 7};
    private static final int FRAMES = 12;

    /** Mỗi loại zombie có 3 cỡ ảnh (1, 1/2, 1/4), mỗi cỡ 12 khung: 0-7 bước đi, 8-11 tấn công. */
    private final EnumMap<ZombieType, BufferedImage[][]> frames = new EnumMap<>(ZombieType.class);
    private final BufferedImage tintBuffer = new BufferedImage(FRAME_W, FRAME_H, BufferedImage.TYPE_INT_ARGB_PRE);
    final BufferedImage gunReady = load("weapons/gun_ready");
    final BufferedImage gunFired = load("weapons/gun_fired");
    final BufferedImage knife = load("weapons/knife");

    CombatArt() {
        for (char letter = 'A'; letter <= 'H'; letter++) {
            loadStreet("building_" + letter);
        }
        for (String name : new String[]{"StreetLights", "TrafficBarrier_1", "TrafficCone_1",
                "Vehicle_Pickup", "Vehicle_Truck", "car_police", "Pallet_Broken", "CinderBlock", "Container_Green"}) {
            loadStreet(name);
        }
        for (ZombieType type : ZombieType.values()) {
            BufferedImage sheet = load("zombies/" + type.name());
            if (sheet != null && sheet.getWidth() == 4 * FRAME_W && sheet.getHeight() == 3 * FRAME_H) {
                BufferedImage half = halfSize(sheet);
                frames.put(type, new BufferedImage[][]{cut(sheet), cut(half), cut(halfSize(half))});
            }
        }
    }

    private void loadStreet(String name) {
        street.put(name, load("street/" + name));
    }

    private static BufferedImage load(String name) {
        String path = "assets/game/" + name + ".png";
        URL url = CombatArt.class.getResource("/" + path);
        try {
            if (url != null) {
                return fastCopy(ImageIO.read(url));
            }
            return fastCopy(ImageIO.read(new File(path)));
        } catch (IOException error) {
            System.err.println("Không đọc được " + path + ". Dùng hình dự phòng.");
            return null;
        }
    }

    // Ảnh PNG nạp lên có định dạng vẽ chậm; chép sang định dạng Java2D vẽ nhanh nhất
    private static BufferedImage fastCopy(BufferedImage source) {
        BufferedImage copy = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = copy.createGraphics();
        g.drawImage(source, 0, 0, null);
        g.dispose();
        return copy;
    }

    BufferedImage street(String name) {
        return street.get(name);
    }

    private static BufferedImage[] cut(BufferedImage sheet) {
        int w = sheet.getWidth() / 4;
        int h = sheet.getHeight() / 3;
        BufferedImage[] poses = new BufferedImage[FRAMES];
        for (int i = 0; i < FRAMES; i++) {
            poses[i] = sheet.getSubimage(i % 4 * w, i / 4 * h, w, h);
        }
        return poses;
    }

    // Thu nhỏ sẵn để zombie ở xa không bị rạn hình
    private static BufferedImage halfSize(BufferedImage source) {
        int w = source.getWidth() / 2;
        int h = source.getHeight() / 2;
        BufferedImage half = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = half.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(source, 0, 0, w, h, null);
        g.dispose();
        return half;
    }

    /**
     * Chọn khung hình theo việc zombie đang làm.
     *
     * @param cooldown giây còn lại tới lần cắn kế tiếp, nhờ vậy tay vung xuống đúng lúc người chơi mất máu
     */
    static int frameFor(ZombieType type, Zombie.State state, double seconds, double cooldown) {
        if (state == Zombie.State.ATTACK) {
            if (cooldown > 1.2) {
                return 10; // vừa cắn: tay vung xuống
            }
            if (cooldown > 0.55) {
                return 11; // thu tay về
            }
            return cooldown > 0.2 ? 8 : 9; // giơ tay, rồi chồm tới
        }
        if (state == Zombie.State.DETECT) {
            return 11;
        }
        double fps = state == Zombie.State.IDLE ? 2 : 5;
        if (state == Zombie.State.CHASE && type != ZombieType.WALKER) {
            fps = type == ZombieType.RUNNER ? 11 : 4;
        }
        return WALK[(int) (seconds * fps) % WALK.length];
    }

    /** Khung hình ở cỡ gần nhất với chiều cao sẽ vẽ (pixel); null nếu thiếu file ảnh. */
    BufferedImage pose(ZombieType type, int frame, double pixelHeight) {
        BufferedImage[][] sizes = frames.get(type);
        if (sizes == null) {
            return null;
        }
        int size = 0;
        while (size < 2 && pixelHeight < BODY_H / Math.pow(2, size + 1)) {
            size++;
        }
        return sizes[size][frame];
    }

    /** Chỉ phủ màu lên pixel có hình. Dùng lại cùng vùng nhớ cho mỗi lần vẽ trên EDT. */
    BufferedImage tinted(BufferedImage frame, Color color, double strength) {
        if (strength <= 0) {
            return frame;
        }
        Graphics2D g = tintBuffer.createGraphics();
        g.setComposite(AlphaComposite.Src);
        g.drawImage(frame, 0, 0, null);
        g.setComposite(AlphaComposite.SrcAtop.derive((float) strength));
        g.setColor(color);
        g.fillRect(0, 0, frame.getWidth(), frame.getHeight());
        g.dispose();
        return tintBuffer.getSubimage(0, 0, frame.getWidth(), frame.getHeight());
    }
}
