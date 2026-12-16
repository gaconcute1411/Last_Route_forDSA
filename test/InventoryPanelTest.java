import item.Inventory;
import item.Item;
import item.ItemType;
import ui.InventoryPanel;

import javax.swing.JButton;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

/** Test cho L-04: InventoryPanel. Không mở cửa sổ: tìm nút trong panel rồi bấm bằng code. */
public final class InventoryPanelTest {

    private InventoryPanelTest() {
    }

    public static void run() {
        System.out.println("InventoryPanelTest");
        List<ItemType> requests = new ArrayList<>();
        InventoryPanel panel = new InventoryPanel(requests::add);
        TestUtils.checkEquals("empty backpack message", List.of("Balo trống"), labels(panel));

        Inventory inventory = Inventory.starterKit();
        panel.showItems(inventory.getItems());
        TestUtils.checkEquals("default order is by type",
                List.of("Súng   1/1", "Dao   1/1", "Đạn   12/60", "Túi cứu thương   1/3"), labels(panel));
        TestUtils.checkEquals("only consumables have a use button", 2, buttons(panel, "Dùng").size());

        buttons(panel, "Xếp theo số lượng").get(0).doClick();
        TestUtils.checkEquals("sort by quantity puts ammo first", "Đạn   12/60", labels(panel).get(0));

        buttons(panel, "Dùng").get(0).doClick();
        TestUtils.checkEquals("use button sends a request for AMMO", List.of(ItemType.AMMO), requests);
        TestUtils.checkEquals("UI does not change the inventory itself", 12, inventory.count(ItemType.AMMO));
        TestUtils.checkEquals("UI still shows 12 until it gets a new list", "Đạn   12/60", labels(panel).get(0));

        panel.showItems(List.of(new Item(ItemType.GUN, 1), new Item(ItemType.BOMB, 3)));
        TestUtils.checkEquals("chosen sort order is kept after update",
                List.of("Bom   3/3", "Súng   1/1"), labels(panel));
        checkIcons(panel);
    }

    private static void checkIcons(InventoryPanel panel) {
        for (ItemType type : ItemType.values()) {
            panel.showItems(List.of(new Item(type, 1)));
            TestUtils.check("24px icon for " + type, hasIcon(panel, type));
        }
        panel.showItems(List.of(new Item(ItemType.GUN, 1), new Item(ItemType.AMMO, 12)));
        TestUtils.check("quantity sort keeps ammo icon first", hasIcon(panel, ItemType.AMMO));
        buttons(panel, "Xếp theo loại").get(0).doClick();
        TestUtils.check("type sort keeps gun icon first", hasIcon(panel, ItemType.GUN));
    }

    private static boolean hasIcon(Container panel, ItemType type) {
        JLabel label = firstLabel(panel);
        return label != null && label.getIcon() instanceof ImageIcon icon
                && type.name().equals(icon.getDescription())
                && icon.getIconWidth() == 24 && icon.getIconHeight() == 24;
    }

    private static JLabel firstLabel(Container parent) {
        for (Component child : parent.getComponents()) {
            if (child instanceof JLabel label) {
                return label;
            }
            if (child instanceof Container container) {
                JLabel label = firstLabel(container);
                if (label != null) {
                    return label;
                }
            }
        }
        return null;
    }

    private static List<String> labels(Container container) {
        List<String> texts = new ArrayList<>();
        for (Component child : container.getComponents()) {
            if (child instanceof JLabel) {
                texts.add(((JLabel) child).getText());
            } else if (child instanceof Container) {
                texts.addAll(labels((Container) child));
            }
        }
        return texts;
    }

    private static List<JButton> buttons(Container container, String text) {
        List<JButton> found = new ArrayList<>();
        for (Component child : container.getComponents()) {
            if (child instanceof JButton && text.equals(((JButton) child).getText())) {
                found.add((JButton) child);
            } else if (child instanceof Container) {
                found.addAll(buttons((Container) child, text));
            }
        }
        return found;
    }
}
