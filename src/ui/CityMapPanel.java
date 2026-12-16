package ui;

import game.GameState;
import graph.Graph;
import graph.SampleMaps;
import model.Node;
import model.Road;
import model.RoadStatus;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

/**
 * Bản đồ thành phố (Java2D): vẽ địa điểm, road theo trạng thái, số zombie, vị trí player/survivor,
 * route gợi ý và cảnh báo ambush.
 *
 * <p>Panel CHỈ HIỂN THỊ: đọc {@link GameState}, không đổi gì. Khi người chơi bấm vào một địa điểm,
 * panel báo cho {@link NodeClickListener}; GameEngine quyết định có đi được hay không.
 *
 * <p>Route overlay: bất kỳ ai (GameWindow, hoặc Long vẽ supply route) gọi {@link #setRoute}
 * với danh sách tên địa điểm để tô đường đó lên bản đồ.
 */
public class CityMapPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    /** Nơi nhận sự kiện bấm vào địa điểm. */
    public interface NodeClickListener {
        void onNodeClicked(String nodeName);
    }

    /** Bán kính vòng tròn địa điểm (px); bấm trong vòng này coi như bấm vào địa điểm. */
    public static final int NODE_RADIUS = 18;
    private static final int MARGIN = 50;

    private static final Color BACKGROUND = new Color(0x1B1E26);
    private static final Color TEXT = new Color(0xF4F0E7);
    private static final Color NODE_FILL = new Color(0x3A3F4B);
    private static final Color SAFE_ZONE_RING = new Color(0x4CD07D);
    private static final Color OBJECTIVE_RING = new Color(0xFFCE76);
    private static final Color ROUTE = new Color(80, 200, 255, 140);
    private static final Color PLAYER = new Color(0x4DA3FF);
    private static final Color SURVIVOR = new Color(0xFF7EB6);
    private static final Color LOOT = new Color(0xFFCE76);
    private static final Color WARNING_BACK = new Color(170, 20, 20, 220);
    private static final Font LABEL_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 13);
    private static final Font SMALL_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 11);
    private static final Font BANNER_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 18);

    private final transient NodeClickListener clickListener;
    private transient GameState state;
    private transient List<String> route = List.of();
    private String warning;

    /**
     * @throws IllegalArgumentException nếu {@code clickListener} là null
     */
    public CityMapPanel(NodeClickListener clickListener) {
        if (clickListener == null) {
            throw new IllegalArgumentException("clickListener không được null");
        }
        this.clickListener = clickListener;
        setPreferredSize(new Dimension(840, 600));
        setBackground(BACKGROUND);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                handleClick(event.getX(), event.getY());
            }
        });
    }

    // Tách riêng để constructor không gọi trực tiếp method có thể override
    private void handleClick(int x, int y) {
        String name = nodeAt(x, y);
        if (name != null) {
            clickListener.onNodeClicked(name);
        }
    }

    /** Hiển thị trạng thái game mới (gọi lại sau mỗi action). */
    public void showState(GameState newState) {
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
        int x = MARGIN + (int) Math.round((node.getX() - bounds[0]) * scale);
        int y = MARGIN + (int) Math.round((node.getY() - bounds[1]) * scale);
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

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (state == null) {
            return;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        drawRoute(g);
        drawRoads(g);
        drawNodes(g);
        drawCharacters(g);
        drawWarning(g);
        g.dispose();
    }

    private void drawRoads(Graphics2D g) {
        for (Road road : state.getGraph().getRoads()) {
            Point a = screenPosition(road.getEndpointA().getName());
            Point b = screenPosition(road.getEndpointB().getName());
            g.setColor(roadColor(road.getStatus()));
            if (road.getStatus() == RoadStatus.BLOCKED) {
                g.setStroke(new BasicStroke(3, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                        10, new float[]{8, 8}, 0));
                g.drawLine(a.x, a.y, b.x, b.y);
                drawCross(g, (a.x + b.x) / 2, (a.y + b.y) / 2);
            } else {
                g.setStroke(new BasicStroke(4));
                g.drawLine(a.x, a.y, b.x, b.y);
            }
            if (road.getZombieCount() > 0) {
                drawZombieBadge(g, (a.x + b.x) / 2, (a.y + b.y) / 2, road.getZombieCount());
            }
        }
    }

    /** Màu road theo trạng thái: xanh an toàn, cam nguy hiểm, đỏ đầy zombie, xám bị chặn. */
    static Color roadColor(RoadStatus status) {
        switch (status) {
            case SAFE:
                return new Color(0x4CD07D);
            case DANGEROUS:
                return new Color(0xF0A040);
            case INFESTED:
                return new Color(0xE04848);
            default:
                return new Color(0x80838C);
        }
    }

    private static void drawCross(Graphics2D g, int x, int y) {
        g.setStroke(new BasicStroke(4));
        g.setColor(new Color(0xE04848));
        g.drawLine(x - 7, y - 7, x + 7, y + 7);
        g.drawLine(x - 7, y + 7, x + 7, y - 7);
    }

    private static void drawZombieBadge(Graphics2D g, int x, int y, int zombies) {
        String text = "Z " + zombies;
        g.setFont(SMALL_FONT);
        FontMetrics metrics = g.getFontMetrics();
        int width = metrics.stringWidth(text) + 10;
        g.setColor(new Color(0x2A0E0E));
        g.fillRoundRect(x - width / 2, y - 9, width, 18, 9, 9);
        g.setColor(TEXT);
        g.drawString(text, x - metrics.stringWidth(text) / 2, y + 4);
    }

    private void drawRoute(Graphics2D g) {
        Stroke wide = new BasicStroke(14, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        g.setStroke(wide);
        g.setColor(ROUTE);
        for (int i = 0; i + 1 < route.size(); i++) {
            Point a = screenPosition(route.get(i));
            Point b = screenPosition(route.get(i + 1));
            if (a != null && b != null) {
                g.drawLine(a.x, a.y, b.x, b.y);
            }
        }
    }

    private void drawNodes(Graphics2D g) {
        g.setFont(LABEL_FONT);
        for (String name : state.getGraph().getNodeNames()) {
            Point p = screenPosition(name);
            g.setColor(NODE_FILL);
            g.fillOval(p.x - NODE_RADIUS, p.y - NODE_RADIUS, 2 * NODE_RADIUS, 2 * NODE_RADIUS);
            drawRing(g, name, p);
            if (!state.getLootMap().peek(name).isEmpty()) {
                g.setColor(LOOT); // ô vàng nhỏ: còn đồ chưa nhặt
                g.fillRect(p.x + NODE_RADIUS - 8, p.y - NODE_RADIUS, 9, 9);
            }
            g.setColor(TEXT);
            FontMetrics metrics = g.getFontMetrics();
            g.drawString(name, p.x - metrics.stringWidth(name) / 2, p.y + NODE_RADIUS + 15);
        }
    }

    // Viền vàng: mục tiêu hiện tại; viền xanh: safe zone
    private void drawRing(Graphics2D g, String name, Point p) {
        Color ring = null;
        if (name.equals(state.getObjective())) {
            ring = OBJECTIVE_RING;
        } else if (SampleMaps.SAFE_ZONES.contains(name)) {
            ring = SAFE_ZONE_RING;
        }
        if (ring != null) {
            g.setColor(ring);
            g.setStroke(new BasicStroke(3));
            g.drawOval(p.x - NODE_RADIUS - 3, p.y - NODE_RADIUS - 3, 2 * NODE_RADIUS + 6, 2 * NODE_RADIUS + 6);
        }
    }

    private void drawCharacters(Graphics2D g) {
        Point player = screenPosition(state.getPlayer().getLocation());
        Point survivor = screenPosition(state.getSurvivor().getLocation());
        if (state.getSurvivor().isAlive()) {
            drawMarker(g, survivor.x + 9, survivor.y, SURVIVOR, "S");
        }
        drawMarker(g, player.x - 9, player.y, PLAYER, "P");
    }

    private static void drawMarker(Graphics2D g, int x, int y, Color color, String letter) {
        g.setColor(color);
        g.fillOval(x - 9, y - 9, 18, 18);
        g.setColor(Color.BLACK);
        g.setFont(SMALL_FONT);
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(letter, x - metrics.stringWidth(letter) / 2, y + 4);
    }

    private void drawWarning(Graphics2D g) {
        if (warning == null) {
            return;
        }
        g.setColor(WARNING_BACK);
        g.fillRect(0, 0, getWidth(), 36);
        g.setColor(TEXT);
        g.setFont(BANNER_FONT);
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(warning, (getWidth() - metrics.stringWidth(warning)) / 2, 25);
    }
}
