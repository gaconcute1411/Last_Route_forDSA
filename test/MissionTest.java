import game.GameEngine;
import game.GameState;
import game.MoveOutcome;
import model.GamePhase;

/**
 * Test end-to-end cho D-06: chơi trọn mission Hospital → Store → School → Stadium chỉ bằng
 * API của GameEngine (không UI), cùng các tình huống thắng/thua.
 */
public final class MissionTest {

    private MissionTest() {
    }

    public static void run() {
        System.out.println("MissionTest");
        fullMissionWins();
        sameSeedSameGame();
        reachingStadiumAloneIsNotAWin();
        doingNothingInCombatLoses();
    }

    // Kịch bản đầy đủ theo TASK_BOARD: nhặt đồ ở Store, cứu ở School, bị phục kích, về Stadium.
    private static void fullMissionWins() {
        GameEngine engine = GameEngine.newRescueMission(42L);
        GameState state = engine.getState();
        GameEngineTest.moveAndFight(engine, "Store");
        TestUtils.check("E2E: picked up supplies at Store", !engine.pickup().isEmpty());
        GameEngineTest.moveAndFight(engine, "Apartment");
        GameEngineTest.moveAndFight(engine, "Police");
        GameEngineTest.moveAndFight(engine, "Highway");
        GameEngineTest.moveAndFight(engine, "School");
        TestUtils.check("E2E: rescued the survivor", engine.rescue());
        TestUtils.check("E2E: ambush happened", state.isAmbushTriggered());
        GameEngineTest.moveAndFight(engine, "Highway");   // road INFESTED sau ambush: phải đánh 5 zombie
        TestUtils.checkEquals("E2E: survivor follows the player", "Highway", state.getSurvivor().getLocation());
        TestUtils.checkEquals("E2E: still escorting before Stadium", GamePhase.ESCORTING, state.getPhase());
        GameEngineTest.moveAndFight(engine, "Stadium");
        TestUtils.checkEquals("E2E: mission WON", GamePhase.WON, state.getPhase());
        TestUtils.check("E2E: player alive", state.getPlayer().isAlive());
        TestUtils.check("E2E: survivor alive", state.getSurvivor().isAlive());
        TestUtils.checkEquals("E2E: 4 encounters fought", 4, state.getEncounterCount());
        TestUtils.check("E2E: no route after the game is over", state.getCurrentRoute() == null);
        TestUtils.checkEquals("E2E: nothing can move after winning", MoveOutcome.NOT_ALLOWED, engine.move("Highway"));
    }

    private static void sameSeedSameGame() {
        GameEngine first = GameEngine.newRescueMission(99L);
        GameEngine second = GameEngine.newRescueMission(99L);
        GameEngineTest.moveAndFight(first, "Store");
        GameEngineTest.moveAndFight(second, "Store");
        first.pickup();
        second.pickup();
        TestUtils.checkEquals("same seed gives the same inventory after the same moves",
                first.getState().getInventory().getItems(), second.getState().getInventory().getItems());
        TestUtils.checkEquals("same seed gives the same HP",
                first.getState().getPlayer().getHp(), second.getState().getPlayer().getHp());
    }

    // Tới Stadium mà chưa cứu survivor thì không thắng
    private static void reachingStadiumAloneIsNotAWin() {
        GameEngine engine = GameEngine.newRescueMission(5L);
        GameEngineTest.moveAndFight(engine, "Factory");
        GameEngineTest.moveAndFight(engine, "Highway");
        GameEngineTest.moveAndFight(engine, "Stadium");
        GameState state = engine.getState();
        TestUtils.checkEquals("reached Stadium without the survivor", "Stadium", state.getPlayer().getLocation());
        TestUtils.checkEquals("no win without the survivor", GamePhase.PREPARING, state.getPhase());
    }

    // Đứng yên trong combat: zombie đánh tới chết → LOST, không còn hành động được
    private static void doingNothingInCombatLoses() {
        GameEngine engine = GameEngine.newRescueMission(3L);
        engine.move("Store");
        int time = 0;
        while (!engine.getState().getActiveEncounter().isFinished() && time < GameEngineTest.MAX_FIGHT_MS) {
            engine.tickCombat(GameEngineTest.STEP_MS);
            time += GameEngineTest.STEP_MS;
        }
        engine.finishEncounter();
        GameState state = engine.getState();
        TestUtils.checkEquals("idle player loses the mission", GamePhase.LOST, state.getPhase());
        TestUtils.checkEquals("player HP is 0", 0, state.getPlayer().getHp());
        TestUtils.checkEquals("player never reached Store", "Hospital", state.getPlayer().getLocation());
        TestUtils.check("cannot rescue after losing", !engine.rescue());
        TestUtils.checkEquals("cannot move after losing", MoveOutcome.NOT_ALLOWED, engine.move("Factory"));
    }
}
