package ui;

import combat.CombatEncounter;
import game.GameEngine;
import game.GameState;
import game.MoveOutcome;
import item.ItemType;
import graph.RouteObjective;
import graph.RouteResult;
import model.GamePhase;
import model.Player;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.List;

/**
 * Cửa sổ chính (D-06): ghép Map View, Inventory và Combat View thành một mission chơi được.
 *
 * <p>Cửa sổ chỉ chuyển input của người chơi cho {@link GameEngine} rồi vẽ lại theo {@link GameState};
 * không tự trừ máu, đạn hay đổi road.
 *
 * <p>Luồng: bấm địa điểm kề trên bản đồ → {@code engine.move}. Nếu road có zombie thì chuyển sang
 * {@link CombatPanel}; khi trận kết thúc, gọi {@code engine.finishEncounter()} rồi quay lại bản đồ.
 */
public class GameWindow extends JFrame {

    private static final long serialVersionUID = 1L;

    /** Seed mặc định khi chạy không có tham số: cùng seed → cùng ván. */
    public static final long DEFAULT_SEED = 42L;
    /** Chờ một chút sau khi trận kết thúc để người chơi kịp thấy kết quả trước khi về bản đồ. */
    private static final int COMBAT_END_DELAY_MS = 1500;
    private static final int LOG_LINES = 6;
    private static final String MAP_CARD = "map";
    private static final String COMBAT_CARD = "combat";
    private static final Color SIDE_BACKGROUND = new Color(0x14161D);
    private static final Color TEXT = new Color(0xF4F0E7);

    private transient GameEngine engine;
    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    private final CityMapPanel mapPanel = new CityMapPanel(this::onNodeClicked);
    private final InventoryPanel inventoryPanel = new InventoryPanel(this::onUseItem);
    private final JLabel statusLabel = new JLabel();
    private final JTextArea logArea = new JTextArea(LOG_LINES, 30);
    private CombatPanel combatPanel;
    private Timer combatWatcher;

    /**
     * @param engine ván chơi để hiển thị
     * @throws IllegalArgumentException nếu engine null
     */
    public GameWindow(GameEngine engine) {
        super("Last Route - Rescue Mission");
        if (engine == null) {
            throw new IllegalArgumentException("engine không được null");
        }
        this.engine = engine;
        root.add(buildMapScreen(), MAP_CARD);
        setContentPane(root);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        refresh();
        pack();
        setLocationRelativeTo(null);
    }

    // =====================================================================
    //  Dựng giao diện
    // =====================================================================

