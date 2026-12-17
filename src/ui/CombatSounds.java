package ui;

import model.Zombie;
import model.ZombieType;
import ui.GameSound.Sound;

import java.util.List;
import java.util.Random;

/** Chọn tiếng cho từng việc trong trận: càng gần càng to, zombie ở bên nào thì nghe ở bên đó. */
final class CombatSounds {

    private static final double CITY_VOLUME = 0.55;

    private final Random random = new Random();
    private double nextGroanMs = 600;

    /** Cứ vài giây một con rên; đông zombie thì rên dày hơn. */
    void update(double ms, List<Zombie> zombies, double yaw, BearingFinder finder) {
        nextGroanMs -= ms;
        if (nextGroanMs > 0 || zombies.isEmpty()) {
            return;
        }
        Zombie zombie = zombies.get(random.nextInt(zombies.size()));
        groan(zombie, finder.bearing(zombie) - yaw, 0.75);
        nextGroanMs = (1400 + random.nextInt(1800)) / Math.sqrt(zombies.size());
    }

    void startCity() {
        GameSound.startCity(CITY_VOLUME);
    }

    void stopCity() {
        GameSound.stopCity();
    }

    void shoot() {
        GameSound.play(Sound.GUN, 0.95);
    }

    void emptyGun() {
        GameSound.play(Sound.EMPTY, 0.7);
    }

    void swapWeapon() {
        GameSound.play(Sound.EMPTY, 0.35);
    }

    void slash() {
        GameSound.play(Sound.SLASH, 0.8);
    }

    void explode() {
        GameSound.play(Sound.EXPLOSION, 1);
    }

    /** Zombie mất máu: tiếng trúng thịt và tiếng gào đau. */
    void zombieHurt(Zombie zombie, double angle) {
        double volume = volumeAt(zombie.getDistanceToPlayer());
        GameSound.play(Sound.FLESH, 0.8 * volume, pan(angle));
        GameSound.play(Sound.ZOMBIE_HURT, 0.7 * volume, pan(angle));
    }

    void zombieDies() {
        GameSound.play(Sound.ZOMBIE_DEATH, 0.8);
    }

    /** Người chơi bị cắn. */
    void bite(Zombie zombie, double angle) {
        GameSound.play(Sound.FLESH, 1);
        if (zombie != null) {
            groan(zombie, angle, 1);
        }
    }

    private static void groan(Zombie zombie, double angle, double volume) {
        GameSound.play(voiceOf(zombie.getType()), volume * volumeAt(zombie.getDistanceToPlayer()), pan(angle));
    }

    private static Sound voiceOf(ZombieType type) {
        switch (type) {
            case RUNNER:
                return Sound.RUNNER;
            case TANK:
                return Sound.TANK;
            default:
                return Sound.WALKER;
        }
    }

    /** 1 khi sát mặt, giảm còn khoảng 0,3 ở 14 m. */
    static double volumeAt(double meters) {
        return 1 / (1 + Math.max(0, meters) / 6);
    }

    private static double pan(double angle) {
        return 0.8 * Math.sin(angle * 2);
    }

    /** Hỏi panel xem một con đang đứng ở góc nào (radian). */
    interface BearingFinder {
        double bearing(Zombie zombie);
    }
}
