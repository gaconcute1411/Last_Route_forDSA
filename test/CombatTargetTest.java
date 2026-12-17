import combat.CombatAction;
import combat.CombatEncounter;
import combat.CombatEngine;
import combat.EncounterRequest;
import model.Zombie;
import model.ZombieType;

import java.util.List;

/** Test cho phần chỉ mục tiêu của CombatEngine: con được chỉ phải đúng là con mất máu. */
public final class CombatTargetTest {

    private CombatTargetTest() {
    }

    public static void run() {
        System.out.println("CombatTargetTest");
        CombatEngine engine = new CombatEngine();

        CombatEncounter far = encounter(engine, 9.0, 4.0);
        TestUtils.checkEquals("gun aims at the nearest zombie", 2, engine.findShootTarget(far).getId());
        TestUtils.check("no knife target outside knife range", engine.findKnifeTarget(far) == null);
        engine.findShootTarget(far).setCurrentHp(1);
        TestUtils.checkEquals("changing the returned copy does not hurt the zombie", 100, hp(far, 2));
        engine.applyAction(far, CombatAction.KNIFE);
        TestUtils.checkEquals("knife out of range deals no damage", 100, hp(far, 2));
        engine.applyAction(far, CombatAction.SHOOT);
        TestUtils.checkEquals("shot hits the shown target for the shown damage",
                100 - engine.getShootDamage(), hp(far, 2));
        TestUtils.checkEquals("the other zombie is not hit", 100, hp(far, 1));

        CombatEncounter edge = encounter(engine, engine.getKnifeRange(), 9.0);
        TestUtils.checkEquals("zombie exactly on the knife line is in range", 1,
                engine.findKnifeTarget(edge).getId());
        engine.applyAction(edge, CombatAction.KNIFE);
        TestUtils.checkEquals("knife hits the shown target for the shown damage",
                100 - engine.getKnifeDamage(), hp(edge, 1));

        CombatEncounter manual = encounter(engine, 9.0, 4.0);
        engine.setAim(manual, 1);
        engine.applyAction(manual, CombatAction.SHOOT);
        TestUtils.checkEquals("manual aim hits the zombie under the crosshair",
                100 - engine.getShootDamage(), hp(manual, 1));
        TestUtils.checkEquals("manual aim spares the nearer zombie", 100, hp(manual, 2));
        engine.tick(manual, 1000);
        engine.setAim(manual, CombatEngine.NO_ZOMBIE);
        engine.applyAction(manual, CombatAction.SHOOT);
        TestUtils.checkEquals("empty crosshair does not spend ammo", 9, manual.getAmmoCount());

        CombatEncounter close = encounter(engine, 2.4, 2.0);
        engine.setAim(close, 1);
        TestUtils.checkEquals("knife prefers the zombie under the crosshair", 1,
                engine.findKnifeTarget(close).getId());
        engine.setAim(close, CombatEngine.NO_ZOMBIE);
        TestUtils.checkEquals("knife without aim hits the nearest zombie", 2,
                engine.findKnifeTarget(close).getId());

        CombatEncounter empty = encounter(engine, 5.0, 6.0);
        empty.setActiveZombies(List.of());
        TestUtils.check("no zombies: no gun target", engine.findShootTarget(empty) == null);
    }

    private static CombatEncounter encounter(CombatEngine engine, double firstDistance, double secondDistance) {
        CombatEncounter encounter = engine.startEncounter(new EncounterRequest(2, 1, 1L, 100, 10, 0, 0, 0));
        encounter.setActiveZombies(List.of(
                new Zombie(1, ZombieType.WALKER, firstDistance),
                new Zombie(2, ZombieType.WALKER, secondDistance)));
        encounter.getSpawnQueue().clear();
        return encounter;
    }

    private static int hp(CombatEncounter encounter, int id) {
        for (Zombie zombie : encounter.getActiveZombies()) {
            if (zombie.getId() == id) {
                return zombie.getCurrentHp();
            }
        }
        return 0;
    }
}
