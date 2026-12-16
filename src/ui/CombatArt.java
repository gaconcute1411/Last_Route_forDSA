package ui;

import model.ZombieType;

import javax.imageio.ImageIO;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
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
    private final EnumMap<ZombieType, BufferedImage[]> frames = new EnumMap<>(ZombieType.class);
    private final BufferedImage tintBuffer = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB_PRE);

    CombatArt() {
        for (char letter = 'A'; letter <= 'H'; letter++) {
            loadStreet("building_" + letter);
        }
        for (String name : new String[]{"StreetLights", "TrafficBarrier_1", "TrafficCone_1",
                "Vehicle_Pickup", "Vehicle_Truck", "car_police", "Pallet_Broken", "CinderBlock", "Container_Green"}) {
            loadStreet(name);
        }
        for (ZombieType type : ZombieType.values()) {
            BufferedImage sheet = load("characters/" + type.name());
            if (sheet != null && sheet.getWidth() == 2048 && sheet.getHeight() == 512) {
                BufferedImage[] poses = new BufferedImage[16];
                for (int i = 0; i < poses.length; i++) {
                    poses[i] = sheet.getSubimage(i % 8 * 256, i / 8 * 256, 256, 256);
                }
                frames.put(type, poses);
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
                return ImageIO.read(url);
            }
            return ImageIO.read(new File(path));
        } catch (IOException error) {
            System.err.println("Không đọc được " + path + ". Dùng hình dự phòng.");
            return null;
        }
    }

    BufferedImage street(String name) {
        return street.get(name);
    }

    BufferedImage pose(ZombieType type, boolean moving, double seconds) {
        BufferedImage[] poses = frames.get(type);
        if (poses == null) {
            return null;
        }
        int fps = 8;
        if (moving) {
            fps = type == ZombieType.RUNNER ? 12 : 6;
        }
        int column = (int) (seconds * fps) % 8;
        return poses[(moving ? 8 : 0) + column];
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
        g.fillRect(0, 0, 256, 256);
        g.dispose();
        return tintBuffer;
    }
}
