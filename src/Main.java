import graph.BFS;
import graph.Graph;
import graph.RouteStrategy;
import graph.SampleMaps;

/** Demo console: in quy mô bản đồ mẫu và route BFS theo 3 strategy. Game có giao diện: {@code ui.GameWindow}. */
public class Main {
    public static void main(String[] args) {
        Graph city = SampleMaps.createCity();

        // Kiểm tra bản đồ có đủ quy mô không
        int survivors = 0;
        for (String name : city.getNodeNames()) {
            survivors += city.getNode(name).getSurvivorCount();
        }
        System.out.println("Locations: " + city.getNodeNames().size());
        System.out.println("Roads: " + city.getRoads().size()); // mỗi road hai chiều là một Road
        System.out.println("Survivors: " + survivors);
        System.out.println();

        String[][] queries = {
            {"Hospital", "SafeZone"},
            {"Hospital", "School"},
            {"Hospital", "Bunker"},
            {"Harbor", "Bunker"}
        };

        for (String[] q : queries) {
            System.out.println(q[0] + " -> " + q[1]);
            for (RouteStrategy strategy : RouteStrategy.values()) {
                System.out.println("   " + strategy + ": "
                        + BFS.findRoute(city, q[0], q[1], strategy));
            }
        }
    }
}