package ui;

import combat.CombatEncounter;
import game.GameEngine;
import game.GameState;
import game.MoveOutcome;
import graph.RouteObjective;
import graph.RoutePlanner;
import graph.RouteResult;
import item.ItemSpawner;
import item.ItemType;
import model.GamePhase;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.DefaultListCellRenderer;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.plaf.basic.BasicArrowButton;
import javax.swing.plaf.basic.BasicComboBoxUI;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.awt.Rectangle;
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
    private static final int LOG_LINES = 5;
    private static final String DEFAULT_SUPPLY = "Store";
    private static final String MAP_CARD = "map";
    private static final String COMBAT_CARD = "combat";
    private static final int SIDE_WIDTH = 340;
    private static final int BUTTON_HEIGHT = 40;

    private transient GameEngine engine;
    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    private final CityMapPanel mapPanel = new CityMapPanel(this::onNodeClicked);
    private final InventoryPanel inventoryPanel = new InventoryPanel(this::onUseItem);
    private final StatusPanel statusPanel = new StatusPanel();
    private final ThemeButton soundButton = new ThemeButton("", null);
    private final JTextArea logArea = new JTextArea(LOG_LINES, 30);
    private final JComboBox<String> supplyBox =
            new JComboBox<>(ItemSpawner.lootLocations().toArray(new String[0]));
    /** Điểm tiếp tế người chơi muốn ghé, {@code null} nếu đi thẳng tới mục tiêu. */
    private String supplyStop;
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
        JPanel left = new JPanel(new BorderLayout());
        left.add(mapPanel, BorderLayout.CENTER);
        left.add(buildLogPanel(), BorderLayout.SOUTH);

        JPanel screen = new JPanel(new BorderLayout());
        screen.add(left, BorderLayout.CENTER);
        screen.add(buildSidePanel(), BorderLayout.EAST);
        return screen;
    }

    private JScrollPane buildLogPanel() {
        logArea.setEditable(false);
        logArea.setFocusable(false);
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);
        logArea.setBackground(UiTheme.PANEL);
        logArea.setForeground(UiTheme.TEXT);
        logArea.setFont(UiTheme.font(Font.PLAIN, 14));
        logArea.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        JScrollPane scroll = new JScrollPane(logArea, JScrollPane.VERTICAL_SCROLLBAR_NEVER,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createMatteBorder(2, 0, 0, 0, UiTheme.BORDER));
        return scroll;
    }

    private JPanel buildSidePanel() {
        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBackground(UiTheme.PANEL);
        side.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 2, 0, 0, UiTheme.BORDER),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)));
        side.setPreferredSize(new Dimension(SIDE_WIDTH, 720));

        statusPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        statusPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, statusPanel.getPreferredSize().height));
        side.add(statusPanel);
        side.add(buildButtonGrid());
        side.add(Box.createVerticalStrut(4));
        ThemeButton newGame = actionButton("Ván mới", "new_game", "Bắt đầu ván khác", this::onNewGame);
        soundButton.setToolTipText("Tắt hoặc bật tiếng (phím M trong trận)");
        soundButton.addActionListener(event -> {
            GameSound.setMuted(!GameSound.isMuted());
            refresh();
        });
        JPanel bottom = new JPanel(new GridLayout(1, 2, 6, 0));
        bottom.setOpaque(false);
        bottom.setAlignmentX(Component.LEFT_ALIGNMENT);
        bottom.setMaximumSize(new Dimension(Integer.MAX_VALUE, BUTTON_HEIGHT));
        bottom.add(newGame);
        bottom.add(soundButton);
        side.add(bottom);
        inventoryPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        side.add(inventoryPanel);
        return side;
    }

    private JPanel buildButtonGrid() {
        JPanel grid = new JPanel(new GridLayout(0, 2, 6, 4));
        grid.setOpaque(false);
        grid.setAlignmentX(Component.LEFT_ALIGNMENT);
        grid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 3 * BUTTON_HEIGHT + 8));
        grid.add(actionButton("Nhặt đồ", "pickup", "Nhặt đồ tại nơi đang đứng", () -> engine.pickup()));
        grid.add(actionButton("Cứu người", "rescue", "Cứu người sống sót tại nơi đang đứng", this::onRescue));
        grid.add(actionButton("Ít road · BFS", "route_bfs", "Route đi qua ít road nhất (BFS)",
                () -> onPlanRoute(RouteObjective.FEWEST_EDGES)));
        grid.add(actionButton("Ít zombie · DFS", "route_dfs", "Route gặp ít zombie nhất (DFS)",
                () -> onPlanRoute(RouteObjective.LOWEST_ZOMBIES)));
        styleSupplyBox();
        grid.add(supplyBox);
        grid.add(actionButton("Ghé tiếp tế", "supply", "Vẽ route ghé địa điểm đang chọn rồi mới tới mục tiêu",
                this::onPlanSupplyRoute));
        return grid;
    }

    // Ô chọn địa điểm có đồ: đổi màu cho hợp nền tối, hành vi giữ nguyên của Swing
    private void styleSupplyBox() {
        supplyBox.setSelectedItem(DEFAULT_SUPPLY);
        supplyBox.setUI(new BasicComboBoxUI() {
            // Mặc định Swing tô nền theo màu hệ thống (trắng) nên phải tự tô
            @Override
            public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
                g.setColor(UiTheme.PANEL_LIGHT);
                g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
            }

            @Override
            protected JButton createArrowButton() {
                return new BasicArrowButton(BasicArrowButton.SOUTH, UiTheme.PANEL_LIGHT,
                        UiTheme.PANEL_LIGHT, UiTheme.ACCENT, UiTheme.PANEL_LIGHT);
            }
        });
        supplyBox.setFont(UiTheme.font(Font.BOLD, 13));
        supplyBox.setBackground(UiTheme.PANEL_LIGHT);
        supplyBox.setForeground(UiTheme.TEXT);
        supplyBox.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        supplyBox.setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focused) {
                super.getListCellRendererComponent(list, value, index, selected, focused);
                setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
                setBackground(selected && index >= 0 ? UiTheme.BORDER : UiTheme.PANEL_LIGHT);
                setForeground(UiTheme.TEXT);
                return this;
            }
        });
    }

    // Nút bấm: chạy action rồi vẽ lại toàn bộ
    private ThemeButton actionButton(String text, String icon, String tooltip, Runnable action) {
        ThemeButton button = new ThemeButton(text, UiTheme.image("ui/icon_" + icon + ".png"));
        button.setToolTipText(tooltip);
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

    private void onPlanRoute(RouteObjective objective) {
        supplyStop = null; // đi thẳng, không ghé tiếp tế nữa
        engine.planRoute(objective);
    }

    private void onPlanSupplyRoute() {
        String chosen = (String) supplyBox.getSelectedItem();
        if (engine.getState().getLootMap().peek(chosen).isEmpty()) {
            supplyStop = null;
            mapPanel.showWarning(chosen + " đã hết đồ, hãy chọn nơi khác.");
            return;
        }
        mapPanel.showWarning(null);
        supplyStop = chosen;
    }

    private void onUseItem(ItemType type) {
        engine.useItem(type);
        refresh();
    }

    private void onNewGame() {
        stopCombatWatcher();
        engine = GameEngine.newRescueMission(engine.getState().getSeed() + 1);
        supplyStop = null;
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

    /**
     * Route cần tô lên bản đồ: ghé {@code supplyStop} nếu ở đó còn đồ, ngược lại là route gợi ý
     * của GameEngine. Gọi lại sau mỗi action nên route luôn tính từ vị trí và bản đồ hiện tại.
     * Chỉ đọc {@code state}, không đổi gì.
     *
     * @param supplyStop điểm tiếp tế, {@code null} nếu không ghé đâu
     * @return {@code null} nếu chưa có route hoặc mission đã kết thúc
     */
    public static RouteResult routeToShow(GameState state, String supplyStop) {
        boolean visitSupply = supplyStop != null && !state.getPhase().isOver()
                && !state.getLootMap().peek(supplyStop).isEmpty();
        if (!visitSupply) {
            return state.getCurrentRoute();
        }
        return RoutePlanner.planViaSupply(state.getGraph(), state.getPlayer().getLocation(),
                supplyStop, state.getObjective());
    }

    private void refresh() {
        GameState state = engine.getState();
        mapPanel.showState(state);
        if (supplyStop != null && state.getLootMap().peek(supplyStop).isEmpty()) {
            supplyStop = null; // đã nhặt đồ ở đó, từ giờ đi thẳng tới mục tiêu
        }
        RouteResult route = routeToShow(state, supplyStop);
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
        statusPanel.showState(state, routeText(route, supplyStop));
        soundButton.setText(GameSound.isMuted() ? "Tiếng: tắt" : "Tiếng: bật");
        logArea.setText(lastMessages(state.getMessages()));
    }

    private static String routeText(RouteResult route, String supplyStop) {
        String routeText = "chưa có";
        if (route != null && route.isReachable()) {
            routeText = route.getHops() + " road, ~" + route.getEstimatedZombies() + " zombie";
        } else if (route != null) {
            routeText = "không có đường!";
        }
        if (supplyStop != null) {
            routeText += " · ghé " + supplyStop;
        }
        return routeText;
    }

    private static String lastMessages(List<String> messages) {
        StringBuilder text = new StringBuilder();
        int start = Math.max(0, messages.size() - LOG_LINES);
        for (int i = start; i < messages.size(); i++) {
            boolean newest = i == messages.size() - 1;
            text.append(newest ? "> " : "   ").append(messages.get(i)).append('\n');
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
        GameSound.enable();
        SwingUtilities.invokeLater(() -> new GameWindow(GameEngine.newRescueMission(chosenSeed)).setVisible(true));
    }
}
