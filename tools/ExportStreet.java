import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/** Tách góc nhìn từ bảng model, cắt lề trong suốt và đưa về ánh sáng chiều tối. */
public class ExportStreet {
    /** Chạy từ gốc dự án bằng java tools/ExportStreet.java. */
    public static void main(String[] args) throws IOException {
        new File("assets/game/street").mkdirs();
        for (char letter = 'A'; letter <= 'H'; letter++) {
            export("building_" + letter, 1);
        }
        export("StreetLights", 2);
        export("TrafficBarrier_1", 1);
        export("TrafficCone_1", 1);
        export("Vehicle_Pickup", 3);
        export("Vehicle_Truck", 1);
        export("car_police", 1);
        export("Pallet_Broken", 0);
        export("CinderBlock", 0);
        export("Container_Green", 1);
    }

    private static void export(String name, int view) throws IOException {
        BufferedImage sheet = ImageIO.read(new File("assets/references/views/" + name + ".png"));
        int size = sheet.getHeight();
        BufferedImage image = sheet.getSubimage(view * size, 0, size, size);
        int left = size, right = 0, top = size, bottom = 0;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int pixel = image.getRGB(x, y);
                if ((pixel >>> 24) == 0) {
                    continue;
                }
                left = Math.min(left, x);
                right = Math.max(right, x);
                top = Math.min(top, y);
                bottom = Math.max(bottom, y);
                image.setRGB(x, y, dusk(pixel, name.startsWith("building_")));
            }
        }
        if (name.startsWith("building_")) {
            int mid = (top + bottom) / 2;
            while (left < right && image.getRGB(left, mid) == 0) left++;
            while (right > left && image.getRGB(right, mid) == 0) right--;
        }
        BufferedImage sprite = image.getSubimage(left, top, right - left + 1, bottom - top + 1);
        ImageIO.write(sprite, "png", new File("assets/game/street/" + name + ".png"));
    }

    private static int dusk(int rgb, boolean wall) {
        double exposure = wall ? 0.47 : 0.69;
        int r = 8 + (int) (((rgb >> 16) & 255) * exposure);
        int g = 10 + (int) (((rgb >> 8) & 255) * exposure);
        int b = 21 + (int) ((rgb & 255) * exposure);
        return 0xff000000 | (r << 16) | (g << 8) | b;
    }
}
