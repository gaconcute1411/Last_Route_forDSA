package ui;

import graph.SearchStep;
import graph.SearchTrace;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Bảng mô phỏng thuật toán (L-08): cho người chơi bấm "Bước tiếp" để xem BFS/DFS/sắp xếp chạy
 * từng bước, kèm Queue hoặc Stack lúc đó.
 *
 * <p>Panel CHỈ ĐỌC {@link SearchTrace} đã ghi sẵn: không chạy lại thuật toán, không sửa Graph.
 * Mỗi lần đổi bước, panel báo cho {@link StepListener} để bản đồ tô node đã thăm, đánh số
 * node trong container và tô vùng liên thông.
 */
public class AlgorithmPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    /** Thời gian giữa hai bước khi tự chạy. */
    public static final int AUTO_STEP_MS = 600;
    private static final int BOX_WIDTH = 64;
    private static final int BOX_HEIGHT = 24;
    private static final Font TITLE_FONT = UiTheme.font(Font.BOLD, 14);
    private static final Font TEXT_FONT = UiTheme.font(Font.PLAIN, 13);
    private static final Font BOX_FONT = UiTheme.font(Font.BOLD, 11);

    /** Loại container, quyết định cách đọc danh sách và lời mô tả bước. */
    public enum ContainerKind {
        /** Hàng đợi: phần tử 0 là đầu hàng (ra trước). */
        QUEUE,
        /** Ngăn xếp: phần tử cuối là đỉnh (ra trước). */
        STACK,
        /** Danh sách đang sắp xếp. */
        LIST
    }

    /** Nơi nhận bước mới (bản đồ dùng để tô). */
    public interface StepListener {
        /**
         * @param step    bước đang hiện, {@code null} khi chưa có trace
         * @param regions các vùng liên thông đã tìm được tới bước này (rỗng nếu trace không chia vùng)
         */
        void onStep(SearchStep step, List<Set<String>> regions);
    }

    private final transient StepListener listener;
    private final Timer autoTimer = new Timer(AUTO_STEP_MS, event -> autoStep());
    private final ThemeButton autoButton = new ThemeButton("Tự chạy", null);
    private transient SearchTrace trace;
    private String title = "Mô phỏng thuật toán";
    private ContainerKind kind = ContainerKind.QUEUE;
    private int index = 0;

    /**
     * @throws IllegalArgumentException nếu listener null
     */
    public AlgorithmPanel(StepListener listener) {
        if (listener == null) {
            throw new IllegalArgumentException("listener không được null");
        }
        this.listener = listener;
        setLayout(new BorderLayout());
        setBackground(UiTheme.PANEL);
        setBorder(BorderFactory.createMatteBorder(2, 2, 0, 0, UiTheme.BORDER));
        setPreferredSize(new Dimension(470, 150));
        add(buildButtons(), BorderLayout.SOUTH);
    }

    private JPanel buildButtons() {
        JPanel buttons = new JPanel(new GridLayout(1, 3, 6, 0));
        buttons.setOpaque(false);
        buttons.setBorder(BorderFactory.createEmptyBorder(4, 8, 8, 8));
        ThemeButton next = new ThemeButton("Bước tiếp", null);
        next.addActionListener(event -> next());
        autoButton.addActionListener(event -> toggleAuto());
        ThemeButton reset = new ThemeButton("Làm lại", null);
        reset.addActionListener(event -> reset());
        buttons.add(next);
        buttons.add(autoButton);
        buttons.add(reset);
        return buttons;
    }

    /**
     * Chiếu một trace mới, bắt đầu từ bước đầu tiên.
     *
     * @param newTrace trace cần chiếu, {@code null} để xóa
     * @param newTitle tiêu đề, ví dụ "BFS: Hospital → Checkpoint"
     * @param newKind  loại container của trace
     */
    public void setTrace(SearchTrace newTrace, String newTitle, ContainerKind newKind) {
        stopAuto();
        trace = newTrace;
        title = newTitle == null ? "" : newTitle;
        kind = newKind == null ? ContainerKind.QUEUE : newKind;
        index = 0;
        showCurrent();
    }

    /** Sang bước kế tiếp; đang ở bước cuối thì đứng yên. @return {@code true} nếu đã sang bước mới */
    public boolean next() {
        if (trace == null || index >= trace.getSteps().size() - 1) {
            return false;
        }
        index++;
        showCurrent();
        return true;
    }

    /** Quay về bước đầu tiên. */
    public void reset() {
        stopAuto();
        index = 0;
        showCurrent();
    }

    /** Bật/tắt tự chạy. */
    public void toggleAuto() {
        if (autoTimer.isRunning()) {
            stopAuto();
        } else if (trace != null) {
            if (index >= trace.getSteps().size() - 1) {
                index = 0; // đã chạy hết thì chạy lại từ đầu
                showCurrent();
            }
            autoTimer.start();
            autoButton.setText("Dừng");
        }
    }

    private void autoStep() {
        if (!next()) {
            stopAuto();
        }
    }

    private void stopAuto() {
        autoTimer.stop();
        autoButton.setText("Tự chạy");
    }

    /** Chỉ số bước đang hiện (từ 0). */
    public int getStepIndex() {
        return index;
    }

    /** Bước đang hiện, {@code null} nếu chưa có trace. */
    public SearchStep getStep() {
        if (trace == null || trace.getSteps().isEmpty()) {
            return null;
        }
        return trace.getSteps().get(index);
    }

    @Override
    public void removeNotify() {
        stopAuto();
        super.removeNotify();
    }

    private void showCurrent() {
        SearchStep step = getStep();
        List<Set<String>> regions = List.of();
        if (trace != null) {
            regions = regionsUpTo(trace.getSteps(), index);
        }
        listener.onStep(step, regions);
        repaint();
    }

    /**
     * Các vùng liên thông đã tìm được tính tới bước {@code last}: mỗi bước NEW_COMPONENT mở một vùng mới,
     * các bước VISIT sau đó thuộc vùng đó. Trace không có NEW_COMPONENT thì trả rỗng. O(S).
     */
    public static List<Set<String>> regionsUpTo(List<SearchStep> steps, int last) {
        List<Set<String>> regions = new ArrayList<>();
        for (int i = 0; i <= last && i < steps.size(); i++) {
            SearchStep step = steps.get(i);
            if (step.getKind() == SearchStep.Kind.NEW_COMPONENT) {
                regions.add(new LinkedHashSet<>());
            } else if (step.getKind() == SearchStep.Kind.VISIT && !regions.isEmpty()) {
                regions.get(regions.size() - 1).add(step.getNode());
            }
        }
        return regions;
    }

    /** Lời mô tả bằng tiếng Việt cho một bước. */
    public static String describe(SearchStep step, ContainerKind kind) {
        if (step == null) {
            return "Chưa có thuật toán để mô phỏng.";
        }
        String node = step.getNode();
        switch (step.getKind()) {
            case ENQUEUE:
                return "Thêm " + node + " vào CUỐI hàng đợi.";
            case VISIT:
                return describeVisit(node, kind);
            case BACKTRACK:
                return "Quay lui: lấy " + node + " ra khỏi ĐỈNH stack.";
            case NEW_COMPONENT:
                return node + " chưa thuộc vùng nào: bắt đầu một vùng mới.";
            case SWAP:
                return "Đổi chỗ: " + node + " khẩn hơn nên lên trước.";
            default:
                return node == null ? "Xong: đã xét hết." : "Xong: tới " + node + ".";
        }
    }

    private static String describeVisit(String node, ContainerKind kind) {
        if (kind == ContainerKind.QUEUE) {
            return "Lấy " + node + " ở ĐẦU hàng đợi ra, xét các hàng xóm.";
        }
        if (kind == ContainerKind.STACK) {
            return "Đi tới " + node + ": đẩy vào ĐỈNH stack.";
        }
        return "Lấy " + node + " ra, chèn vào đúng chỗ trong phần đã sắp.";
    }

    // =====================================================================
    //  Vẽ
    // =====================================================================

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        UiTheme.useSmoothDrawing(g);
        g.setFont(TITLE_FONT);
        g.setColor(UiTheme.GOLD);
        g.drawString(title, 12, 22);
        String counter = trace == null ? "" : "Bước " + (index + 1) + "/" + trace.getSteps().size();
        g.setColor(UiTheme.TEXT_DIM);
        g.drawString(counter, getWidth() - 12 - g.getFontMetrics().stringWidth(counter), 22);
        g.setFont(TEXT_FONT);
        g.setColor(UiTheme.TEXT);
        g.drawString(describe(getStep(), kind), 12, 44);
        drawContainer(g, 12, 58);
        g.dispose();
    }

    // Các ô của Queue/Stack/danh sách, kèm nhãn đầu/cuối hoặc đáy/đỉnh
    private void drawContainer(Graphics2D g, int x, int y) {
        SearchStep step = getStep();
        List<String> items = step == null ? List.of() : step.getContainer();
        g.setFont(BOX_FONT);
        g.setColor(UiTheme.TEXT_DIM);
        g.drawString(containerLabel(), x, y + 16);
        int left = x + 64;
        int maxBoxes = Math.max(1, (getWidth() - left - 12) / (BOX_WIDTH + 4));
        FontMetrics metrics = g.getFontMetrics();
        for (int i = 0; i < items.size() && i < maxBoxes; i++) {
            int bx = left + i * (BOX_WIDTH + 4);
            boolean current = items.get(i).equals(step.getNode());
            UiTheme.drawFrame(g, bx, y, BOX_WIDTH, BOX_HEIGHT,
                    current ? UiTheme.alpha(UiTheme.GOLD, 60) : UiTheme.PANEL_LIGHT,
                    current ? UiTheme.GOLD : UiTheme.BORDER);
            String text = shorten(items.get(i), metrics, BOX_WIDTH - 6);
            g.setColor(UiTheme.TEXT);
            g.drawString(text, bx + (BOX_WIDTH - metrics.stringWidth(text)) / 2, y + 16);
        }
        if (items.isEmpty()) {
            g.setColor(UiTheme.TEXT_DIM);
            g.drawString("(rỗng)", left, y + 16);
        }
    }

    private String containerLabel() {
        if (kind == ContainerKind.QUEUE) {
            return "QUEUE đầu→";
        }
        if (kind == ContainerKind.STACK) {
            return "STACK đáy→";
        }
        return "THỨ TỰ";
    }

    private static String shorten(String text, FontMetrics metrics, int width) {
        String result = text;
        while (result.length() > 1 && metrics.stringWidth(result) > width) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }
}
