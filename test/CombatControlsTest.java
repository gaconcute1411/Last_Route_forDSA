import combat.CombatEncounter;
import combat.CombatEngine;
import combat.EncounterRequest;
import model.Zombie;
import model.ZombieType;
import ui.CombatPanel;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.lang.reflect.Method;
import java.util.List;

/** Test phím trong màn combat: A/D giữ nguyên hướng nhìn, Space dùng món đang cầm. */
public final class CombatControlsTest {

    private CombatControlsTest() {
    }

    public static void run() {
        System.out.println("CombatControlsTest");
        CombatPanel panel = newPanel();
        press(panel, KeyEvent.VK_D);
        frames(panel, 20);
        double turned = panel.getViewAngle();
        TestUtils.check("holding D turns right", turned > 0);

        CombatPanel released = newPanel();
        press(released, KeyEvent.VK_D);
        frames(released, 20);
        press(released, KeyEvent.VK_A); // A và D cùng giữ thì triệt tiêu, giống như đã nhả phím
        frames(released, 10);
        double stopped = released.getViewAngle();
        frames(released, 100);
        TestUtils.check("the view stays where it was turned", stopped >= turned
                && Math.abs(released.getViewAngle() - stopped) < 0.001);

        CombatEncounter encounter = panel.getEncounter();
        encounter.setPlayerHp(50);
        press(panel, KeyEvent.VK_4);
        press(panel, KeyEvent.VK_SPACE);
        TestUtils.checkEquals("4 then Space uses a medkit", 1, encounter.getMedkitCount());
        TestUtils.checkEquals("the gun is not fired", 20, encounter.getAmmoCount());
        press(panel, KeyEvent.VK_SPACE);
        TestUtils.checkEquals("holding Space does not waste a second medkit", 1, encounter.getMedkitCount());
        checkSwitchKey();
    }

    /** F chỉ đổi món: dao đang trong tầm mà bấm F thì zombie vẫn đủ máu, Space mới chém. */
    private static void checkSwitchKey() {
        CombatPanel panel = newPanel();
        CombatEncounter encounter = panel.getEncounter();
        encounter.setActiveZombies(List.of(new Zombie(1, ZombieType.WALKER, 2.0)));
        Zombie zombie = encounter.getActiveZombies().get(0);
        press(panel, KeyEvent.VK_F);
        TestUtils.checkEquals("F alone does not attack", 100, zombie.getCurrentHp());
        press(panel, KeyEvent.VK_SPACE);
        TestUtils.checkEquals("Space attacks with the knife", 50, zombie.getCurrentHp());
        TestUtils.checkEquals("the knife uses no ammo", 20, encounter.getAmmoCount());

        CombatPanel twice = newPanel();
        press(twice, KeyEvent.VK_2);
        press(twice, KeyEvent.VK_F);
        turnToTarget(twice);
        press(twice, KeyEvent.VK_SPACE);
        TestUtils.checkEquals("F again goes back to the gun", 19, twice.getEncounter().getAmmoCount());
    }

    // Xoay phải rồi trái tới khi có zombie dưới dấu +
    private static void turnToTarget(CombatPanel panel) {
        press(panel, KeyEvent.VK_D);
        for (int i = 0; i < 200 && noTarget(panel); i++) {
            frames(panel, 1);
        }
    }

    private static boolean noTarget(CombatPanel panel) {
        return panel.getEngine().findShootTarget(panel.getEncounter()) == null;
    }

    private static CombatPanel newPanel() {
        return new CombatPanel(new CombatEngine(), new EncounterRequest(3, 1, 42L, 100, 20, 2, 2, 1));
    }

    private static void press(CombatPanel panel, int key) {
        KeyEvent event = new KeyEvent(panel, KeyEvent.KEY_PRESSED, 0, 0, key, KeyEvent.CHAR_UNDEFINED);
        for (KeyListener listener : panel.getKeyListeners()) {
            listener.keyPressed(event);
        }
    }

    // onFrame là package-private trong ui nên gọi qua reflection
    private static void frames(CombatPanel panel, int count) {
        try {
            Method onFrame = CombatPanel.class.getDeclaredMethod("onFrame");
            onFrame.setAccessible(true);
            for (int i = 0; i < count; i++) {
                onFrame.invoke(panel);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
