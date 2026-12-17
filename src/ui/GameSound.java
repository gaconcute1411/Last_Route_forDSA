package ui;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.prefs.Preferences;

/**
 * Âm thanh của game. Một luồng phụ trộn mọi tiếng đang kêu rồi đưa ra loa, nên giao diện không phải chờ.
 *
 * <p>Chỉ kêu sau khi gọi {@link #enable()} lúc mở game; test không gọi nên luôn im lặng. Máy không có
 * loa hoặc thiếu file thì game vẫn chạy bình thường, chỉ là không có tiếng.
 */
final class GameSound {

    /** Một loại tiếng: tên file trong assets/game/sounds và số bản khác nhau để nghe không lặp. */
    enum Sound {
        CLICK("click", 1), GUN("gun", 3), EMPTY("empty", 1), SLASH("slash", 3), FLESH("flesh", 2),
        EXPLOSION("explosion", 1), WALKER("walker", 4), RUNNER("runner", 4), TANK("tank", 3),
        ZOMBIE_HURT("zombie_hurt", 3), ZOMBIE_DEATH("zombie_death", 3), CITY("city", 1);

        final String file;
        final int variants;

        Sound(String file, int variants) {
            this.file = file;
            this.variants = variants;
        }
    }

    static final int RATE = 44100;
    private static final int BLOCK = 441; // 10 ms
    private static final int MAX_VOICES = 24;
    /** Ở mức này các tiếng to đúng như file gốc; kéo lên nữa thì to hơn. */
    private static final int DEFAULT_VOLUME = 80;
    private static final String VOLUME_KEY = "volume";
    private static final Preferences SAVED = Preferences.userRoot().node("lastroute");

    /** Một tiếng đang kêu. */
    private static final class Voice {
        float[] samples;
        double position;
        double speed;
        double left;
        double right;
        boolean loop;
    }

    private static final Map<Sound, float[][]> SAMPLES = new EnumMap<>(Sound.class);
    private static final List<Voice> VOICES = new ArrayList<>();
    private static final Random RANDOM = new Random();
    private static boolean enabled;
    private static boolean muted;
    /** Âm lượng chung, từ 0 tới 100. */
    private static int volume = DEFAULT_VOLUME;
    /** Lớn hơn 0 khi đang cần tiếng thành phố, kể cả lúc file chưa nạp xong. */
    private static double cityVolume;

    private GameSound() {
    }

    /** Nạp file và mở loa trên luồng phụ. Gọi một lần khi mở game. */
    static synchronized void enable() {
        if (!enabled) {
            enabled = true;
            volume = Math.max(0, Math.min(100, SAVED.getInt(VOLUME_KEY, DEFAULT_VOLUME)));
            Thread thread = new Thread(GameSound::run, "game-sound");
            thread.setDaemon(true);
            thread.start();
        }
    }

    static synchronized boolean isMuted() {
        return muted;
    }

    static synchronized void setMuted(boolean value) {
        muted = value;
    }

    static synchronized int getVolume() {
        return volume;
    }

    /** Đổi âm lượng (ngoài 0..100 thì kéo về biên), tự bật tiếng lại và nhớ cho lần mở game sau. */
    static synchronized void setVolume(int value) {
        volume = Math.max(0, Math.min(100, value));
        muted = false;
        if (enabled) {
            SAVED.putInt(VOLUME_KEY, volume);
        }
    }

    static void play(Sound sound, double volume) {
        play(sound, volume, 0);
    }

    /**
     * @param volume 0 là im lặng, 1 là to như file gốc
     * @param pan    -1 là hẳn bên trái, 0 là giữa, 1 là hẳn bên phải
     */
    static synchronized void play(Sound sound, double volume, double pan) {
        float[][] variants = SAMPLES.get(sound);
        if (variants == null || VOICES.size() >= MAX_VOICES) {
            return;
        }
        float[] samples = variants[RANDOM.nextInt(variants.length)];
        double speed = sound == Sound.CLICK ? 1 : 0.94 + RANDOM.nextDouble() * 0.12; // đổi cao độ chút xíu
        VOICES.add(newVoice(samples, 0, speed, volume, pan));
    }

    /** Bật tiếng thành phố lặp mãi: hai bản lệch nhau nửa vòng ở hai tai để nghe rộng. */
    static synchronized void startCity(double volume) {
        stopCity();
        cityVolume = volume;
        float[][] city = SAMPLES.get(Sound.CITY);
        if (city != null) {
            for (int side = -1; side <= 1; side += 2) {
                int start = side < 0 ? 0 : city[0].length / 2;
                Voice voice = newVoice(city[0], start, 1, volume, side * 0.7);
                voice.loop = true;
                VOICES.add(voice);
            }
        }
    }

