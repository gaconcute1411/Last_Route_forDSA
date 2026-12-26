package ui;

import game.LevelCatalog;
import game.LevelDefinition;

import java.util.ArrayList;
import java.util.List;

/**
 * Nội dung các trang hướng dẫn chơi (D-11), viết cho người chưa biết gì về game lẫn thuật toán.
 *
 * <p>Xăng, lượt chuẩn, hạn chờ lấy từ {@link LevelCatalog} nên đổi luật màn thì chữ đổi theo.
 * Đường đi mẫu ở {@link #sampleRoute(int)} được test chạy thật bằng GameEngine.
 */
public final class GuidePages {

    /** Vị trí trang mở đầu và trang đánh zombie trong {@link #all()}. */
    public static final int START_PAGE = 0;
    public static final int COMBAT_PAGE = 3;
    /** Trang của màn 1; màn n nằm ở {@code FIRST_LEVEL_PAGE + n - 1}. */
    public static final int FIRST_LEVEL_PAGE = 5;

    private static final String ZOMBIES = "zombies/";
    private static final String ITEMS = "inventory/";

    private GuidePages() {
        // class tiện ích, không tạo đối tượng
    }

    /** Tất cả trang theo thứ tự đọc. */
    public static List<GuidePage> all() {
        List<GuidePage> pages = new ArrayList<>();
        pages.add(start());
        pages.add(map());
        pages.add(buttons());
        pages.add(combat());
        pages.add(itemsAndZombies());
        pages.add(level1());
        pages.add(level2());
        pages.add(level3());
        pages.add(algorithms());
        return pages;
    }

    /**
     * Đường đi mẫu của màn, không tính nơi xuất phát. Đi hết đường này (màn 3: đón survivor ở nơi họ chờ)
     * thì thắng trong số lượt chuẩn.
     *
     * @throws IllegalArgumentException nếu level ngoài 1..3
     */
    public static List<String> sampleRoute(int level) {
        switch (level) {
            case 1:
                return List.of("Parking", "Garage", "Checkpoint");
            case 2:
                return List.of("Subway", "Tunnel", "Farm", "Shelter");
            case 3:
                return List.of("Pool", "Cinema", "Zoo", "Dock", "Fort", "Lab", "Bank", "Lab", "Fort");
            default:
                throw new IllegalArgumentException("level phải trong khoảng 1..3, nhận được " + level);
        }
    }

    /** Đường màn 1 không gặp zombie nào, dài hơn đường mẫu một đoạn. */
    public static List<String> quietRouteOfLevel1() {
        return List.of("Pharmacy", "Market", "Bridge", "Checkpoint");
    }

    // =====================================================================
    //  Cách chơi chung
    // =====================================================================

    private static GuidePage start() {
        return new GuidePage("Bắt đầu", "Chơi ván đầu tiên")
                .text("Thành phố đầy zombie. Bạn đi từng địa điểm trên bản đồ để tới nơi an toàn, "
                        + "gặp zombie giữa đường thì phải đánh. Game có 3 màn, thắng màn trước thì màn sau mở.")
                .heading("Làm theo từng bước ở màn 1")
                .step(1, "Ở màn hình chọn màn, bấm Bắt đầu.")
                .step(2, "Tìm nhân vật trên bản đồ. Bạn đang ở Hospital, nơi cần tới là Checkpoint có viền vàng.")
                .step(3, "Bấm vào Parking để đi tới đó. Mỗi lần chỉ đi được sang nơi có đường nối thẳng "
                        + "với chỗ đang đứng.")
                .step(4, "Bấm Garage. Tới nơi thì bấm nút Nhặt đồ ở cột bên phải để lấy đồ trong thùng.")
                .step(5, "Bấm Checkpoint. Đoạn này có 2 zombie nên game chuyển sang cảnh đánh nhau.")
                .step(6, "Giữ phím A hoặc D để xoay cho dấu + nằm lên zombie, dấu + chuyển xanh thì bấm Space để bắn. "
                        + "Mỗi con cần khoảng 3 phát.")
                .step(7, "Hạ hết zombie là tới Checkpoint và thắng màn 1.")
                .text("Quên phím hay nút nào thì bấm F1 để mở lại hướng dẫn. Đang đánh nhau cũng mở được, "
                        + "trận đấu sẽ tạm dừng chờ bạn đọc xong.")
                .text("Lỡ thua thì bấm Chơi lại. Các màn đã mở và số sao vẫn còn.");
    }

