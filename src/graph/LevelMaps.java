package graph;

import model.RoadStatus;

/**
 * Bản đồ của 3 màn chơi (L-06, rút gọn ở D-10).
 *
 * <p>Mỗi lần gọi {@code levelN()} trả một {@link Graph} MỚI, nên một ván chơi sửa road
 * không ảnh hưởng ván sau. Tọa độ cùng khung với {@link SampleMaps} (x 40–740, y 50–420)
 * để {@code CityMapPanel} vẽ được ngay.
 *
 * <p>Thứ tự {@code addRoad} quyết định thứ tự duyệt hàng xóm của BFS/DFS,
 * nên kết quả trong test phụ thuộc vào thứ tự này: đổi thứ tự là đổi đáp án.
 */
public final class LevelMaps {

    /** Màn 1: xuất phát và đích. */
    public static final String LEVEL1_START = "Hospital";
    public static final String LEVEL1_GOAL = "Checkpoint";
    /** Màn 2: xuất phát và đích. */
    public static final String LEVEL2_START = "Camp";
    public static final String LEVEL2_GOAL = "Shelter";
    /** Màn 3: xuất phát và Safe Zone nơi thả survivor. */
    public static final String LEVEL3_START = "Garage";
    public static final String LEVEL3_GOAL = "Fort";

    private LevelMaps() {
        // class tiện ích, không tạo đối tượng
    }

    /**
     * Màn 1 "Lối thoát đầu tiên": 7 địa điểm, 9 road, ít zombie.
     * Route ít road nhất Hospital → Checkpoint dài 3 road (qua Parking, Garage).
     */
    public static Graph level1() {
        Graph g = new Graph();
        g.addNode("Hospital", 100, 220);
        g.addNode("Pharmacy", 250, 90);
        g.addNode("Parking", 250, 330);
        g.addNode("Market", 420, 210);
        g.addNode("Garage", 430, 390);
        g.addNode("Bridge", 590, 110);
        g.addNode("Checkpoint", 720, 260);

        g.addRoad("Hospital", "Pharmacy", RoadStatus.SAFE, 3);
        g.addRoad("Hospital", "Parking", RoadStatus.SAFE, 3);
        g.addRoad("Pharmacy", "Market", RoadStatus.SAFE, 4);
        g.addRoad("Parking", "Market", RoadStatus.DANGEROUS, 3);
        g.addRoad("Parking", "Garage", RoadStatus.SAFE, 4);
        g.addRoad("Market", "Bridge", RoadStatus.SAFE, 4);
        g.addRoad("Market", "Garage", RoadStatus.SAFE, 3);
        g.addRoad("Garage", "Checkpoint", RoadStatus.DANGEROUS, 6);
        g.addRoad("Bridge", "Checkpoint", RoadStatus.SAFE, 3);
        return g;
    }

    /**
     * Màn 2 "Hai con đường": 9 địa điểm, 12 road.
     * Đường ngắn nhất (BFS, 3 road) đi qua Mall đầy zombie;
     * đường ít zombie nhất (DFS, 4 road) vòng xuống Subway – Tunnel – Farm, không gặp zombie nào.
     */
    public static Graph level2() {
        Graph g = new Graph();
        g.addNode("Camp", 80, 230);
        g.addNode("Alley", 220, 100);
        g.addNode("Subway", 220, 350);
        g.addNode("Clinic", 380, 60);
        g.addNode("Mall", 390, 220);
        g.addNode("Tunnel", 390, 400);
        g.addNode("Plaza", 550, 120);
        g.addNode("Farm", 560, 390);
        g.addNode("Shelter", 720, 240);

        g.addRoad("Camp", "Alley", RoadStatus.SAFE, 3);
        g.addRoad("Camp", "Subway", RoadStatus.SAFE, 3);
        g.addRoad("Alley", "Mall", RoadStatus.INFESTED, 4);
        g.addRoad("Alley", "Clinic", RoadStatus.SAFE, 3);
        g.addRoad("Subway", "Mall", RoadStatus.DANGEROUS, 4);
        g.addRoad("Subway", "Tunnel", RoadStatus.SAFE, 3);
        g.addRoad("Mall", "Shelter", RoadStatus.INFESTED, 5);
        g.addRoad("Mall", "Plaza", RoadStatus.DANGEROUS, 3);
        g.addRoad("Clinic", "Plaza", RoadStatus.SAFE, 4);
        g.addRoad("Plaza", "Shelter", RoadStatus.DANGEROUS, 3);
        g.addRoad("Tunnel", "Farm", RoadStatus.SAFE, 4);
        g.addRoad("Farm", "Shelter", RoadStatus.SAFE, 4);
        return g;
    }

    /**
     * Màn 3 "Nhiều người kẹt lại": 11 địa điểm, 16 road, 3 survivor ở Bank, Cinema và Dock.
     */
    public static Graph level3() {
        Graph g = new Graph();
        g.addNode("Garage", 80, 230);
        g.addNode("Bakery", 210, 90);
        g.addNode("Pool", 210, 370);
        g.addNode("Bank", 350, 60);
        g.addNode("Hotel", 350, 230);
        g.addNode("Cinema", 350, 410);
        g.addNode("Lab", 500, 130);
        g.addNode("Zoo", 500, 330);
        g.addNode("Mart", 640, 60);
        g.addNode("Dock", 630, 420);
        g.addNode("Fort", 730, 240);

        g.getNode("Bank").setSurvivorCount(1);
        g.getNode("Cinema").setSurvivorCount(1);
        g.getNode("Dock").setSurvivorCount(1);

        g.addRoad("Garage", "Bakery", RoadStatus.SAFE, 3);
        g.addRoad("Garage", "Pool", RoadStatus.SAFE, 3);
        g.addRoad("Bakery", "Bank", RoadStatus.SAFE, 3);
        g.addRoad("Bakery", "Hotel", RoadStatus.DANGEROUS, 3);
        g.addRoad("Pool", "Hotel", RoadStatus.SAFE, 3);
        g.addRoad("Pool", "Cinema", RoadStatus.DANGEROUS, 3);
        g.addRoad("Bank", "Lab", RoadStatus.SAFE, 4);
        g.addRoad("Hotel", "Lab", RoadStatus.SAFE, 4);
        g.addRoad("Hotel", "Zoo", RoadStatus.DANGEROUS, 4);
        g.addRoad("Cinema", "Zoo", RoadStatus.SAFE, 4);
        g.addRoad("Lab", "Mart", RoadStatus.SAFE, 3);
        g.addRoad("Lab", "Fort", RoadStatus.DANGEROUS, 4);
        g.addRoad("Zoo", "Dock", RoadStatus.SAFE, 3);
        g.addRoad("Zoo", "Fort", RoadStatus.SAFE, 4);
        g.addRoad("Mart", "Fort", RoadStatus.SAFE, 3);
        g.addRoad("Dock", "Fort", RoadStatus.SAFE, 4);
        return g;
    }
}
