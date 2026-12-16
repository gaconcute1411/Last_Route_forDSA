import game.GameState;
import game.RescueMission;
import graph.Graph;
import graph.SampleMaps;
import item.Inventory;
import item.ItemSpawner;
import item.ItemType;
import model.GamePhase;
import model.Player;
import model.RoadStatus;
import model.Survivor;

/** Test cho D-03: GameState, Player, Survivor, sự kiện ambush của mission. */
public final class GameStateTest {

    private GameStateTest() {
    }

    public static void run() {
        System.out.println("GameStateTest");
        newGame();
        playerAndSurvivor();
        ambushEvent();
        invalidState();
    }

    private static void newGame() {
        GameState state = RescueMission.newGame(7L);
        TestUtils.checkEquals("player starts at Hospital", "Hospital", state.getPlayer().getLocation());
        TestUtils.checkEquals("player starts with full HP", Player.MAX_HP, state.getPlayer().getHp());
        TestUtils.checkEquals("survivor waits at School", "School", state.getSurvivor().getLocation());
        TestUtils.check("survivor not rescued yet", !state.getSurvivor().isRescued());
        TestUtils.checkEquals("phase starts PREPARING", GamePhase.PREPARING, state.getPhase());
        TestUtils.checkEquals("first objective is School", "School", state.getObjective());
        TestUtils.checkEquals("starter kit has 12 ammo", 12, state.getInventory().count(ItemType.AMMO));
        TestUtils.check("no combat at start", state.getActiveEncounter() == null);
        TestUtils.check("messages are read-only", throwsUnsupported(() -> state.getMessages().clear()));
        TestUtils.checkEquals("same seed gives the same loot",
                RescueMission.newGame(7L).getLootMap().peek("Store"), state.getLootMap().peek("Store"));
    }

    private static void playerAndSurvivor() {
        Player player = new Player("Hospital");
        player.setHp(150);
        TestUtils.checkEquals("HP is capped at MAX_HP", Player.MAX_HP, player.getHp());
        player.setHp(-20);
        TestUtils.checkEquals("HP never goes below 0", 0, player.getHp());
        TestUtils.check("player with 0 HP is dead", !player.isAlive());
        player.heal(30);
        TestUtils.checkEquals("heal adds HP", 30, player.getHp());

        Survivor survivor = new Survivor("Mai", "School");
        survivor.takeDamage(-5);
        TestUtils.checkEquals("negative damage is ignored", Survivor.MAX_HP, survivor.getHp());
        survivor.markRescued();
        survivor.followTo("Highway");
        TestUtils.checkEquals("rescued survivor follows", "Highway", survivor.getLocation());
        survivor.takeDamage(500);
        TestUtils.check("survivor can die", !survivor.isAlive());
        TestUtils.check("WON and LOST end the game", GamePhase.WON.isOver() && GamePhase.LOST.isOver());
        TestUtils.check("COMBAT does not end the game", !GamePhase.COMBAT.isOver());
    }

    private static void ambushEvent() {
        Graph graph = SampleMaps.createRescueDemo();
        long version = graph.getVersion();
        RescueMission.applyAmbush(graph);
        TestUtils.checkEquals("ambush blocks School-Stadium",
                RoadStatus.BLOCKED, graph.getRoad("Stadium", "School").getStatus());
        TestUtils.checkEquals("ambush makes School-Highway INFESTED",
                RoadStatus.INFESTED, graph.getRoad("Highway", "School").getStatus());
        TestUtils.checkEquals("School-Highway gets 5 zombies", 5, graph.getRoad("School", "Highway").getZombieCount());
        TestUtils.checkEquals("ambush changes 2 roads", version + 2, graph.getVersion());
    }

    private static void invalidState() {
        Graph graph = SampleMaps.createRescueDemo();
        TestUtils.check("player off the map is rejected", throwsIllegalArgument(() -> new GameState(graph,
                new Player("Mars"), new Survivor("Mai", "School"), new Inventory(), ItemSpawner.spawn(1L), 1L)));
        TestUtils.check("null graph is rejected", throwsIllegalArgument(() -> new GameState(null,
                new Player("Hospital"), new Survivor("Mai", "School"), new Inventory(), ItemSpawner.spawn(1L), 1L)));
    }

    private static boolean throwsIllegalArgument(Runnable action) {
        try {
            action.run();
            return false;
        } catch (IllegalArgumentException expected) {
            return true;
        }
    }

    private static boolean throwsUnsupported(Runnable action) {
        try {
            action.run();
            return false;
        } catch (UnsupportedOperationException expected) {
            return true;
        }
    }
}
