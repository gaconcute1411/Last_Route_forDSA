package ui;

import game.GameState;
import graph.Graph;
import model.Edge;
import model.Node;
import model.Road;
import model.Survivor;
import model.RoadStatus;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Bản đồ thành phố (Java2D): ảnh nền, địa điểm, road theo trạng thái, số zombie, vị trí
 * player/survivor, route gợi ý và cảnh báo ambush.
 *
 * <p>Panel CHỈ HIỂN THỊ: đọc {@link GameState}, không đổi gì. Khi người chơi bấm vào một địa điểm,
 * panel báo cho {@link NodeClickListener}; GameEngine quyết định có đi được hay không.
 *
 * <p>Route overlay: bất kỳ ai (GameWindow, hoặc Long vẽ supply route) gọi {@link #setRoute}
 * với danh sách tên địa điểm để tô đường đó lên bản đồ.
 *
 * <p>Mô phỏng thuật toán (D-08): {@link #setHighlight} tô các node đã thăm và đánh số các node đang
 * nằm trong Queue/Stack; {@link #setRegions} tô mỗi thành phần liên thông một màu.
 *
 * <p>Chuyển động (route chảy, road đỏ nhấp nháy, nhân vật đi) chỉ là hình ảnh, tính từ đồng hồ.
 */
public class CityMapPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    /** Nơi nhận sự kiện bấm vào địa điểm. */
    public interface NodeClickListener {
        void onNodeClicked(String nodeName);
    }

    /** Bán kính vòng tròn địa điểm (px); bấm trong vòng này coi như bấm vào địa điểm. */
    public static final int NODE_RADIUS = 26;
    private static final int MARGIN = 64;
    private static final int FRAME_MS = 50;
    /** Thời gian nhân vật đi hết một road trên màn hình. */
    private static final int WALK_MS = 700;
    private static final int PERSON_SIZE = 52;
    private static final int SPRITE_SIZE = 256;
    /** Màu tô từng thành phần liên thông (vùng thứ i dùng màu i, hết màu thì quay vòng). */
    private static final Color[] REGION_COLORS = {
            new Color(80, 200, 255), new Color(255, 170, 60), new Color(170, 120, 255),
            new Color(120, 230, 120), new Color(255, 110, 150)};
    private static final Color VISITED_FILL = new Color(80, 200, 255, 90);
    /**
     * Địa điểm của màn 1–4 chưa có ảnh riêng: mượn ảnh của địa điểm cùng kiểu ở bản đồ thành phố.
     */
    private static final Map<String, String> ICON_OF = Map.ofEntries(
            Map.entry("Pharmacy", "Hospital"), Map.entry("Parking", "Highway"), Map.entry("Market", "Store"),
            Map.entry("Garage", "Factory"), Map.entry("Bridge", "Highway"), Map.entry("Checkpoint", "SafeZone"),
            Map.entry("Camp", "Church"), Map.entry("Alley", "Apartment"), Map.entry("Subway", "Highway"),
            Map.entry("Clinic", "Hospital"), Map.entry("Mall", "Store"), Map.entry("Tunnel", "Highway"),
            Map.entry("Plaza", "Stadium"), Map.entry("Farm", "Harbor"), Map.entry("Shelter", "Bunker"),
            Map.entry("Motel", "Apartment"), Map.entry("Depot", "Factory"), Map.entry("Library", "School"),
            Map.entry("Docks", "Harbor"), Map.entry("Mill", "Factory"), Map.entry("Tower", "Police"),
            Map.entry("Museum", "Church"), Map.entry("Rail", "Airport"), Map.entry("Arena", "Stadium"),
            Map.entry("Haven", "SafeZone"), Map.entry("Bakery", "Store"), Map.entry("Pool", "Stadium"),
            Map.entry("Bank", "Police"), Map.entry("Hotel", "Apartment"), Map.entry("Cinema", "School"),
            Map.entry("Lab", "Hospital"), Map.entry("Zoo", "Harbor"), Map.entry("Mart", "Store"),
            Map.entry("Dock", "Harbor"), Map.entry("Fort", "Bunker"));

    private static final Color NODE_FILL = new Color(15, 22, 30, 225);
    private static final Color ROAD_SHADOW = new Color(0, 0, 0, 170);
    private static final Color ROUTE_GLOW = new Color(80, 200, 255, 85);
    private static final Color ROUTE_FLOW = new Color(225, 248, 255, 235);
    private static final Color WARNING_BACK = new Color(150, 18, 24, 225);
    private static final Font LABEL_FONT = UiTheme.font(Font.BOLD, 13);
    private static final Font SMALL_FONT = UiTheme.font(Font.BOLD, 12);
    private static final Font BANNER_FONT = UiTheme.font(Font.BOLD, 18);

    private static final BasicStroke ROUND_14 = roundStroke(14);
    private static final BasicStroke ROUND_9 = roundStroke(9);
    private static final BasicStroke ROUND_4 = roundStroke(4);
    private static final BasicStroke ROUND_2 = roundStroke(2);
    private static final BasicStroke BLOCKED_STROKE = new BasicStroke(3, BasicStroke.CAP_BUTT,
            BasicStroke.JOIN_MITER, 10, new float[]{8, 8}, 0);

    private final transient NodeClickListener clickListener;
    private transient GameState state;
    private transient List<String> route = List.of();
    private String warning;
    private transient Set<String> highlighted = Set.of();
    private transient List<String> container = List.of();
    private transient List<Set<String>> regions = List.of();

    // ----- Chỉ dùng để vẽ -----
    private final Timer animation = new Timer(FRAME_MS, event -> onFrame());
    private transient BufferedImage scaledBackground;
    private String hoveredNode;
    private String shownLocation;
    private String walkFrom;
    private long walkStartMs;

    /**
     * @throws IllegalArgumentException nếu {@code clickListener} là null
     */
    public CityMapPanel(NodeClickListener clickListener) {
        if (clickListener == null) {
            throw new IllegalArgumentException("clickListener không được null");
        }
        this.clickListener = clickListener;
        setPreferredSize(new Dimension(880, 610));
        setBackground(UiTheme.BACKGROUND);
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                handleClick(event.getX(), event.getY());
            }

            @Override
            public void mouseMoved(MouseEvent event) {
                handleHover(nodeAt(event.getX(), event.getY()));
            }

            @Override
            public void mouseExited(MouseEvent event) {
                handleHover(null);
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    // Tách riêng để constructor không gọi trực tiếp method có thể override
    private void handleClick(int x, int y) {
        String name = nodeAt(x, y);
        if (name != null) {
            GameSound.play(GameSound.Sound.CLICK, 0.8);
            clickListener.onNodeClicked(name);
        }
    }

    private void handleHover(String nodeName) {
        hoveredNode = nodeName;
        int cursor = nodeName == null ? Cursor.DEFAULT_CURSOR : Cursor.HAND_CURSOR;
        setCursor(Cursor.getPredefinedCursor(cursor));
    }

    @Override
    public void addNotify() {
        super.addNotify();
        animation.start();
    }

    @Override
    public void removeNotify() {
        animation.stop();
        super.removeNotify();
    }

    // Bản đồ bị màn combat che thì không cần vẽ lại
    private void onFrame() {
        if (isShowing()) {
            repaint();
        }
    }

    /** Hiển thị trạng thái game mới (gọi lại sau mỗi action). */
    public void showState(GameState newState) {
        String location = newState.getPlayer().getLocation();
        boolean sameGame = newState == state;
        if (sameGame && !location.equals(shownLocation)) {
            walkFrom = shownLocation;
            walkStartMs = System.currentTimeMillis();
        } else if (!sameGame) {
            walkFrom = null; // ván mới: đứng sẵn ở điểm xuất phát
        }
        shownLocation = location;
        this.state = newState;
        repaint();
    }

    /**
     * Tô một route lên bản đồ. {@code null} hoặc rỗng để xóa.
     *
     * @param nodeIds tên các địa điểm theo thứ tự đi
     */
    public void setRoute(List<String> nodeIds) {
        if (nodeIds == null) {
            route = List.of();
        } else {
            route = List.copyOf(nodeIds);
        }
        repaint();
    }

    /** Route đang được tô (chỉ đọc). */
    public List<String> getRoute() {
        return route;
    }

    /** Hiện dải cảnh báo đỏ trên đầu bản đồ (ví dụ ambush). {@code null} để ẩn. */
    public void showWarning(String text) {
        this.warning = text;
        repaint();
    }

    public String getWarning() {
        return warning;
    }

    /**
     * Tô bước hiện tại của thuật toán (D-08): node trong {@code visited} được tô xanh, node trong
     * {@code container} được đánh số theo vị trí trong Queue/Stack (1 = đầu hàng đợi / đáy stack).
     * Truyền {@code null} để xóa.
     */
    public void setHighlight(Set<String> visited, List<String> container) {
        this.highlighted = visited == null ? Set.of() : Set.copyOf(visited);
        this.container = container == null ? List.of() : List.copyOf(container);
        repaint();
    }

    /**
     * Tô mỗi thành phần liên thông một màu (màn 3). {@code null} hoặc rỗng để xóa.
     */
    public void setRegions(List<Set<String>> components) {
        this.regions = components == null ? List.of() : List.copyOf(components);
        repaint();
    }

    /** Các node đang được tô là đã thăm (chỉ đọc). */
    public Set<String> getHighlighted() {
        return highlighted;
    }

    /** Các vùng đang được tô (chỉ đọc). */
    public List<Set<String>> getRegions() {
        return regions;
    }

    // =====================================================================
    //  Chuyển tọa độ bản đồ → màn hình
    // =====================================================================

    /**
     * Vị trí trên màn hình của một địa điểm, co giãn theo kích thước panel.
     *
     * @return {@code null} nếu chưa có state hoặc tên không tồn tại
     */
    public Point screenPosition(String nodeName) {
        if (state == null || nodeName == null) {
            return null;
        }
        Graph graph = state.getGraph();
        Node node = graph.getNode(nodeName);
        if (node == null) {
            return null;
        }
        int[] bounds = mapBounds(graph); // minX, minY, maxX, maxY
        double scale = scale(bounds);
        // Phần trống còn dư chia đều hai bên để bản đồ nằm giữa panel
        double left = (getWidth() - (bounds[2] - bounds[0]) * scale) / 2;
        double top = (getHeight() - (bounds[3] - bounds[1]) * scale) / 2;
        int x = (int) Math.round(left + (node.getX() - bounds[0]) * scale);
        int y = (int) Math.round(top + (node.getY() - bounds[1]) * scale);
        return new Point(x, y);
    }

    /**
     * Địa điểm tại điểm bấm (trong bán kính {@link #NODE_RADIUS}), {@code null} nếu bấm vào chỗ trống.
     * O(V).
     */
    public String nodeAt(int x, int y) {
        if (state == null) {
            return null;
        }
        for (String name : state.getGraph().getNodeNames()) {
            Point p = screenPosition(name);
            if (p.distance(x, y) <= NODE_RADIUS) {
                return name;
            }
        }
        return null;
    }

    // Khung chữ nhật nhỏ nhất chứa mọi địa điểm: {minX, minY, maxX, maxY}
    private static int[] mapBounds(Graph graph) {
        int[] bounds = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
        for (String name : graph.getNodeNames()) {
            Node node = graph.getNode(name);
            bounds[0] = Math.min(bounds[0], node.getX());
            bounds[1] = Math.min(bounds[1], node.getY());
            bounds[2] = Math.max(bounds[2], node.getX());
            bounds[3] = Math.max(bounds[3], node.getY());
        }
        return bounds;
    }

    // Cùng một tỉ lệ cho hai trục để bản đồ không bị méo
    private double scale(int[] bounds) {
        double mapWidth = Math.max(1, bounds[2] - bounds[0]);
        double mapHeight = Math.max(1, bounds[3] - bounds[1]);
        double scaleX = (getWidth() - 2.0 * MARGIN) / mapWidth;
        double scaleY = (getHeight() - 2.0 * MARGIN) / mapHeight;
        return Math.max(0.1, Math.min(scaleX, scaleY));
    }

    // =====================================================================
    //  Vẽ
    // =====================================================================

    private static BasicStroke roundStroke(float width) {
        return new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (state == null) {
            return;
        }
        long now = System.currentTimeMillis();
        Graphics2D g = (Graphics2D) graphics.create();
        UiTheme.useSmoothDrawing(g);
        drawBackground(g);
        drawRouteLine(g, ROUND_14, ROUTE_GLOW);
        drawRoads(g, now);
        drawRouteLine(g, flowStroke(now), ROUTE_FLOW);
        drawZombieBadges(g);
        drawNodes(g, now);
        drawCharacters(g, now);
        drawLegend(g);
        drawWarning(g, now);
        g.dispose();
    }

    private void drawBackground(Graphics2D g) {
        BufferedImage picture = UiTheme.image("ui/map_background.jpg");
        if (picture == null) {
            return; // còn màu nền của panel
        }
        double pixelScale = g.getTransform().getScaleX(); // màn hình phóng 125% thì cần nhiều pixel hơn
        int pixelW = Math.max(1, (int) Math.ceil(getWidth() * pixelScale));
        int pixelH = Math.max(1, (int) Math.ceil(getHeight() * pixelScale));
        if (scaledBackground == null || scaledBackground.getWidth() != pixelW
                || scaledBackground.getHeight() != pixelH) {
            scaledBackground = coverImage(picture, pixelW, pixelH);
        }
        // Ảnh đã đúng số pixel màn hình, không cần làm mịn lại mỗi khung hình
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(scaledBackground, 0, 0, getWidth(), getHeight(), null);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    }

    // Phóng ảnh phủ kín khung w x h, giữ tỉ lệ, cắt phần thừa. Chỉ chạy lại khi đổi kích thước.
    private static BufferedImage coverImage(BufferedImage picture, int w, int h) {
        double scale = Math.max(w / (double) picture.getWidth(), h / (double) picture.getHeight());
        int drawW = (int) Math.ceil(picture.getWidth() * scale);
        int drawH = (int) Math.ceil(picture.getHeight() * scale);
        BufferedImage result = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = result.createGraphics();
        UiTheme.useSmoothDrawing(g);
        g.drawImage(picture, (w - drawW) / 2, (h - drawH) / 2, drawW, drawH, null);
        // Tối dần ở mép trên và dưới để chữ dễ đọc
        Color dark = new Color(5, 8, 12, 170);
        Color clear = new Color(5, 8, 12, 0);
        g.setPaint(new GradientPaint(0, 0, dark, 0, h * 0.22f, clear));
        g.fillRect(0, 0, w, h);
        g.setPaint(new GradientPaint(0, h * 0.78f, clear, 0, h, dark));
        g.fillRect(0, 0, w, h);
        g.dispose();
        return result;
    }

    private void drawRoads(Graphics2D g, long now) {
        for (Road road : state.getGraph().getRoads()) {
            Point a = screenPosition(road.getEndpointA().getName());
            Point b = screenPosition(road.getEndpointB().getName());
            drawLine(g, a, b, ROUND_9, ROAD_SHADOW);
            Color color = roadColor(road.getStatus());
            if (road.getStatus() == RoadStatus.BLOCKED) {
                drawLine(g, a, b, BLOCKED_STROKE, color);
                drawCross(g, (a.x + b.x) / 2, (a.y + b.y) / 2);
                continue;
            }
            if (road.getStatus() == RoadStatus.INFESTED) {
                int glow = (int) (75 + 40 * Math.sin(now * 2 * Math.PI / 1200));
                drawLine(g, a, b, ROUND_14, UiTheme.alpha(color, glow));
            }
            drawLine(g, a, b, ROUND_4, color);
        }
    }

    private static void drawLine(Graphics2D g, Point a, Point b, BasicStroke stroke, Color color) {
        g.setStroke(stroke);
        g.setColor(color);
        g.drawLine(a.x, a.y, b.x, b.y);
    }

    /** Màu road theo trạng thái: xanh an toàn, cam nguy hiểm, đỏ đầy zombie, xám bị chặn. */
    static Color roadColor(RoadStatus status) {
        switch (status) {
            case SAFE:
                return UiTheme.ACCENT;
            case DANGEROUS:
                return UiTheme.DANGER;
            case INFESTED:
                return UiTheme.RED;
            default:
                return UiTheme.BLOCKED;
        }
    }

    private static void drawCross(Graphics2D g, int x, int y) {
        g.setStroke(ROUND_4);
        g.setColor(UiTheme.RED);
        g.drawLine(x - 7, y - 7, x + 7, y + 7);
        g.drawLine(x - 7, y + 7, x + 7, y - 7);
    }

    private void drawRouteLine(Graphics2D g, BasicStroke stroke, Color color) {
        for (int i = 0; i + 1 < route.size(); i++) {
            Point a = screenPosition(route.get(i));
            Point b = screenPosition(route.get(i + 1));
            if (a != null && b != null) {
                drawLine(g, a, b, stroke, color);
            }
        }
    }

    // Nét đứt dịch dần theo thời gian nên trông như đang chảy về phía mục tiêu
    private static BasicStroke flowStroke(long now) {
        float length = 24;
        float phase = length - (now / 30) % (int) length;
        return new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10,
                new float[]{8, length - 8}, phase);
    }

    private void drawZombieBadges(Graphics2D g) {
        for (Road road : state.getGraph().getRoads()) {
            if (road.getZombieCount() > 0) {
                Point a = screenPosition(road.getEndpointA().getName());
                Point b = screenPosition(road.getEndpointB().getName());
                drawZombieBadge(g, (a.x + b.x) / 2, (a.y + b.y) / 2, road);
            }
        }
    }

    private static void drawZombieBadge(Graphics2D g, int x, int y, Road road) {
        String text = String.valueOf(road.getZombieCount());
        g.setFont(SMALL_FONT);
        FontMetrics metrics = g.getFontMetrics();
        int width = 32 + metrics.stringWidth(text);
        int left = x - width / 2;
        UiTheme.drawFrame(g, left, y - 12, width, 24, UiTheme.PANEL_GLASS, roadColor(road.getStatus()));
        BufferedImage zombie = UiTheme.image("ui/icon_zombie.png");
        if (zombie == null) {
            g.drawString("Z", left + 9, y + 5);
        }
        UiTheme.drawIcon(g, zombie, left + 3, y - 11, 22);
        g.setColor(UiTheme.TEXT);
        g.drawString(text, left + 26, y + 5);
    }

    private void drawNodes(Graphics2D g, long now) {
        for (String name : state.getGraph().getNodeNames()) {
            Point p = screenPosition(name);
            boolean hovered = name.equals(hoveredNode);
            drawPulse(g, name, p, now);
            int r = hovered ? NODE_RADIUS + 3 : NODE_RADIUS;
            g.setColor(NODE_FILL);
            g.fillOval(p.x - r, p.y - r, 2 * r, 2 * r);
            drawAlgorithmFill(g, name, p, r);
            g.setStroke(ROUND_2);
            g.setColor(hovered ? UiTheme.TEXT : ringColor(name));
            g.drawOval(p.x - r, p.y - r, 2 * r, 2 * r);
            UiTheme.drawIcon(g, UiTheme.image("locations/" + iconName(name) + ".png"),
                    p.x - r + 4, p.y - r + 3, 2 * r - 8);
            if (!state.getLootMap().peek(name).isEmpty()) {
                UiTheme.drawIcon(g, UiTheme.image("ui/icon_supply.png"), p.x + r - 14, p.y - r - 6, 24);
            }
            drawContainerBadge(g, name, p, r);
            drawNodeLabel(g, name, p, r);
        }
    }

    private static String iconName(String name) {
        return ICON_OF.getOrDefault(name, name);
    }

    // Màu vùng liên thông (nếu có) rồi lớp xanh của node đã thăm
    private void drawAlgorithmFill(Graphics2D g, String name, Point p, int r) {
        for (int i = 0; i < regions.size(); i++) {
            if (regions.get(i).contains(name)) {
                g.setColor(UiTheme.alpha(REGION_COLORS[i % REGION_COLORS.length], 130));
                g.fillOval(p.x - r, p.y - r, 2 * r, 2 * r);
            }
        }
        if (highlighted.contains(name)) {
            g.setColor(VISITED_FILL);
            g.fillOval(p.x - r, p.y - r, 2 * r, 2 * r);
        }
    }

    // Số thứ tự trong Queue/Stack ở góc trái trên của node
    private void drawContainerBadge(Graphics2D g, String name, Point p, int r) {
        int index = container.indexOf(name);
        if (index < 0) {
            return;
        }
        String text = String.valueOf(index + 1);
        int x = p.x - r - 6;
        int y = p.y - r - 6;
        g.setColor(UiTheme.GOLD);
        g.fillOval(x, y, 22, 22);
        g.setColor(Color.BLACK);
        g.setFont(SMALL_FONT);
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, x + 11 - metrics.stringWidth(text) / 2, y + 16);
    }

    private static void drawNodeLabel(Graphics2D g, String name, Point p, int r) {
        g.setFont(LABEL_FONT);
        int x = p.x - g.getFontMetrics().stringWidth(name) / 2;
        int y = p.y + r + 16;
        g.setColor(Color.BLACK);
        g.drawString(name, x + 1, y + 1);
        g.drawString(name, x - 1, y + 1);
        g.setColor(UiTheme.TEXT);
        g.drawString(name, x, y);
    }

    // Viền vàng: mục tiêu hiện tại; viền xanh: safe zone của màn; viền sáng: kề người chơi; còn lại xám
    private Color ringColor(String name) {
        if (name.equals(state.getObjective())) {
            return UiTheme.GOLD;
        }
        if (name.equals(state.getLevel().getSafeZone())) {
            return UiTheme.ACCENT;
        }
        return isNextToPlayer(name) ? UiTheme.PLAYER : UiTheme.BORDER;
    }

    private boolean isNextToPlayer(String name) {
        for (Edge edge : state.getGraph().getNeighbors(state.getPlayer().getLocation())) {
            if (edge.getDestination().getName().equals(name)) {
                return edge.getStatus() != RoadStatus.BLOCKED;
            }
        }
        return false;
    }

    // Sóng radar lan ra từ chỗ người chơi (xanh) và từ mục tiêu (vàng), mỗi nhịp 1,5 giây
    private void drawPulse(Graphics2D g, String name, Point p, long now) {
        Color color;
        if (name.equals(state.getPlayer().getLocation())) {
            color = UiTheme.PLAYER;
        } else if (name.equals(state.getObjective())) {
            color = UiTheme.GOLD;
        } else {
            return;
        }
        double progress = (now % 1500) / 1500.0;
        int r = NODE_RADIUS + (int) (24 * progress);
        g.setStroke(ROUND_2);
        g.setColor(UiTheme.alpha(color, (int) (200 * (1 - progress))));
        g.drawOval(p.x - r, p.y - r, 2 * r, 2 * r);
    }

    private void drawCharacters(Graphics2D g, long now) {
        Point target = screenPosition(state.getPlayer().getLocation());
        Point player = walkingPosition(target, now);
        boolean walking = !player.equals(target);
        Set<Survivor> onVehicle = new HashSet<>(state.getVehicle());
        int shift = 0; // người trên xe đứng lệch nhau một chút để không chồng lên nhau
        for (Survivor survivor : state.getSurvivors()) {
            if (!survivor.isAlive()) {
                continue;
            }
            Point spot = screenPosition(survivor.getLocation());
            boolean survivorWalking = walking && onVehicle.contains(survivor);
            if (survivorWalking) {
                spot = player;
            }
            int offset = 0;
            if (onVehicle.contains(survivor)) {
                offset = shift;
                shift += 14;
            }
            drawPerson(g, "SURVIVOR", spot.x + 25 + offset, spot.y, UiTheme.SURVIVOR, survivorWalking, now);
        }
        drawPerson(g, "PLAYER", player.x - 25, player.y, UiTheme.PLAYER, walking, now);
    }

    // Điểm trên đoạn thẳng từ nơi cũ tới nơi mới, tỉ lệ theo thời gian đã đi
    private Point walkingPosition(Point target, long now) {
        Point start = screenPosition(walkFrom);
        double progress = (now - walkStartMs) / (double) WALK_MS;
        if (start == null || progress >= 1) {
            return target;
        }
        int x = (int) Math.round(start.x + (target.x - start.x) * progress);
        int y = (int) Math.round(start.y + (target.y - start.y) * progress);
        return new Point(x, y);
    }

    // Sprite sheet: hàng 0 đứng yên, hàng 1 đi bộ, mỗi hàng 8 khung hình
    private static void drawPerson(Graphics2D g, String sheet, int x, int y, Color color,
                                   boolean walking, long now) {
        g.setColor(UiTheme.alpha(color, 90));
        g.fillOval(x - 15, y + 18, 30, 11);
        g.setStroke(ROUND_2);
        g.setColor(color);
        g.drawOval(x - 15, y + 18, 30, 11);
        BufferedImage image = UiTheme.image("characters/" + sheet + ".png");
        if (image == null) {
            g.fillOval(x - 9, y - 9, 18, 18);
            return;
        }
        int column = (int) (now / 125 % 8) * SPRITE_SIZE;
        int row = walking ? SPRITE_SIZE : 0;
        int left = x - PERSON_SIZE / 2;
        int top = y + 25 - PERSON_SIZE;
        g.drawImage(image, left, top, left + PERSON_SIZE, top + PERSON_SIZE,
                column, row, column + SPRITE_SIZE, row + SPRITE_SIZE, null);
    }

    // Chú thích màu road ở góc dưới trái; panel quá nhỏ thì bỏ để không che bản đồ
    private void drawLegend(Graphics2D g) {
        if (getWidth() < 600 || getHeight() < 500) {
            return;
        }
        String[] names = {"An toàn", "Nguy hiểm", "Đầy zombie", "Bị chặn"};
        RoadStatus[] statuses = {RoadStatus.SAFE, RoadStatus.DANGEROUS, RoadStatus.INFESTED, RoadStatus.BLOCKED};
        int y = getHeight() - 22;
        int x = 18;
        g.setFont(SMALL_FONT);
        for (int i = 0; i < names.length; i++) {
            g.setColor(roadColor(statuses[i]));
            g.fillRoundRect(x, y - 6, 20, 5, 5, 5);
            g.setColor(UiTheme.TEXT_DIM);
            g.drawString(names[i], x + 26, y);
            x += 46 + g.getFontMetrics().stringWidth(names[i]);
        }
    }

    private void drawWarning(Graphics2D g, long now) {
        if (warning == null) {
            return;
        }
        int pulse = (int) (30 * Math.sin(now * 2 * Math.PI / 900));
        g.setColor(UiTheme.alpha(WARNING_BACK, WARNING_BACK.getAlpha() + pulse - 10));
        g.fillRect(0, 0, getWidth(), 40);
        g.setColor(UiTheme.RED);
        g.fillRect(0, 40, getWidth(), 2);
        g.setColor(UiTheme.TEXT);
        g.setFont(BANNER_FONT);
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(warning, (getWidth() - metrics.stringWidth(warning)) / 2, 27);
    }
}