    private JPanel buildMapScreen() {
        JPanel screen = new JPanel(new BorderLayout());
        screen.add(mapPanel, BorderLayout.CENTER);
        screen.add(buildSidePanel(), BorderLayout.EAST);

        logArea.setEditable(false);
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);
        logArea.setBackground(SIDE_BACKGROUND);
        logArea.setForeground(TEXT);
        logArea.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        screen.add(new JScrollPane(logArea), BorderLayout.SOUTH);
        return screen;
    }

    private JPanel buildSidePanel() {
        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBackground(SIDE_BACKGROUND);
        side.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        side.setPreferredSize(new Dimension(320, 600));

        statusLabel.setForeground(TEXT);
        statusLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        statusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        side.add(statusLabel);

        side.add(actionButton("Nhặt đồ", () -> engine.pickup()));
        side.add(actionButton("Cứu người", this::onRescue));
        side.add(actionButton("Route ít road nhất (BFS)", () -> engine.planRoute(RouteObjective.FEWEST_EDGES)));
        side.add(actionButton("Route ít zombie nhất (DFS)", () -> engine.planRoute(RouteObjective.LOWEST_ZOMBIES)));
        side.add(actionButton("Ván mới", this::onNewGame));

        inventoryPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        side.add(inventoryPanel);
        return side;
    }

    // Nút bấm: chạy action rồi vẽ lại toàn bộ
    private JButton actionButton(String text, Runnable action) {
        JButton button = new JButton(text);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        button.addActionListener(event -> {
            action.run();
            refresh();
        });
        return button;
    }

    // =====================================================================
    //  Xử lý input (chỉ chuyển cho GameEngine)
    // =====================================================================

    private void onNodeClicked(String nodeName) {
        if (!engine.getState().getPhase().isOver()) {
            mapPanel.showWarning(null); // cảnh báo cũ (ví dụ ambush) tắt khi người chơi đi tiếp
        }
        MoveOutcome outcome = engine.move(nodeName);
        if (outcome == MoveOutcome.COMBAT_STARTED) {
            openCombat();
        }
        refresh();
    }

    private void onRescue() {
        if (engine.rescue()) {
            mapPanel.showWarning("PHỤC KÍCH! Đường về Stadium đã đổi, hãy tìm lối thoát!");
        }
    }

    private void onUseItem(ItemType type) {
        engine.useItem(type);
        refresh();
    }

    private void onNewGame() {
        stopCombatWatcher();
        engine = GameEngine.newRescueMission(engine.getState().getSeed() + 1);
        mapPanel.showWarning(null);
        cards.show(root, MAP_CARD);
    }

    // =====================================================================
    //  Combat
    // =====================================================================

    private void openCombat() {
        CombatEncounter encounter = engine.getState().getActiveEncounter();
        combatPanel = new CombatPanel(engine.getCombatEngine(), encounter);
        root.add(combatPanel, COMBAT_CARD);
        cards.show(root, COMBAT_CARD);
        combatPanel.requestFocusInWindow();

        // CombatPanel tự tick trận; ở đây chỉ theo dõi khi nào trận kết thúc
        combatWatcher = new Timer(200, event -> {
            if (encounter.isFinished()) {
                stopCombatWatcher();
                Timer delay = new Timer(COMBAT_END_DELAY_MS, done -> closeCombat());
                delay.setRepeats(false);
                delay.start();
            }
        });
        combatWatcher.start();
    }

    private void closeCombat() {
        if (engine.getState().getPhase() == GamePhase.COMBAT) {
            engine.finishEncounter();
        }
        if (combatPanel != null) {
            root.remove(combatPanel);
            combatPanel = null;
        }
        cards.show(root, MAP_CARD);
        refresh();
    }

    private void stopCombatWatcher() {
        if (combatWatcher != null) {
            combatWatcher.stop();
            combatWatcher = null;
        }
    }

    // =====================================================================
    //  Vẽ lại theo state
    // =====================================================================

    private void refresh() {
        GameState state = engine.getState();
        mapPanel.showState(state);
        RouteResult route = state.getCurrentRoute();
        if (route == null) {
            mapPanel.setRoute(null);
        } else {
            mapPanel.setRoute(route.getNodeIds());
        }
        if (state.getPhase() == GamePhase.WON) {
            mapPanel.showWarning("CHIẾN THẮNG! Bấm \"Ván mới\" để chơi lại.");
        } else if (state.getPhase() == GamePhase.LOST) {
            mapPanel.showWarning("THẤT BẠI! Bấm \"Ván mới\" để chơi lại.");
        }
        inventoryPanel.showItems(state.getInventory().getItems());
        statusLabel.setText(statusHtml(state));
        logArea.setText(lastMessages(state.getMessages()));
    }

    private static String statusHtml(GameState state) {
        RouteResult route = state.getCurrentRoute();
        String routeText = "chưa có";
        if (route != null && route.isReachable()) {
            routeText = route.getHops() + " road, ~" + route.getEstimatedZombies() + " zombie";
        } else if (route != null) {
            routeText = "không có đường!";
        }
        String survivorText = "đang chờ ở " + state.getSurvivor().getLocation();
        if (state.getSurvivor().isRescued()) {
            survivorText = "đi cùng bạn";
        }
        return "<html><b>Phase:</b> " + state.getPhase()
                + "<br><b>Vị trí:</b> " + state.getPlayer().getLocation()
                + "<br><b>Máu:</b> " + state.getPlayer().getHp() + "/" + Player.MAX_HP
                + "<br><b>" + state.getSurvivor().getName() + ":</b> " + state.getSurvivor().getHp()
                + " máu, " + survivorText
                + "<br><b>Mục tiêu:</b> " + state.getObjective()
                + "<br><b>Route gợi ý:</b> " + routeText
                + "<br><i>Bấm vào địa điểm kề để di chuyển.</i><br><br></html>";
    }

    private static String lastMessages(List<String> messages) {
        StringBuilder text = new StringBuilder();
        int start = Math.max(0, messages.size() - LOG_LINES);
        for (int i = start; i < messages.size(); i++) {
            text.append(messages.get(i)).append('\n');
        }
        return text.toString();
    }

    /** Mở game. Tham số đầu tiên (nếu có) là seed. */
    public static void main(String[] args) {
        long seed = DEFAULT_SEED;
        if (args.length > 0) {
            seed = Long.parseLong(args[0]);
        }
        long chosenSeed = seed;
        SwingUtilities.invokeLater(() -> new GameWindow(GameEngine.newRescueMission(chosenSeed)).setVisible(true));
    }
}
