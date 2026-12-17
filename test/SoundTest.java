import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.File;
import java.io.IOException;

/** Test các file âm thanh: có đủ và đúng định dạng mà GameSound đọc được. */
public final class SoundTest {

    private static final String[] FILES = {
        "click1", "gun1", "gun2", "gun3", "empty1", "slash1", "slash2", "slash3", "flesh1", "flesh2", "explosion1",
        "walker1", "walker2", "walker3", "walker4", "runner1", "runner2", "runner3", "runner4",
        "tank1", "tank2", "tank3", "zombie_hurt1", "zombie_hurt2", "zombie_hurt3",
        "zombie_death1", "zombie_death2", "zombie_death3", "city1"};

    private SoundTest() {
    }

    public static void run() {
        System.out.println("SoundTest");
        for (String name : FILES) {
            TestUtils.check("sound " + name, validSound("assets/game/sounds/" + name + ".wav"));
        }
    }

    private static boolean validSound(String path) {
        try (AudioInputStream in = AudioSystem.getAudioInputStream(new File(path))) {
            AudioFormat format = in.getFormat();
            return format.getChannels() == 1 && format.getSampleSizeInBits() == 16
                    && format.getSampleRate() == 44100 && in.getFrameLength() > 0;
        } catch (IOException | UnsupportedAudioFileException e) {
            return false;
        }
    }
}