    private static GuidePage map() {
        return new GuidePage("Bản đồ", "Đọc bản đồ")
                .picture("guide/map.jpg")
                .marker(18, 262)
                .marker(212, 384)
                .marker(780, 296)
                .marker(384, 326)
                .marker(520, 462)
                .marker(152, 372)
                .heading("Màu đường")
                .color(UiTheme.ACCENT, "Xanh lá: không có zombie, bấm là tới ngay.")
                .color(UiTheme.DANGER, "Cam: có ít zombie, phải đánh thắng mới qua được.")
                .color(UiTheme.RED, "Đỏ: đông zombie, nên tránh khi còn ít máu hoặc ít đạn.")
                .rightColumn()
                .step(1, "Nhân vật của bạn, đứng cạnh địa điểm hiện tại.")
                .step(2, "Viền xanh dương: nơi đi được ngay từ chỗ đang đứng.")
                .step(3, "Viền vàng: mục tiêu cần tới. Mục tiêu nằm ngay cạnh thì vẫn viền vàng và vẫn bấm được.")
                .step(4, "Số zombie trên đoạn đường đó.")
                .step(5, "Thùng đồ chưa nhặt.")
                .step(6, "Nét trắng chạy trên đường: lối đi game gợi ý. Bạn đi lối khác cũng được.")
                .text("Game gọi đoạn đường nối hai địa điểm là road, cả lối đi từ đầu tới cuối là route.")
                .text("Đánh thắng thì đoạn đường đó hết zombie, lúc quay lại đi qua không phải đánh nữa.");
    }

    private static GuidePage buttons() {
        return new GuidePage("Nút bấm", "Các nút ở cột bên phải")
                .heading("Hay dùng nhất")
                .icon("ui/icon_pickup.png", "Nhặt đồ: lấy hết đồ ở nơi đang đứng. Nhặt không tốn lượt, "
                        + "mỗi nơi nhặt được một lần.")
                .icon("ui/icon_rescue.png", "Cứu người: đón người đang chờ ở nơi bạn đứng lên xe. Chỉ màn 3 cần nút này.")
                .icon("ui/icon_new_game.png", "Chơi lại: chơi lại màn này từ đầu.")
                .heading("Nhờ game chỉ đường")
                .icon("ui/icon_route_bfs.png", "Ít road: tìm lối qua ít đoạn đường nhất. Hợp khi cần tới nhanh.")
                .icon("ui/icon_route_dfs.png", "Ít zombie: tìm lối gặp ít zombie nhất, có thể phải đi vòng.")
                .icon("ui/icon_supply.png", "Ghé tiếp tế: chọn một nơi có đồ trong ô bên cạnh rồi bấm nút, "
                        + "game vẽ lối ghé nơi đó trước khi tới mục tiêu.")
                .text("Ba nút này chỉ vẽ đường. Muốn đi thì vẫn phải bấm từng địa điểm trên bản đồ.")
                .rightColumn()
                .heading("Bảng thông tin phía trên")
                .text("Thanh máu đầy là 100. Máu không tự hồi khi sang nơi khác.")
                .text("MỤC TIÊU là nơi cần tới tiếp theo.")
                .text("ROUTE cho biết lối đang vẽ dài mấy đoạn đường và có khoảng mấy zombie.")
                .text("LƯỢT là số lần đã đi. Mỗi lần sang nơi khác tính một lượt. Màn 1 có thêm số xăng còn lại, "
                        + "màn 3 có thêm số người đã đưa về.")
                .heading("Balo phía dưới")
                .text("Bấm Dùng cạnh Túi cứu thương để hồi 40 máu khi đang ở bản đồ. "
                        + "Đạn, bom và huyết thanh chỉ dùng được lúc đánh nhau.");
    }

    private static GuidePage combat() {
        return new GuidePage("Đánh zombie", "Đánh zombie bằng bàn phím")
                .picture("guide/combat.jpg")
                .marker(376, 40)
                .marker(610, 262)
                .marker(944, 146)
                .marker(944, 66)
                .marker(354, 640)
                .key("A  D", "Giữ để xoay trái, xoay phải")
                .key("Space", "Dùng món đang cầm, giữ phím để đánh liên tục")
                .key("W  S", "Bước tới, lùi lại")
                .key("1 2 3 4 5", "Súng, dao, bom, túi cứu thương, huyết thanh")
                .key("F", "Đổi nhanh giữa súng và dao")
                .key("P", "Tạm dừng, bấm lần nữa để đánh tiếp")
                .rightColumn()
                .step(1, "Máu của bạn. Hết máu là thua.")
                .step(2, "Dấu + ở giữa màn hình. Dấu + chuyển xanh thì đạn sẽ trúng. "
                        + "Bấm lúc dấu + còn trắng thì súng không bắn và không mất đạn.")
                .step(3, "Radar: chấm đỏ lệch bên nào thì xoay sang bên đó để thấy zombie.")
                .step(4, "Số zombie còn lại. Về 0 là thắng.")
                .step(5, "Số đạn. Đạn đã bắn không tự đầy lại sau trận.")
                .heading("Cách đánh cho ván đầu")
                .text("Đứng yên và bắn khi zombie còn ở xa. Con nào tới gần 2,5 m thì bấm 2 để cầm dao, "
                        + "giữ Space để chém. Dao không tốn đạn.")
                .text("Máu dưới 60 thì bấm 4 rồi Space để hồi 40 máu.");
    }