    static synchronized void stopCity() {
        cityVolume = 0;
        VOICES.removeIf(voice -> voice.loop);
    }

    private static Voice newVoice(float[] samples, double start, double speed, double volume, double pan) {
        Voice voice = new Voice();
        voice.samples = samples;
        voice.position = start;
        voice.speed = speed;
        double side = Math.max(-1, Math.min(1, pan));
        voice.left = volume * Math.min(1, 1 - side);
        voice.right = volume * Math.min(1, 1 + side);
        return voice;
    }

    // =====================================================================
    //  Luồng phát tiếng
    // =====================================================================

    private static void run() {
        AudioFormat format = new AudioFormat(RATE, 16, 2, true, false);
        try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
            line.open(format, BLOCK * 4 * 6); // đệm 60 ms: đủ mượt mà vẫn kêu ngay khi bấm
            line.start();
            loadAll();
            byte[] out = new byte[BLOCK * 4];
            while (true) {
                mix(out);
                line.write(out, 0, out.length);
            }
        } catch (LineUnavailableException | IllegalArgumentException e) {
            System.err.println("Không mở được loa, game chạy không tiếng: " + e.getMessage());
        }
    }

    private static void loadAll() {
        for (Sound sound : Sound.values()) {
            List<float[]> variants = new ArrayList<>();
            for (int i = 1; i <= sound.variants; i++) {
                float[] samples = load(sound.file + i);
                if (samples != null) {
                    variants.add(samples);
                }
            }
            if (!variants.isEmpty()) {
                synchronized (GameSound.class) {
                    SAMPLES.put(sound, variants.toArray(new float[0][]));
                    if (sound == Sound.CITY && cityVolume > 0) {
                        startCity(cityVolume);
                    }
                }
            }
        }
    }

    /** Đọc file WAV mono 16 bit, 44100 Hz; null nếu thiếu file hoặc sai định dạng. */
    static float[] load(String name) {
        String path = "assets/game/sounds/" + name + ".wav";
        URL url = GameSound.class.getResource("/" + path);
        try (AudioInputStream in = url != null ? AudioSystem.getAudioInputStream(url)
                : AudioSystem.getAudioInputStream(new File(path))) {
            AudioFormat format = in.getFormat();
            if (format.getChannels() != 1 || format.getSampleSizeInBits() != 16 || format.getSampleRate() != RATE) {
                return null;
            }
            byte[] bytes = in.readAllBytes();
            float[] samples = new float[bytes.length / 2];
            for (int i = 0; i < samples.length; i++) {
                samples[i] = (short) (bytes[2 * i] & 0xFF | bytes[2 * i + 1] << 8) / 32768f;
            }
            return samples;
        } catch (IOException | UnsupportedAudioFileException e) {
            return null;
        }
    }

    // Cộng mọi tiếng đang kêu vào một khối 10 ms, 16 bit, hai tai
    private static synchronized void mix(byte[] out) {
        double[] left = new double[BLOCK];
        double[] right = new double[BLOCK];
        for (Iterator<Voice> it = VOICES.iterator(); it.hasNext();) {
            if (!addVoice(it.next(), left, right)) {
                it.remove();
            }
        }
        // Bình phương vì tai người nghe độ to không theo đường thẳng
        double level = (double) volume / DEFAULT_VOLUME;
        double gain = muted ? 0 : level * level;
        for (int i = 0; i < BLOCK; i++) {
            putSample(out, 4 * i, left[i] * gain);
            putSample(out, 4 * i + 2, right[i] * gain);
        }
    }

    /** @return false khi tiếng này đã kêu hết */
    private static boolean addVoice(Voice voice, double[] left, double[] right) {
        int length = voice.samples.length;
        for (int i = 0; i < BLOCK; i++) {
            if (voice.position >= length) {
                if (!voice.loop) {
                    return false;
                }
                voice.position -= length;
            }
            double value = voice.samples[(int) voice.position];
            left[i] += value * voice.left;
            right[i] += value * voice.right;
            voice.position += voice.speed;
        }
        return true;
    }

    private static void putSample(byte[] out, int at, double value) {
        // tanh nén nhẹ khi nhiều tiếng chồng nhau, tránh rè loa
        int sample = (int) (Math.tanh(value) * 32767);
        out[at] = (byte) sample;
        out[at + 1] = (byte) (sample >> 8);
    }
}
