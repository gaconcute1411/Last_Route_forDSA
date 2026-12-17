package ui;

import item.Inventory;
import item.InventorySorter;
import item.Item;
import item.ItemType;
import item.SortOrder;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.File;
import java.net.URL;
import java.util.EnumMap;
import java.util.List;

/**
 * Màn hình balo: hiện đồ đang có, cho sắp xếp và bấm "Dùng".
 *
 * <p>Panel KHÔNG chứa luật chơi và không giữ {@link Inventory}. Nó chỉ nhận danh sách đồ qua
 * {@link #showItems}; khi người chơi bấm "Dùng" thì báo cho {@link UseListener} (GameEngine)
 * xử lý, rồi GameEngine gọi lại {@code showItems} với danh sách mới.
 */
public class InventoryPanel extends JPanel {

    /** Nơi nhận yêu cầu dùng đồ từ UI. */
    public interface UseListener {
        void onUseRequested(ItemType type);
    }

    private static final int ROW_HEIGHT = 38;
    private static final Font FONT = UiTheme.font(Font.PLAIN, 15);
    private static final EnumMap<ItemType, ImageIcon> ICONS = loadIcons();

    private final UseListener useListener;
    private final JPanel rows = new JPanel(new GridLayout(0, 1, 0, 4));
    private final ThemeButton byType = button("Xếp theo loại");
    private final ThemeButton byQuantity = button("Xếp theo số lượng");
    private List<Item> items = List.of();
    private SortOrder order = SortOrder.BY_TYPE;

    /**
     * @throws IllegalArgumentException nếu {@code useListener} là null
     */
    public InventoryPanel(UseListener useListener) {
        if (useListener == null) {
            throw new IllegalArgumentException("useListener không được null");
        }
        this.useListener = useListener;

        setLayout(new BorderLayout(0, 8));
        setBackground(UiTheme.PANEL);
        setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        setPreferredSize(new Dimension(380, 310));

        rows.setOpaque(false);
        JPanel top = new JPanel(new BorderLayout()); // giữ các dòng ở phía trên, không bị kéo giãn
        top.setOpaque(false);
        top.add(rows, BorderLayout.NORTH);

        add(createSortBar(), BorderLayout.NORTH);
        add(top, BorderLayout.CENTER);
        refresh();
    }

    // Nạp một lần. Khi thiếu ảnh, JLabel vẫn hiển thị tên và số lượng.
    private static EnumMap<ItemType, ImageIcon> loadIcons() {
        EnumMap<ItemType, ImageIcon> icons = new EnumMap<>(ItemType.class);
        for (ItemType type : ItemType.values()) {
            icons.put(type, loadIcon(type.name()));
        }
        return icons;
    }

    private static ImageIcon loadIcon(String name) {
        String path = "assets/game/inventory/" + name + ".png";
        URL resource = InventoryPanel.class.getResource("/" + path);
        ImageIcon icon;
        if (resource != null) {
            icon = new ImageIcon(resource);
        } else {
            File file = new File(path);
            if (!file.isFile()) {
                return null;
            }
            icon = new ImageIcon(file.getPath());
        }
        if (icon.getIconWidth() != 24 || icon.getIconHeight() != 24) {
            return null;
        }
        icon.setDescription(name);
        return icon;
    }

    private static ThemeButton button(String text) {
        ThemeButton button = new ThemeButton(text, null);
        button.setFont(UiTheme.font(Font.BOLD, 12));
        return button;
    }

    /** Hiện danh sách đồ mới, giữ nguyên cách sắp xếp đang chọn. */
    public void showItems(List<Item> newItems) {
        items = List.copyOf(newItems);
        refresh();
    }

    private JPanel createSortBar() {
        byType.addActionListener(event -> changeOrder(SortOrder.BY_TYPE));
        byQuantity.addActionListener(event -> changeOrder(SortOrder.BY_QUANTITY));

        JPanel bar = new JPanel(new GridLayout(1, 2, 8, 0));
        bar.setPreferredSize(new Dimension(0, 36));
        bar.setOpaque(false);
        bar.add(byType);
        bar.add(byQuantity);
        return bar;
    }

    private void changeOrder(SortOrder newOrder) {
        order = newOrder;
        refresh();
    }

    /** Vẽ lại toàn bộ các dòng theo thứ tự đang chọn. */
    private void refresh() {
        byType.setHighlighted(order == SortOrder.BY_TYPE);
        byQuantity.setHighlighted(order == SortOrder.BY_QUANTITY);
        rows.removeAll();
        if (items.isEmpty()) {
            rows.add(createLabel("Balo trống"));
        }
        for (Item item : InventorySorter.sort(items, order)) {
            rows.add(createRow(item));
        }
        rows.revalidate();
        rows.repaint();
    }

    private JPanel createRow(Item item) {
        ItemType type = item.getType();
        JPanel row = new JPanel(new BorderLayout());
        row.setBackground(UiTheme.PANEL_LIGHT);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 3, 0, 0, type.isWeapon() ? UiTheme.GOLD : UiTheme.ACCENT),
                BorderFactory.createEmptyBorder(3, 10, 3, 5)));
        row.setPreferredSize(new Dimension(0, ROW_HEIGHT));
        JLabel label = createLabel(displayName(type) + "   " + item.getQuantity() + "/" + type.getMaxStack());
        label.setIcon(ICONS.get(type));
        label.setIconTextGap(12);
        row.add(label, BorderLayout.CENTER);

        if (!type.isWeapon()) { // vũ khí không bị tiêu hao nên không có nút "Dùng"
            JButton useButton = button("Dùng");
            useButton.setPreferredSize(new Dimension(78, 30));
            useButton.addActionListener(event -> useListener.onUseRequested(type));
            row.add(useButton, BorderLayout.EAST);
        }
        return row;
    }

    private static JLabel createLabel(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(UiTheme.TEXT);
        label.setFont(FONT);
        return label;
    }

    private static String displayName(ItemType type) {
        switch (type) {
            case GUN:
                return "Súng";
            case KNIFE:
                return "Dao";
            case AMMO:
                return "Đạn";
            case BOMB:
                return "Bom";
            case MEDKIT:
                return "Túi cứu thương";
            case SERUM:
                return "Huyết thanh";
            default:
                return type.name();
        }
    }

    /** Demo chạy riêng. Hàm main đóng vai GameEngine: nhận yêu cầu, trừ đồ, rồi cập nhật panel. */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Inventory inventory = Inventory.starterKit();
            inventory.add(new Item(ItemType.BOMB, 2));
            inventory.add(new Item(ItemType.SERUM, 1));

            InventoryPanel[] panel = new InventoryPanel[1]; // mảng 1 ô để lambda dùng được panel tạo sau
            panel[0] = new InventoryPanel(type -> {
                inventory.use(type);
                panel[0].showItems(inventory.getItems());
            });
            panel[0].showItems(inventory.getItems());

            JFrame frame = new JFrame("Inventory Demo");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(panel[0]);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
