# Last Route — hướng dẫn cho Claude

<!--
  File này được Claude Code tự đọc vào đầu MỖI phiên làm việc.
  Nguyên tắc viết (theo tài liệu Claude Code):
  - Ngắn, cụ thể, dạng gạch đầu dòng. Mỗi dòng phải trả lời được: "Nếu xóa dòng này, Claude có làm sai không?"
  - Chỉ ghi điều Claude KHÔNG tự suy ra từ code (luật nhóm, lệnh chạy, bẫy, quyết định đã chốt).
  - Không chép lại nội dung docs dài; chỉ trỏ tới file.
  - Cập nhật khi nhóm chốt quyết định mới (ví dụ D-01) hoặc khi Claude lặp lại một lỗi.
  - Cài đặt riêng máy cá nhân (đường dẫn JDK...) để ở CLAUDE.local.md (không commit).
-->

## Dự án
- Game sinh tồn/giải cứu zombie bằng **Java thuần**, đồ án môn **DSA**: mục tiêu là áp dụng cấu trúc dữ liệu & giải thuật (đồ thị, BFS, DFS, Queue, sort) và **giải thích được khi thuyết trình**.
- Nhóm 3 người, mỗi module có chủ: **Đức** (leader: Graph, Road, GameState, GameEngine, Map UI), **Long** (BFS/DFS, RoutePlanner, Item/Inventory, Inventory UI), **Phú** (Zombie, combat/*, CombatPanel).
- Người dùng trong phiên này là **Long**. Trả lời bằng **tiếng Việt**; tên class/method/biến giữ tiếng Anh.

## Lệnh thường dùng
- Build + chạy toàn bộ test: `run-tests.bat` (Windows, chạy từ thư mục gốc; cần `javac`/`java` trong PATH).
- Build thủ công: `javac -encoding UTF-8 -d out $(find src test -name "*.java")`
- Chạy: `java -cp out AllTests` · `java -cp out Main` (console BFS) · `java -cp out ui.CombatPanel` (GUI combat) · `java -cp out ui.GameWindow [seed]` (cả mission; hoặc `play.bat`/`play.sh`).
- macOS/Linux: `./run-tests.sh`, `./play.sh`.
- Luôn dùng `-encoding UTF-8` vì comment có tiếng Việt. Thư mục `out/` là output, xóa được, không commit.

## Cấu trúc
- `src/model` dữ liệu · `src/graph` đồ thị + thuật toán tìm đường · `src/combat` logic chiến đấu thuần Java · `src/item` đồ vật · `src/game` GameState/GameEngine (luật mission) · `src/ui` Swing/Java2D · `src/Main.java` demo console.
- `test/` bộ test tự viết (không JUnit): `TestUtils.check/checkEquals`, mỗi file `XxxTest.run()`, đăng ký trong `test/AllTests.java`.
- Package = tên thư mục ngay dưới `src/`. **Không** chuyển sang `src/main/java` khi nhóm chưa chốt (quyết định D-01).
- Contract API giữa các module: `docs/ARCHITECTURE_CONTRACTS.md`. Danh sách task & phụ thuộc: `docs/TASK_BOARD.md`. Báo cáo thuyết trình: `docs/TECHSTACK_REPORT.md`.

## Luật bắt buộc
- **Không sửa file thuộc module của người khác** (xem bảng chủ sở hữu trong ARCHITECTURE_CONTRACTS §3). Nếu cần đổi, dừng lại, nêu vấn đề và đề xuất thay đổi để Long mang ra nhóm.
- **Không đổi public API đã có** (`Graph.addNode/addRoad/getNode/getNeighbors`, `BFS.findRoute`, `SampleMaps.createCity`). API mới phải khớp contract; lệch contract thì báo trước khi code.
- `SampleMaps.createCity()` giữ nguyên (13 locations, 22 roads, 15 survivors) — là dữ liệu cho test hồi quy. Map mới thì thêm hàm mới.
- Ý nghĩa `RouteStrategy` của BFS giữ nguyên: SAFE = chỉ SAFE; DIRECT = SAFE+DANGEROUS; EMERGENCY = mọi road trừ BLOCKED.
- `RoutePlanner`/`DFS` **chỉ đọc Graph**: không sửa road, không đổi vị trí player hay GameState.
- UI không chứa luật chơi: không trừ HP/đạn/zombie trong UI; mọi thay đổi đi qua engine.
- Random phải có seed (`new Random(seed)`) để test lặp lại được.
- Chỉ dùng Java Standard Library, cú pháp tối đa **Java 17**. Không thêm thư viện ngoài.

## Cách viết code — chính xác, dễ hiểu, hợp với sinh viên
Long phải **đọc hiểu và thuyết trình lại** mọi dòng code. Thứ tự ưu tiên: **đúng → dễ hiểu → gọn → nhanh**.

**Dễ hiểu**
- Tên class/method/biến nói rõ ý nghĩa (`visited`, `parent`, `bestRoute`), không viết tắt khó đoán.
- Mỗi method làm **một việc**, ngắn (khoảng ≤ 30 dòng); logic dài thì tách hàm phụ có tên rõ ràng.
- Ưu tiên vòng `for`/`while` và `if` rõ ràng hơn chuỗi Stream/lambda dài, toán tử 3 ngôi lồng nhau hay mẹo bit.
- Chỉ dùng kiến thức trong môn: class, interface, enum, Collections (`ArrayList`, `LinkedList`, `HashMap`, `HashSet`, `ArrayDeque`, `PriorityQueue`). Không dùng reflection, generic phức tạp, pattern "cho có".
- Thuật toán viết theo đúng các bước kinh điển (như giáo trình), để Long so được với slide môn học.

**Kiến trúc khoa học, gọn gàng**
- Phụ thuộc đi một chiều: `model` ← `graph` / `combat` ← `game` ← `ui`. Tầng dưới không import tầng trên.
- Mỗi class một trách nhiệm: dữ liệu (`model`), thuật toán (`graph`), luật chơi (`combat`, `game`), hiển thị (`ui`).
- Không để code thừa, code chết, hay thứ "để sau dùng". Không lặp code; phần dùng chung thì tách hàm.
- Kết quả trả ra ngoài nên chỉ đọc (`List.copyOf`, `Collections.unmodifiable...`); xử lý input `null`/tên node không tồn tại.

**Comment**
- Javadoc cho mọi class và method public: làm gì, tham số, giá trị trả về, **độ phức tạp thời gian/bộ nhớ** với thuật toán.
- Comment tiếng Việt ngắn giải thích *tại sao* và các bước chính của thuật toán; không comment điều hiển nhiên.

**Sau khi code xong, giải thích cho Long trong câu trả lời**
- Code làm gì, chạy từng bước thế nào (ví dụ nhỏ trên bản đồ mẫu nếu hợp).
- Vì sao chọn cấu trúc dữ liệu/giải thuật đó, Big-O, và so sánh với cách khác nếu đáng nói.
- Gợi ý ý chính để nói khi thuyết trình, và khái niệm nào Long nên ôn lại.

## Kiểm thử
- Mọi thay đổi logic phải kèm test trong `test/` và đăng ký vào `AllTests`. Chạy `run-tests.bat` và báo kết quả thật (số pass/fail) trước khi nói "xong".
- **Không sửa giá trị mong đợi của test cũ chỉ để test pass.** Test hồi quy BFS (`BFSTest.goldenRoutes`) fail nghĩa là hành vi bị đổi → báo lại.
- Thứ tự duyệt hàng xóm = thứ tự `addRoad` trong `SampleMaps`; kết quả BFS/DFS phụ thuộc thứ tự này.

## Bẫy đã biết
- `Graph.getNeighbors(name)` trả `null` nếu tên không tồn tại → luôn kiểm tra `getNode(name) != null` trước.
- Mỗi road hai chiều là **một `Road` dùng chung** cho 2 `Edge` (D-02 đã xong). Đổi road chỉ qua `Graph.updateRoad(...)`; `getVersion()` tăng khi road thực sự đổi. `addNode`/`addRoad` trùng sẽ ném `IllegalArgumentException`; `getNeighbors`/`getNodeNames`/`getRoads` chỉ đọc.
- Thư mục local **chưa phải git repo**; repo thật: `gaconcute1411/Last_Route_forDSA`. Không chạy lệnh git khi chưa có `.git`.
- Trên máy này `javac` không nằm trong PATH — xem `CLAUDE.local.md`.

## Quy trình làm task
1. Đọc task trong `docs/TASK_BOARD.md` + phần contract liên quan.
2. Với task nhiều file: trình bày **plan** (file sẽ tạo, API, test, điểm cần chốt) và chờ Long đồng ý trước khi code.
3. Code → viết test → chạy `run-tests.bat` → tóm tắt thay đổi + kết quả test.
4. Gợi ý cập nhật `docs/TASK_BOARD.md` / `docs/TECHSTACK_REPORT.md` nếu phạm vi hoặc tiến độ đổi.
5. Git (khi có repo): branch `feature/<TaskID>-<mo-ta>`, PR ghi `Closes #<issue>`, không push thẳng `main`.

## Tiến độ phần của Long
<!-- Cập nhật mỗi khi xong một task -->
- [x] L-01: `DFS.reachableNodes/isReachable` + `BFSTest`, `DFSTest`, `UseCaseL01Test` (52/52 pass)
- Audit backend: `docs/AUDIT_REPORT.md` — lỗi của Đức/Phú chỉ báo cáo, chưa sửa.
- [x] L-02: `RoutePlanner` (FEWEST_EDGES = BFS EMERGENCY, LOWEST_ZOMBIES = DFS quay lui), `RouteEvaluator`, `RouteResult` (+`searchComplete`), `RouteObjective` — 88/88 pass
  - `RouteEvaluator` đã đọc `Road.getZombieCount()` và `Graph.getVersion()` (Đức sửa khi làm D-02, được đồng ý). Mặc định SAFE=0/DANGEROUS=2/INFESTED=5 nên golden test không đổi.
- [x] L-03: `Item`, `Inventory`, `ItemSpawner`, `LootMap` (seeded, nhặt 1 lần) — 138/138 pass
- [x] L-04: `RoutePlanner.planViaSupply`, `InventorySorter` + `SortOrder` (Insertion Sort), `InventoryPanel` — 174/174 pass
  - [x] Vẽ route ghé tiếp tế lên bản đồ: `GameWindow.routeToShow(...)` gọi `planViaSupply`, rồi `CityMapPanel.setRoute(...)`.
- [x] L-05: `SupplyRouteTest`, `InventorySorterTest`, `InventoryPanelTest`, `docs/DSA_BIGO.md`
- [x] L-06..L-09 (chế độ 5 màn): `LevelMaps`, `SearchStep`/`SearchTrace` + `BFS.trace`/`DFS.trace*`/`DFS.connectedComponents`,
  `RescueOrderPlanner`, `ItemSpawner.spawn(seed, locations)`, `ui/AlgorithmPanel` — 710/710 pass
  - `BFS.findRoute`/`BFS.trace` dùng chung hàm `search`; `RoutePlanner` LOWEST_ZOMBIES/`DFS.traceLowestZombies` dùng chung hàm quay lui (recorder null = không ghi bước).
