package ui;

import combat.CombatAction;
import combat.CombatEncounter;
import game.GameEngine;
import game.GameState;
import game.LevelAlgorithm;
import game.MoveOutcome;
import game.ProgressStore;
import graph.BFS;
import graph.DFS;
import graph.RescueOrderPlanner;
import graph.RouteObjective;
import graph.RoutePlanner;
import graph.RouteResult;
import graph.RouteStrategy;
import graph.SearchStep;
import graph.SearchTrace;
import item.ItemType;
import model.GamePhase;
import model.Survivor;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.DefaultComboBoxModel;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.DefaultListCellRenderer;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.plaf.basic.BasicArrowButton;
import javax.swing.plaf.basic.BasicComboBoxUI;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

/**
 * Cửa sổ chính (D-06, D-09): màn hình chọn màn, rồi Map View + bảng mô phỏng thuật toán + Inventory
 * và Combat View của màn đang chơi.
 *
 * <p>Cửa sổ chỉ chuyển input của người chơi cho {@link GameEngine} rồi vẽ lại theo {@link GameState};
 * không tự trừ máu, đạn hay đổi road.
 *
 * <p>Luồng: chọn màn → bấm địa điểm kề trên bản đồ → {@code engine.move}. Nếu road có zombie thì
 * chuyển sang {@link CombatPanel}; khi trận kết thúc, gọi {@code engine.finishEncounter()} rồi quay lại
 * bản đồ. Thắng thì số sao được ghi vào {@link ProgressStore} và màn sau được mở.
 *
 * <p>Hướng dẫn (D-11): F1 mở {@link GuidePanel} ở mọi màn hình, trận đang đánh thì tạm dừng.
 * Người chưa thắng màn nào thì hướng dẫn tự mở lúc vào game và trước trận đầu tiên.
 */
public class GameWindow extends JFrame {

    private static final long serialVersionUID = 1L;

    /** Seed mặc định khi chạy không có tham số: cùng seed → cùng ván. */
    public static final long DEFAULT_SEED = 42L;
    /** Chờ một chút sau khi trận kết thúc để người chơi kịp thấy kết quả trước khi về bản đồ. */
    private static final int COMBAT_END_DELAY_MS = 1500;
    private static final int LOG_LINES = 5;
    private static final String LEVELS_CARD = "levels";
    private static final String MAP_CARD = "map";
    private static final String COMBAT_CARD = "combat";
    private static final String GUIDE_CARD = "guide";
    private static final int SIDE_WIDTH = 340;
    private static final int BUTTON_HEIGHT = 40;

    private transient GameEngine engine;
    private final transient ProgressStore progress;
    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    private final LevelSelectPanel levelSelect;
    private final CityMapPanel mapPanel = new CityMapPanel(this::onNodeClicked);
    private final AlgorithmPanel algorithmPanel = new AlgorithmPanel(this::onAlgorithmStep);
    private final InventoryPanel inventoryPanel = new InventoryPanel(this::onUseItem);
    private final StatusPanel statusPanel = new StatusPanel();
    private final JTextArea logArea = new JTextArea(LOG_LINES, 30);
    private final JComboBox<String> supplyBox = new JComboBox<>();
    /** Điểm tiếp tế người chơi muốn ghé, {@code null} nếu đi thẳng tới mục tiêu. */
    private String supplyStop;
    /** Bản đồ/vị trí lúc tính trace gần nhất: đổi thì tính lại trace cho bảng mô phỏng. */
    private String traceKey;
    /** Đã ghi sao của ván thắng này chưa (chỉ ghi một lần). */
    private boolean resultRecorded;
    private long nextSeed;
    private CombatPanel combatPanel;
    private Timer combatWatcher;
    private final GuidePanel guidePanel = new GuidePanel(this::closeGuide);
    /** Màn hình đang hiện, không tính hướng dẫn: đóng hướng dẫn thì quay về đây. */
    private String currentCard = LEVELS_CARD;
    /** Trận đang tạm dừng vì mở hướng dẫn, {@code null} nếu không có. */
    private transient CombatEncounter pausedByGuide;
    /** Đã tự mở trang đánh zombie cho người mới chưa (mỗi lần mở game một lần). */
    private boolean combatGuideShown;