    private static GuidePage itemsAndZombies() {
        return new GuidePage("Đồ và zombie", "Đồ dùng và các loại zombie")
                .heading("Đồ trong balo")
                .icon(ITEMS + "GUN.png", "Súng (phím 1): bắn được từ xa, mỗi phát tốn 1 viên đạn.")
                .icon(ITEMS + "KNIFE.png", "Dao (phím 2): chém trong tầm 2,5 m, mạnh hơn một phát súng và không tốn gì.")
                .icon(ITEMS + "AMMO.png", "Đạn: đầu màn có 12 viên, nhặt thêm từ thùng đồ.")
                .icon(ITEMS + "BOMB.png", "Bom (phím 3): nổ ở con gần nhất, trúng cả những con đứng quanh. "
                        + "Để dành cho lúc bị vây.")
                .icon(ITEMS + "MEDKIT.png", "Túi cứu thương (phím 4): hồi 40 máu. Đầu màn có 1 túi.")
                .icon(ITEMS + "SERUM.png", "Huyết thanh (phím 5): trong 10 giây, zombie chỉ gây một nửa sát thương.")
                .text("Đồ trong thùng là ngẫu nhiên. Có thể không gặp bom hay huyết thanh, thiếu hai món này vẫn thắng được.")
                .rightColumn()
                .heading("Zombie")
                .icon(ZOMBIES + "WALKER.png", "Walker: đi chậm, gặp nhiều nhất. 3 phát súng hoặc 2 nhát dao là gục.")
                .icon(ZOMBIES + "RUNNER.png", "Runner: chạy nhanh nhưng yếu. 2 phát súng hoặc 2 nhát dao là gục. "
                        + "Thấy con này thì bắn trước.")
                .icon(ZOMBIES + "TANK.png", "Tank: chậm, cắn đau, rất trâu. Cần 9 phát súng hoặc 6 nhát dao.")
                .heading("Tiếng ồn")
                .text("Súng và bom làm thanh TIẾNG ỒN tăng. Zombie nghe thấy sẽ đuổi theo bạn, con đang chờ cũng ra sớm hơn. "
                        + "Dao gần như không gây ồn.");
    }

    // =====================================================================
    //  Từng màn
    // =====================================================================

    private static GuidePage level1() {
        LevelDefinition level = LevelCatalog.create(1);
        return levelPage(level)
                .text("Đi từ " + level.getStart() + " tới " + level.getSafeZone() + ".")
                .text("Xăng chỉ đủ đi " + level.getFuel() + " đoạn đường. Đi lòng vòng là hết xăng giữa đường và thua.")
                .heading("Đường ngắn, được tối đa 3 sao")
                .text(routeText(level.getStart(), sampleRoute(1)))
                .text("Đi " + sampleRoute(1).size() + " lượt, đánh 2 zombie ở đoạn cuối. "
                        + "Dừng ở Garage nhặt đồ trước khi đánh.")
                .heading("Đường không có zombie")
                .text(routeText(level.getStart(), quietRouteOfLevel1()))
                .text("Đi " + quietRouteOfLevel1().size() + " lượt, vừa hết xăng, được 2 sao. "
                        + "Chọn lối này nếu chưa quen đánh nhau.")
                .rightColumn()
                .heading("Cách tính sao")
                .text(starText(level))
                .heading("Khi nào thua")
                .text("Hết máu trong trận đánh, hoặc hết xăng khi chưa tới " + level.getSafeZone() + ".");
    }

    private static GuidePage level2() {
        LevelDefinition level = LevelCatalog.create(2);
        return levelPage(level)
                .text("Đi từ " + level.getStart() + " tới " + level.getSafeZone() + ". Màn này không giới hạn xăng.")
                .text("Lối ngắn nhất đi qua Mall, nơi đường nào cũng có zombie. Lối vòng phía dưới bản đồ dài hơn "
                        + "một đoạn nhưng không có con nào.")
                .heading("Đường nên đi, đủ 3 sao")
                .text(routeText(level.getStart(), sampleRoute(2)))
                .text("Đi " + sampleRoute(2).size() + " lượt, không phải đánh trận nào. "
                        + "Dừng ở Subway nhặt đồ cũng không tốn lượt.")
                .text("Bấm Ít road rồi bấm Ít zombie để so hai lối trên bản đồ.")
                .rightColumn()
                .heading("Cách tính sao")
                .text(starText(level))
                .heading("Khi nào thua")
                .text("Hết máu trong trận đánh. Đi theo lối vòng thì không gặp trận nào.");
    }

