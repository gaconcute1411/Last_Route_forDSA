package ui;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * Nội dung một trang hướng dẫn: tiêu đề, ảnh có đánh số (có thể không có) và hai cột chữ.
 * Chỉ là dữ liệu, phần vẽ nằm ở {@link GuidePanel}.
 */
public final class GuidePage {

    /** Kiểu của một dòng nội dung, quyết định thứ vẽ ở lề trái. */
    enum Kind {
        HEADING, TEXT, STEP, KEY, ICON, COLOR
    }

    /** Một dòng nội dung: thứ vẽ ở lề (số, phím, ảnh, màu) và đoạn chữ bên cạnh. */
    static final class Block {
        final Kind kind;
        /** Số thứ tự, tên phím hoặc đường dẫn ảnh; rỗng nếu không có. */
        final String mark;
        final Color color;
        final String text;

        Block(Kind kind, String mark, Color color, String text) {
            this.kind = kind;
            this.mark = mark;
            this.color = color;
            this.text = text;
        }
    }

    /** Số đánh dấu trên ảnh, tọa độ theo pixel của ảnh gốc. */
    static final class Marker {
        final int x;
        final int y;

        Marker(int x, int y) {
            this.x = x;
            this.y = y;
        }
    }

    private final String tab;
    private final String title;
    private String picture;
    private final List<Marker> markers = new ArrayList<>();
    private final List<Block> left = new ArrayList<>();
    private final List<Block> right = new ArrayList<>();
    private List<Block> column = left;

    GuidePage(String tab, String title) {
        this.tab = tab;
        this.title = title;
    }

    // ===================== Dựng trang =====================

    GuidePage picture(String path) {
        picture = path;
        return this;
    }

    GuidePage marker(int x, int y) {
        markers.add(new Marker(x, y));
        return this;
    }

    /** Các dòng thêm sau lời gọi này nằm ở cột phải. */
    GuidePage rightColumn() {
        column = right;
        return this;
    }

    GuidePage heading(String text) {
        return add(Kind.HEADING, "", UiTheme.GOLD, text);
    }

    GuidePage text(String text) {
        return add(Kind.TEXT, "", UiTheme.TEXT, text);
    }

    GuidePage step(int number, String text) {
        return add(Kind.STEP, String.valueOf(number), UiTheme.GOLD, text);
    }

    GuidePage key(String keys, String text) {
        return add(Kind.KEY, keys, UiTheme.ACCENT, text);
    }

    GuidePage icon(String path, String text) {
        return add(Kind.ICON, path, UiTheme.TEXT, text);
    }

    GuidePage color(Color color, String text) {
        return add(Kind.COLOR, "", color, text);
    }

    private GuidePage add(Kind kind, String mark, Color color, String text) {
        column.add(new Block(kind, mark, color, text));
        return this;
    }

    // ===================== Đọc trang =====================

    /** Tên ngắn trên nút mục lục. */
    public String getTab() {
        return tab;
    }

    public String getTitle() {
        return title;
    }

    /** Đường dẫn ảnh trong {@code assets/game/}, {@code null} nếu trang không có ảnh. */
    public String getPicture() {
        return picture;
    }

    List<Marker> getMarkers() {
        return markers;
    }

    List<Block> getLeft() {
        return left;
    }

    List<Block> getRight() {
        return right;
    }

    /** Mọi ảnh trang này cần, để test kiểm tra không thiếu file nào. */
    public List<String> getImagePaths() {
        List<String> paths = new ArrayList<>();
        if (picture != null) {
            paths.add(picture);
        }
        for (List<Block> blocks : List.of(left, right)) {
            for (Block block : blocks) {
                if (block.kind == Kind.ICON) {
                    paths.add(block.mark);
                }
            }
        }
        return paths;
    }
}