    /**
     * Mở cửa sổ ở màn hình chọn màn.
     *
     * @param progress tiến độ đã lưu (sao, màn đã mở)
     * @param seed     seed của ván đầu tiên; mỗi ván sau dùng seed + 1
     * @throws IllegalArgumentException nếu progress null
     */
    public GameWindow(ProgressStore progress, long seed) {
        super("Last Route");
        if (progress == null) {
            throw new IllegalArgumentException("progress không được null");
        }
        this.progress = progress;
        this.nextSeed = seed;
        this.levelSelect = new LevelSelectPanel(progress, this::startLevel,
                () -> openGuide(GuidePages.START_PAGE, "Đóng"));
        levelSelect.showProgress(progress);
        root.add(levelSelect, LEVELS_CARD);
        root.add(buildMapScreen(), MAP_CARD);
        root.add(guidePanel, GUIDE_CARD);
        bindGuideKey();
        setContentPane(root);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        showCard(LEVELS_CARD);
        if (isNewPlayer()) {
            openGuide(GuidePages.START_PAGE, "Chọn màn");
        }
        pack();
        setLocationRelativeTo(null);
    }

    /** Ván đang chơi, {@code null} nếu chưa chọn màn. */
    public GameEngine getEngine() {
        return engine;
    }

    /** Bắt đầu màn {@code level} với seed kế tiếp và chuyển sang bản đồ. */
    public void startLevel(int level) {
        stopCombatWatcher();
        engine = GameEngine.newLevel(level, nextSeed);
        nextSeed++;
        supplyStop = null;
        traceKey = null;
        resultRecorded = false;
        supplyBox.setModel(new DefaultComboBoxModel<>(
                engine.getState().getLevel().getLootLocations().toArray(new String[0])));
        mapPanel.showWarning(null);
        showCard(MAP_CARD);
        refresh();
    }

    // =====================================================================
    //  Dựng giao diện
    // =====================================================================