    private static GuidePage level3() {
        LevelDefinition level = LevelCatalog.create(3);
        GuidePage page = levelPage(level)
                .text("Đón 3 người đang kẹt rồi đưa tất cả về " + level.getSafeZone() + ". Tới chỗ họ, bấm Cứu người. "
                        + "Xe chở tối đa " + level.getVehicleCapacity() + " người nên phải chạy hai chuyến.")
                .heading("Mỗi người chờ được bao lâu")
                .text(waitText(level))
                .heading("Đường nên đi")
                .step(1, "Garage, Pool, Cinema. Bấm Cứu người để đón Bình. Đoạn vào Cinema có 2 zombie.")
                .step(2, "Zoo, Dock. Bấm Cứu người để đón Chi.")
                .step(3, "Về Fort. Bình và Chi tự xuống xe, xe trống trở lại.")
                .step(4, "Lab, Bank. Bấm Cứu người để đón An. Đoạn vào Lab có 2 zombie.")
                .step(5, "Quay lại Lab rồi về Fort là thắng.");
        return page
                .text("Đi hết " + sampleRoute(3).size() + " lượt, đủ 3 sao nếu còn từ " + LevelDefinition.HP_FOR_STAR
                        + " máu.")
                .text("Muốn né zombie ở bước 4 thì đi Mart, Lab, Bank rồi quay về đúng lối đó. "
                        + "Lối này vẫn kịp đón An nhưng quá lượt chuẩn nên mất 1 sao.")
                .rightColumn()
                .heading("Cách tính sao")
                .text(starText(level))
                .heading("Khi nào thua")
                .text("Có người chờ quá hạn mà chưa được đón.")
                .text("Bạn hoặc người trên xe hết máu. Khi đang chở người, bạn mất bao nhiêu máu trong trận "
                        + "thì mỗi người trên xe mất một nửa số đó.");
    }

    private static GuidePage levelPage(LevelDefinition level) {
        return new GuidePage("Màn " + level.getNumber(), "Màn " + level.getNumber() + ": " + level.getTitle());
    }

    private static String routeText(String start, List<String> route) {
        return start + " → " + String.join(" → ", route);
    }

    private static String starText(LevelDefinition level) {
        return "Thắng được 1 sao. Còn từ " + LevelDefinition.HP_FOR_STAR + " máu thêm 1 sao. Đi không quá "
                + level.getParTurns() + " lượt thêm 1 sao.";
    }

    private static String waitText(LevelDefinition level) {
        StringBuilder text = new StringBuilder();
        for (LevelDefinition.SurvivorSpec survivor : level.getSurvivors()) {
            if (text.length() > 0) {
                text.append(", ");
            }
            text.append(survivor.getName()).append(" ở ").append(survivor.getLocation())
                    .append(" chờ ").append(survivor.getDeadlineTurn()).append(" lượt");
        }
        return text.append(". Tới nơi đúng lượt cuối vẫn kịp.").toString();
    }

    // =====================================================================
    //  Thuật toán
    // =====================================================================

    private static GuidePage algorithms() {
        return new GuidePage("Thuật toán", "Bảng mô phỏng thuật toán")
                .text("Bảng nằm dưới bản đồ, chiếu từng bước máy tính tìm đường. Không xem bảng này vẫn chơi và thắng được.")
                .key("Bước tiếp", "Chạy một bước")
                .key("Tự chạy", "Chạy liên tục, bấm lần nữa để dừng")
                .key("Làm lại", "Quay về bước đầu")
                .text("Địa điểm máy đã xét được tô xanh trên bản đồ. Số trong chấm vàng là thứ tự trong danh sách chờ. "
                        + "Hai thứ này chỉ để xem, không ảnh hưởng tới nhân vật.")
                .rightColumn()
                .heading("Màn 1: BFS")
                .text("Xét mọi nơi cách bạn một đoạn đường, rồi tới mọi nơi cách hai đoạn, cứ thế xa dần. "
                        + "Nhờ vậy lần đầu chạm đích cũng là lối ít đoạn đường nhất. Nơi chờ xét xếp thành hàng, "
                        + "vào trước ra trước, gọi là Queue.")
                .heading("Màn 2: DFS quay lui")
                .text("Đi thử một lối tới cùng. Gặp ngõ cụt hoặc lối nhiều zombie hơn lối đã biết thì lùi lại, "
                        + "thử ngả khác. Nơi đang đi qua xếp chồng lên nhau, vào sau ra trước, gọi là Stack.")
                .heading("Màn 3: Insertion Sort")
                .text("Xếp người cần cứu theo số lượt còn chờ được, ai gấp nhất đứng đầu. Máy lấy từng người, "
                        + "chèn vào đúng chỗ trong danh sách đã xếp. Hai người gấp như nhau thì ai ở gần hơn được xếp trước.");
    }
}
