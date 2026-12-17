import graph.SampleMaps;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/** Kiểm tra PNG bàn giao cho Map UI và CombatPanel mà không mở cửa sổ. */
public final class SpriteTest {
    private SpriteTest() {
    }

    /** Mỗi ô cần có hình và viền trong suốt để không bị cắt khi vẽ. */
    public static void run() {
        System.out.println("SpriteTest");
        for (String name : SampleMaps.createCity().getNodeNames()) {
            TestUtils.check("location " + name, validSheet("locations/" + name, 128, 1, 1));
        }
        for (String name : new String[]{"WALKER", "RUNNER", "TANK", "SURVIVOR", "PLAYER"}) {
            TestUtils.check("character " + name, validSheet("characters/" + name, 256, 8, 2));
        }
        for (String name : new String[]{"WALKER", "RUNNER", "TANK"}) {
            TestUtils.check("combat zombie " + name, validSheet("zombies/" + name, 384, 448, 4, 3));
        }
        for (char letter = 'A'; letter <= 'H'; letter++) {
            checkStreet("building_" + letter);
        }
        for (String name : new String[]{"StreetLights", "TrafficBarrier_1", "TrafficCone_1", "Vehicle_Pickup",
                "Vehicle_Truck", "car_police", "Pallet_Broken", "CinderBlock", "Container_Green"}) {
            checkStreet(name);
        }
    }

    private static void checkStreet(String name) {
        BufferedImage sprite = null;
        try {
            sprite = ImageIO.read(new File("assets/game/street/" + name + ".png"));
        } catch (IOException error) {
            System.out.println(error.getMessage());
        }
        TestUtils.check("street " + name, sprite != null && sprite.getWidth() > 1 && sprite.getHeight() > 1);
    }

    private static boolean validSheet(String name, int size, int columns, int rows) {
        return validSheet(name, size, size, columns, rows);
    }

    private static boolean validSheet(String name, int width, int height, int columns, int rows) {
        try {
            BufferedImage image = ImageIO.read(new File("assets/game/" + name + ".png"));
            if (image == null || image.getWidth() != columns * width || image.getHeight() != rows * height) {
                return false;
            }
            for (int y = 0; y < rows; y++) {
                for (int x = 0; x < columns; x++) {
                    if (!validFrame(image.getSubimage(x * width, y * height, width, height))) {
                        return false;
                    }
                }
            }
            return true;
        } catch (IOException error) {
            System.out.println(name + " " + error.getMessage());
            return false;
        }
    }

    private static boolean validFrame(BufferedImage frame) {
        boolean visible = false;
        int width = frame.getWidth();
        int height = frame.getHeight();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if ((frame.getRGB(x, y) >>> 24) != 0) {
                    if (x == 0 || y == 0 || x == width - 1 || y == height - 1) {
                        return false;
                    }
                    visible = true;
                }
            }
        }
        return visible;
    }
}
