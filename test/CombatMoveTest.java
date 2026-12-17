import combat.CombatAction;
import combat.CombatEncounter;
import combat.CombatEngine;
import combat.EncounterRequest;
import model.Zombie;
import model.ZombieType;

import java.util.List;

/** Test cho việc tiến/lùi trong combat: áp sát, chém rồi rút về. */
public final class CombatMoveTest {

    private CombatMoveTest() {
    }

    public static void run() {
        System.out.println("CombatMoveTest");
        CombatEngine engine = new CombatEngine();

        CombatEncounter still = encounter(engine, 12.0);
        CombatEncounter forward = encounter(engine, 12.0);
        walk(engine, still, 0, 1000);
        walk(engine, forward, 1, 1000);
        TestUtils.check("standing still does not move the player", still.getPlayerAdvance() == 0);
        TestUtils.check("stepping forward closes the distance by 2 m per second",
                Math.abs(distance(still) - distance(forward) - 2.0) < 0.01);

        engine.applyAction(forward, CombatAction.PAUSE);
        double before = distance(forward);
        walk(engine, forward, 1, 1000);
        TestUtils.check("no movement while paused", distance(forward) == before);

        CombatEncounter start = encounter(engine, 12.0);
        walk(engine, start, -1, 1000);
        TestUtils.check("cannot retreat behind the starting point", start.getPlayerAdvance() == 0);

        CombatEncounter far = encounter(engine, 100.0);
        walk(engine, far, 1, 10_000);
        TestUtils.check("advance stops at the limit",
                Math.abs(far.getPlayerAdvance() - engine.getMaxAdvance()) < 0.01);

        CombatEncounter close = encounter(engine, 2.0);
        walk(engine, close, 1, 2000);
        TestUtils.check("cannot walk through a zombie", distance(close) >= 1.0 - 1e-9);

        checkHitAndRun(engine);
    }

    private static void checkHitAndRun(CombatEngine engine) {
        CombatEncounter e = encounter(engine, 8.0);
        while (engine.findKnifeTarget(e) == null && e.getPlayerAdvance() < engine.getMaxAdvance()) {
            walk(engine, e, 1, 16);
        }
        engine.applyAction(e, CombatAction.KNIFE);
        walk(engine, e, -1, 1000);
        TestUtils.checkEquals("step in: the knife hits", 100 - engine.getKnifeDamage(),
                e.getActiveZombies().get(0).getCurrentHp());
        TestUtils.check("step back: out of knife range again", engine.findKnifeTarget(e) == null);
        TestUtils.checkEquals("hit and run on a WALKER costs no HP", 100, e.getPlayerHp());
    }

    private static CombatEncounter encounter(CombatEngine engine, double distance) {
        CombatEncounter encounter = engine.startEncounter(new EncounterRequest(1, 1, 1L, 100, 10, 0, 0, 0));
        encounter.setActiveZombies(List.of(new Zombie(1, ZombieType.WALKER, distance)));
        encounter.getSpawnQueue().clear();
        return encounter;
    }

    private static void walk(CombatEngine engine, CombatEncounter encounter, int direction, long ms) {
        engine.setMoveDirection(encounter, direction);
        for (long t = 0; t < ms; t += 16) {
            engine.tick(encounter, Math.min(16, ms - t));
        }
    }

    private static double distance(CombatEncounter encounter) {
        return encounter.getActiveZombies().get(0).getDistanceToPlayer();
    }
}
