import game.GameEngine;
import game.GameState;
import item.Item;
import item.ItemType;

import java.util.List;

/** Test cho các lỗi trong docs/REVIEW_D01_D06.md (R1, R2). */
public final class ReviewFixesTest {

    private ReviewFixesTest() {
    }

    public static void run() {
        System.out.println("ReviewFixesTest");
        pickupWithFullBackpack();
        useItemMessages();
    }

    // R1: đã có 1 súng (tối đa 1) mà Police có thêm súng -> chỉ cất đạn, báo bỏ lại súng
    private static void pickupWithFullBackpack() {
        GameEngine engine = GameEngine.newRescueMission(42);
        engine.move("Apartment");
        engine.move("Police");
        GameState state = engine.getState();
        int ammoBefore = state.getInventory().count(ItemType.AMMO);

        List<Item> picked = engine.pickup();

        TestUtils.checkEquals("R1: only items that fit are returned",
                List.of(new Item(ItemType.AMMO, 15)).toString(), picked.toString());
        TestUtils.checkEquals("R1: still one gun", 1, state.getInventory().count(ItemType.GUN));
        TestUtils.checkEquals("R1: ammo was added", ammoBefore + 15, state.getInventory().count(ItemType.AMMO));
        TestUtils.check("R1: message names the item left behind", lastMessage(state).contains("bỏ lại [GUN x1]"));
        TestUtils.check("R1: message does not claim the gun was picked up",
                !lastMessage(state).startsWith("Nhặt được [GUN"));
        TestUtils.check("R1: picking up again gives nothing", engine.pickup().isEmpty());
    }

    // R2: đang combat thì không được báo "chỉ dùng được trong combat"
    private static void useItemMessages() {
        GameEngine engine = GameEngine.newRescueMission(42);
        TestUtils.check("R2: ammo outside combat is refused", !engine.useItem(ItemType.AMMO));
        TestUtils.checkEquals("R2: ammo outside combat message",
                "Món này chỉ dùng được trong combat.", lastMessage(engine.getState()));

        engine.move("Store"); // road có zombie -> vào combat
        TestUtils.check("R2: medkit is refused during combat", !engine.useItem(ItemType.MEDKIT));
        TestUtils.checkEquals("R2: combat message no longer contradicts itself",
                "Không dùng đồ được lúc này.", lastMessage(engine.getState()));
    }

    static String lastMessage(GameState state) {
        List<String> messages = state.getMessages();
        return messages.get(messages.size() - 1);
    }
}