    private JPanel buildMapScreen() {
        ThemeButton guide = new ThemeButton("Hướng dẫn (F1)", null);
        guide.setToolTipText("Xem cách chơi màn này");
        guide.addActionListener(event -> openGuideHere());
        mapPanel.setLayout(new FlowLayout(FlowLayout.LEFT, 12, 50)); // chừa dải cảnh báo trên cùng
        mapPanel.add(guide);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(buildLogPanel(), BorderLayout.CENTER);
        bottom.add(algorithmPanel, BorderLayout.EAST);
        JPanel left = new JPanel(new BorderLayout());
        left.add(mapPanel, BorderLayout.CENTER);
        left.add(bottom, BorderLayout.SOUTH);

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
        ThemeButton newGame = actionButton("Chơi lại", "new_game", "Chơi lại màn này", this::onNewGame);
        ThemeButton levels = new ThemeButton("Chọn màn", null);
        levels.setToolTipText("Về màn hình chọn màn");
        levels.addActionListener(event -> showLevelSelect());
        JPanel bottom = new JPanel(new GridLayout(1, 3, 6, 0));
        bottom.setOpaque(false);
        bottom.setAlignmentX(Component.LEFT_ALIGNMENT);
        bottom.setMaximumSize(new Dimension(Integer.MAX_VALUE, BUTTON_HEIGHT));
        bottom.add(newGame);
        bottom.add(levels);
        bottom.add(new VolumeBar());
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
            if (engine != null) {
                action.run();
                refresh();
            }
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
        boolean wasAmbushed = engine.getState().isAmbushTriggered();
        if (engine.rescue() && !wasAmbushed && engine.getState().isAmbushTriggered()) {
            mapPanel.showWarning("PHỤC KÍCH! Đường về " + engine.getState().getLevel().getSafeZone()
                    + " đã đổi, hãy tìm lối thoát!");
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
        startLevel(engine.getState().getLevel().getNumber());
    }

    private void showLevelSelect() {
        stopCombatWatcher();
        if (combatPanel != null) {
            root.remove(combatPanel);
            combatPanel = null;
        }
        levelSelect.showProgress(progress);
        showCard(LEVELS_CARD);
    }

    // =====================================================================
    //  Hướng dẫn chơi (D-11)
    // =====================================================================

    private void bindGuideKey() {
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("F1"), GUIDE_CARD);
        root.getActionMap().put(GUIDE_CARD, new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent event) {
                if (guidePanel.isVisible()) {
                    closeGuide();
                } else {
                    openGuideHere();
                }
            }
        });
    }

    // Mở đúng trang người chơi đang cần: đánh zombie, luật của màn đang chơi, hoặc trang đầu
    private void openGuideHere() {
        if (currentCard.equals(COMBAT_CARD)) {
            openGuide(GuidePages.COMBAT_PAGE, "Đánh tiếp");
        } else if (currentCard.equals(MAP_CARD)) {
            int level = engine.getState().getLevel().getNumber();
            openGuide(GuidePages.FIRST_LEVEL_PAGE + level - 1, "Chơi tiếp");
        } else {
            openGuide(GuidePages.START_PAGE, "Đóng");
        }
    }

    private void openGuide(int page, String closeText) {
        if (currentCard.equals(COMBAT_CARD)) {
            CombatEncounter encounter = combatPanel.getEncounter();
            if (encounter.isFinished()) {
                return; // sắp về bản đồ, không chen màn hình khác vào
            }
            if (!encounter.isPaused()) {
                combatPanel.getEngine().applyAction(encounter, CombatAction.PAUSE);
                pausedByGuide = encounter;
            }
        }
        guidePanel.open(page, closeText);
        cards.show(root, GUIDE_CARD);
        guidePanel.requestFocusInWindow();
    }

    private void closeGuide() {
        cards.show(root, currentCard);
        if (pausedByGuide != null) {
            combatPanel.getEngine().applyAction(pausedByGuide, CombatAction.PAUSE); // PAUSE lần hai là chạy tiếp
            pausedByGuide = null;
        }
        if (currentCard.equals(COMBAT_CARD)) {
            combatPanel.requestFocusInWindow();
        }
    }

    private void showCard(String card) {
        currentCard = card;
        cards.show(root, card);
    }

    private boolean isNewPlayer() {
        return progress.getStars(1) == 0;
    }

    // =====================================================================
    //  Combat
    // =====================================================================

    private void openCombat() {
        CombatEncounter encounter = engine.getState().getActiveEncounter();
        combatPanel = new CombatPanel(engine.getCombatEngine(), encounter);
        root.add(combatPanel, COMBAT_CARD);
        showCard(COMBAT_CARD);
        combatPanel.requestFocusInWindow();
        if (isNewPlayer() && !combatGuideShown) {
            combatGuideShown = true;
            openGuide(GuidePages.COMBAT_PAGE, "Vào trận");
        }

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
        showCard(MAP_CARD);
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
            recordWin();
            mapPanel.showWarning("CHIẾN THẮNG! " + starText(engine.getStars()) + "  Bấm \"Chọn màn\" để đi tiếp.");
        } else if (state.getPhase() == GamePhase.LOST) {
            mapPanel.showWarning("THẤT BẠI! Bấm \"Chơi lại\" để thử lần nữa.");
        }
        updateAlgorithm(state);
        inventoryPanel.showItems(state.getInventory().getItems());
        statusPanel.showState(state, routeText(route, supplyStop));
        logArea.setText(lastMessages(state.getMessages()));
    }

    // Ghi sao đúng một lần cho mỗi ván thắng
    private void recordWin() {
        if (!resultRecorded) {
            resultRecorded = true;
            progress.recordWin(engine.getState().getLevel().getNumber(), engine.getStars());
        }
    }

    private static String starText(int stars) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < 3; i++) {
            text.append(i < stars ? '★' : '☆');
        }
        return text.toString();
    }

    // =====================================================================
    //  Bảng mô phỏng thuật toán (L-08)
    // =====================================================================

    // Bản đồ hoặc vị trí đổi thì tính lại trace (trace cũ không còn đúng nữa). Hết ván thì giữ trace cuối.
    private void updateAlgorithm(GameState state) {
        if (state.getPhase().isOver()) {
            return;
        }
        String key = state.getGraph().getVersion() + "@" + state.getPlayer().getLocation() + "#" + state.getObjective();
        if (key.equals(traceKey)) {
            return;
        }
        traceKey = key;
        LevelAlgorithm algorithm = state.getLevel().getAlgorithm();
        algorithmPanel.setTrace(traceFor(state), traceTitle(state), containerKindFor(algorithm));
    }

    private void onAlgorithmStep(SearchStep step) {
        if (step == null) {
            mapPanel.setHighlight(null, null);
        } else {
            mapPanel.setHighlight(new HashSet<>(step.getVisited()), step.getContainer());
        }
    }

    /**
     * Trace cho bảng mô phỏng của màn đang chơi, tính từ vị trí hiện tại tới mục tiêu. Chỉ đọc state.
     * Màn 3 khi không còn ai chờ thì chiếu BFS về Safe Zone.
     */
    public static SearchTrace traceFor(GameState state) {
        String from = state.getPlayer().getLocation();
        String to = state.getObjective();
        switch (state.getLevel().getAlgorithm()) {
            case DFS_BACKTRACK:
                return DFS.traceLowestZombies(state.getGraph(), from, to);
            case RESCUE_ORDER:
                if (!state.getWaitingSurvivors().isEmpty()) {
                    return RescueOrderPlanner.trace(state.getGraph(), from, turnsLeftByLocation(state));
                }
                return BFS.trace(state.getGraph(), from, to, RouteStrategy.EMERGENCY);
            default:
                return BFS.trace(state.getGraph(), from, to, RouteStrategy.EMERGENCY);
        }
    }

    private static Map<String, Integer> turnsLeftByLocation(GameState state) {
        Map<String, Integer> turnsLeft = new HashMap<>();
        for (Survivor survivor : state.getWaitingSurvivors()) {
            turnsLeft.put(survivor.getLocation(), state.turnsLeftFor(survivor));
        }
        return turnsLeft;
    }

    /** Loại container bảng mô phỏng hiển thị cho mỗi thuật toán. */
    public static AlgorithmPanel.ContainerKind containerKindFor(LevelAlgorithm algorithm) {
        switch (algorithm) {
            case DFS_BACKTRACK:
                return AlgorithmPanel.ContainerKind.STACK;
            case RESCUE_ORDER:
                return AlgorithmPanel.ContainerKind.LIST;
            default:
                return AlgorithmPanel.ContainerKind.QUEUE;
        }
    }

    private static String traceTitle(GameState state) {
        String route = state.getPlayer().getLocation() + " → " + state.getObjective();
        switch (state.getLevel().getAlgorithm()) {
            case DFS_BACKTRACK:
                return "DFS quay lui: " + route;
            case RESCUE_ORDER:
                return state.getWaitingSurvivors().isEmpty() ? "BFS: " + route : "Insertion Sort: thứ tự cứu";
            default:
                return "BFS: " + route;
        }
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

    /** Mở game ở màn hình chọn màn. Tham số đầu tiên (nếu có) là seed. */
    public static void main(String[] args) {
        long seed = DEFAULT_SEED;
        if (args.length > 0) {
            seed = Long.parseLong(args[0]);
        }
        long chosenSeed = seed;
        GameSound.enable();
        ProgressStore progress = new ProgressStore(ProgressStore.DEFAULT_FILE);
        SwingUtilities.invokeLater(() -> new GameWindow(progress, chosenSeed).setVisible(true));
    }
}
