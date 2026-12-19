# LAST ROUTE — BÁO CÁO TECHSTACK

**Đồ án môn:** Cấu trúc dữ liệu & Giải thuật (DSA)
**Nhóm:** Đức (Leader) · Long · Phú
**Liên quan:** [ARCHITECTURE_CONTRACTS.md](ARCHITECTURE_CONTRACTS.md) · [TASK_BOARD.md](TASK_BOARD.md) · [DSA_BIGO.md](DSA_BIGO.md)

---

## 1. Giới thiệu dự án

**Last Route** là game sinh tồn – giải cứu trong thành phố bị zombie chiếm đóng. Người chơi di chuyển trên **bản đồ thành phố dạng đồ thị**, chọn tuyến đường, nhặt vật phẩm, cứu survivor và chiến đấu với zombie để về **Safe Zone**.

Mission demo:

```text
Hospital → [Store: nhặt item] → School: cứu survivor → Ambush (đường đổi trạng thái) → Stadium (Safe Zone)
```

Mục tiêu học thuật: **áp dụng cấu trúc dữ liệu và giải thuật vào một sản phẩm chạy được**, không chỉ viết bài tập rời rạc.

| Bài toán trong game | Cấu trúc dữ liệu / giải thuật |
|---|---|
| Bản đồ thành phố | Đồ thị vô hướng, danh sách kề |
| Tìm đường ít đoạn đường nhất | BFS + Queue |
| Kiểm tra vùng đi tới được | DFS đệ quy |
| Tìm đường ít zombie nhất | DFS quay lui (backtracking) + cắt nhánh |
| Hàng đợi zombie ra trận | Queue (FIFO) |
| Đường ghé điểm tiếp tế | Chia 2 chặng, mỗi chặng DFS quay lui |
| Sắp xếp inventory | Insertion Sort |
| AI zombie | Máy trạng thái hữu hạn (FSM) |
| Mô phỏng thuật toán từng bước (5 màn) | Ghi lại trạng thái Queue/Stack sau mỗi bước (`SearchTrace`) |
| Màn 3: cầu sập, bờ nào còn tới được Haven | DFS tìm thành phần liên thông |
| Màn 4: cứu ai trước | Insertion Sort theo hạn chờ rồi số road (BFS) |
| Màn 4: xe chở survivor | Queue (FIFO): ai lên trước xuống trước |
| HUD: 3 zombie gần nhất | `PriorityQueue` (min-heap) theo khoảng cách |

---

## 2. Techstack tổng quan

| Hạng mục | Lựa chọn | Lý do |
|---|---|---|
| Ngôn ngữ | **Java** (đề xuất JDK 17 LTS) | Hướng đối tượng, có sẵn Collections Framework, ngôn ngữ của môn học |
| Thư viện | **Chỉ dùng Java Standard Library** | Không phụ thuộc ngoài, ai clone về cũng build được |
| Giao diện | **Java Swing + Java2D (AWT)** | Có sẵn trong JDK, đủ để vẽ bản đồ và màn chiến đấu 2.5D |
| Build | `javac` trực tiếp, script `run-tests.bat` | Đơn giản, phù hợp quy mô sinh viên; có thể chuyển sang Maven sau |
| Kiểm thử | **Bộ test tự viết** (`test/TestUtils`) chạy bằng `main()` | Không cần cài JUnit; cú pháp gần giống JUnit nên dễ chuyển đổi |
| Quản lý mã nguồn | Git + GitHub (Issues, Projects, Pull Request) | Mỗi task một branch, review chéo trước khi merge |
| IDE | VS Code (Extension Pack for Java) / IntelliJ / Eclipse | Tùy thành viên; `.gitignore` đã loại file IDE |

### Thư viện Java được sử dụng

| Package | Class chính | Dùng để |
|---|---|---|
| `java.util` | `HashMap`, `EnumMap`, `TreeMap`, `ArrayList`, `LinkedList`, `ArrayDeque`, `PriorityQueue`, `HashSet`, `LinkedHashSet`, `TreeSet`, `Random`, `Collections` | Cấu trúc dữ liệu cho đồ thị, balo, thuật toán, combat |
| `java.util` / `java.nio.file` | `Properties`, `Files`, `Path` | Lưu màn đã mở và số sao (`~/.last_route_progress.properties`) |
| `javax.sound.sampled` / `javax.imageio` | `AudioSystem`, `SourceDataLine`, `ImageIO` | Âm thanh combat, ảnh sprite |
| `javax.swing` | `JFrame`, `JPanel`, `Timer`, `SwingUtilities` | Cửa sổ, vòng lặp game (timer), luồng UI |
| `java.awt` / `java.awt.geom` | `Graphics2D`, `AffineTransform`, `GradientPaint`, `Path2D`, `Ellipse2D` | Vẽ 2.5D: phối cảnh, đổ bóng, hiệu ứng |
| `java.awt.event` | `KeyAdapter`, `MouseAdapter` | Nhận input bàn phím / chuột |

---

## 3. Kiến trúc

### 3.1 Cấu trúc thư mục

```text
Last_Route_forDSA/
├── src/
│   ├── Main.java              # demo console: in bản đồ + chạy BFS
│   ├── model/                 # dữ liệu: Node, Edge, Road, RoadStatus, Player, Survivor, GamePhase, Zombie, ZombieType
│   ├── graph/                 # Graph, BFS, DFS, RoutePlanner, RouteEvaluator, RouteResult, SampleMaps,
│   │                          # LevelMaps, SearchStep, SearchTrace, RescueOrderPlanner
│   ├── combat/                # CombatEngine, ZombieAI, NoiseSystem, WaveManager, CombatProfile + DTO
│   ├── item/                  # Item, Inventory, ItemSpawner, LootMap, InventorySorter, SortOrder
│   ├── game/                  # GameState, GameEngine, RescueMission, MoveOutcome,
│   │                          # LevelDefinition, LevelCatalog, LevelAlgorithm, ProgressStore
│   └── ui/                    # GameWindow, LevelSelectPanel, CityMapPanel, AlgorithmPanel, StatusPanel,
│                              # InventoryPanel, CombatPanel + ảnh, âm thanh, theme (Swing/Java2D)
├── test/                      # 27 file test + CombatTestRunner, TestMaps, TestUtils, AllTests
├── assets/                    # ảnh sprite và âm thanh dùng khi chạy game
├── docs/                      # tài liệu kiến trúc, task board, báo cáo này, DSA_BIGO, DSA_COMBAT
├── run-tests.bat / .sh        # build + chạy test
└── play.bat / .sh             # build + mở game
```

### 3.2 Phân tầng

```text
          UI (Swing / Java2D)          ← chỉ hiển thị + gửi thao tác
   LevelSelectPanel · CityMapPanel · AlgorithmPanel · InventoryPanel · CombatPanel
                    │
                    ▼
               GameEngine               ← nơi duy nhất quyết định game state
      ┌─────────────┼──────────────┐
      ▼             ▼              ▼
 RoutePlanner   Inventory     CombatEngine ──► CombatSnapshot ──► CombatPanel
 (BFS / DFS)    (Item)        (ZombieAI, Noise, Wave)
      │
      ▼
 Graph (Node, Edge/Road, RoadStatus)    ← chỉ đọc đối với RoutePlanner
```

### 3.3 Nguyên tắc thiết kế

1. **Tách logic khỏi giao diện:** `CombatEngine` là Java thuần, không import Swing. UI chỉ đọc `CombatSnapshot` và gửi `CombatAction`, nên logic test được mà không cần mở cửa sổ.
2. **Engine không giữ trạng thái (stateless):** dữ liệu trận đấu nằm trong `CombatEncounter`, nên một engine phục vụ được nhiều trận.
3. **Dùng DTO để trao đổi giữa module:** `EncounterRequest` → `CombatSnapshot` → `CombatResult`.
4. **Cấu hình tách khỏi code:** độ khó NORMAL nằm trong các lớp `Config` (`ZombieAI.Config`, `NoiseSystem.Config`, `WaveManager.Config`).
5. **Kết quả lặp lại được:** dùng `Random(seed)` cho wave zombie và item, nên test cho kết quả ổn định.
6. **Mỗi module có một chủ sở hữu**, và public API chỉ đổi khi cả nhóm đồng ý.

---

## 4. Cấu trúc dữ liệu & giải thuật chi tiết

### 4.1 Đồ thị: danh sách kề (`graph/Graph.java`)

```java
Map<String, Node>       nodes;          // tên → địa điểm
Map<String, List<Edge>> adjacencyList;  // tên → các đường đi ra
```

- **Đồ thị vô hướng:** mỗi con đường là **một object `Road` dùng chung**, được 2 `Edge` (A→B và B→A) trỏ tới. `Graph.updateRoad(...)` đổi road một lần là cả hai chiều thấy ngay; `Graph.getVersion()` tăng 1 mỗi lần road thực sự đổi.
- Mỗi road mang `RoadStatus` (`SAFE`, `DANGEROUS`, `INFESTED`, `BLOCKED`), `distance` và `zombieCount`.
- Bản đồ mẫu (`SampleMaps.createCity()`): **13 địa điểm, 22 đường, 15 survivor, 3 safe zone**.
- **Tại sao dùng danh sách kề mà không dùng ma trận kề?** Bản đồ thưa (22 cạnh so với tối đa 78), nên danh sách kề tốn bộ nhớ O(V + E) thay vì O(V²), và duyệt hàng xóm nhanh hơn.

| Thao tác | Độ phức tạp |
|---|---|
| Thêm node / thêm đường | O(1) trung bình (HashMap) |
| Lấy danh sách hàng xóm | O(1) |
| Bộ nhớ | O(V + E) |

### 4.2 BFS: tìm đường ít đoạn nhất (`graph/BFS.java`)

- Duyệt theo **từng lớp** bằng hàng đợi `ArrayDeque` (FIFO), nên lần đầu chạm đích chính là đường ít cạnh nhất.
- Lưu `parent` (node → node đứng trước) rồi **lần ngược** từ đích về điểm xuất phát để dựng route.
- Lọc đường theo `RouteStrategy`:

| Strategy | Được đi |
|---|---|
| `SAFE` | Chỉ SAFE |
| `DIRECT` | SAFE + DANGEROUS |
| `EMERGENCY` | Mọi đường trừ BLOCKED |

- **Độ phức tạp:** thời gian O(V + E), bộ nhớ O(V).

Ví dụ thực tế (Hospital → School):

| Strategy | Route | Nhận xét |
|---|---|---|
| SAFE | *(không có)* | Không có đường an toàn hoàn toàn tới School |
| DIRECT | Hospital → Factory → Highway → Stadium → School | Né đường INFESTED, đi vòng thêm 1 đoạn |
| EMERGENCY | Hospital → Factory → Highway → School | Ngắn nhất nhưng đi qua đường INFESTED |

### 4.3 DFS: vùng đi tới được (`graph/DFS.java`)

```java
Set<String> DFS.reachableNodes(Graph graph, String from);
boolean     DFS.isReachable(Graph graph, String from, String to);
```

- **Đệ quy:** thăm node hiện tại, rồi gọi đệ quy cho từng hàng xóm chưa thăm.
- Bỏ qua đường **BLOCKED**. Đường INFESTED vẫn tính là đi được, vì chỉ kích hoạt combat.
- Dùng `LinkedHashSet` để thứ tự thăm ổn định, và trả về tập **chỉ đọc** để UI không sửa được.
- Ứng dụng: sau ambush, kiểm tra Safe Zone còn đi tới được không, và phát hiện vùng bị cô lập.
- **Độ phức tạp:** thời gian O(V + E), bộ nhớ O(V) (gồm tập `visited` và stack đệ quy).

**So sánh BFS và DFS trong dự án:**

| | BFS | DFS |
|---|---|---|
| Cấu trúc hỗ trợ | Queue (FIFO) | Stack (đệ quy, LIFO) |
| Thứ tự duyệt | Theo từng lớp khoảng cách | Đi sâu hết một nhánh rồi quay lui |
| Dùng cho | Đường **ít đoạn nhất** | **Có tới được không**; liệt kê mọi đường để tìm đường **ít zombie nhất** (L-02) |

### 4.4 RoutePlanner: đường ngắn nhất ≠ đường an toàn nhất (`graph/RoutePlanner.java`)

```java
RouteResult RoutePlanner.plan(Graph graph, String from, String to, RouteObjective objective);
```

Kiến trúc tách hai việc:

| Class | Trách nhiệm |
|---|---|
| `RoutePlanner` | **Tìm** route theo mục tiêu |
| `RouteEvaluator` | **Chấm điểm** route: zombie, distance, hops. Là nơi duy nhất biết số zombie trên một road |
| `RouteResult` | Kết quả chỉ đọc: `nodeIds`, `hops`, `estimatedZombies`, `totalDistance`, `reachable`, `searchComplete` |
| `RouteObjective` | `FEWEST_EDGES` hoặc `LOWEST_ZOMBIES` |

Số zombie lấy từ `Road.getZombieCount()` (D-02). Road tạo không ghi số zombie thì mặc định theo status: SAFE = 0, DANGEROUS = 2, INFESTED = 5. Khi người chơi dọn sạch một road, số zombie về 0 và route ít zombie thay đổi theo.

**FEWEST_EDGES** dùng lại BFS (mọi road trừ BLOCKED), độ phức tạp O(V + E).

**LOWEST_ZOMBIES** dùng **DFS quay lui** liệt kê mọi đường đi đơn và giữ route tốt nhất:

```text
backtrack(current, path, zombiesSoFar):
    nếu current là đích  → so với route tốt nhất, giữ cái tốt hơn
    với mỗi road đi ra:
        bỏ qua nếu BLOCKED, hoặc nơi đến đã có trong path
        bỏ qua nếu zombiesSoFar + zombie của road > tốt nhất      ← CẮT NHÁNH
        thêm vào path → backtrack(...) → xóa khỏi path            ← QUAY LUI
```

- **Luật chọn:** ít zombie hơn → ít road hơn → so lần lượt từng tên địa điểm. Nhờ vậy kết quả luôn ổn định.
- **Cắt nhánh (branch and bound)** đúng vì số zombie trên road luôn ≥ 0. Phải dùng `>` chứ không phải `>=`, vì nhánh bằng zombie vẫn có thể ít road hơn. Thử dùng `>=` thì kết quả sai ở 95/156 cặp điểm.
- **Giới hạn an toàn** `MAX_EXPLORED = 100.000` bước. Vượt giới hạn thì trả route tốt nhất đã thấy với `searchComplete = false`. Bản đồ mẫu chỉ cần tối đa 756 bước.
- **Độ phức tạp:** trường hợp xấu nhất là hàm mũ (cỡ O(V!)), chấp nhận được với bản đồ nhỏ.

Ví dụ demo (Hospital → School):

| Mục tiêu | Route | Hops | Zombie |
|---|---|---|---|
| FEWEST_EDGES (BFS) | Hospital → Factory → Highway → School | 3 | 5 |
| LOWEST_ZOMBIES (DFS) | Hospital → Factory → Highway → Stadium → School | 4 | 2 |

Trên bản đồ mẫu, ở **64/156 cặp điểm** route ngắn nhất gặp nhiều zombie hơn route an toàn nhất.

### 4.5 Combat: Queue + máy trạng thái (`combat/`)

| Thành phần | Kỹ thuật |
|---|---|
| `WaveManager` | **Queue** `ArrayDeque<Zombie>`: tạo sẵn số zombie hữu hạn bằng `Random(seed)`, mỗi nhịp `poll()` một con ra sân. Không sinh vô hạn. |
| `ZombieAI` | **Máy trạng thái hữu hạn (FSM)**: `IDLE → DETECT → CHASE → ATTACK → DEAD` |
| `NoiseSystem` | Bộ đếm có tăng/giảm theo thời gian: bắn hoặc ném bom tăng tiếng ồn, tiếng ồn cao đánh thức zombie và làm wave đến nhanh hơn |
| `CombatEngine.tick(deltaMs)` | Vòng lặp game theo thời gian (giới hạn mỗi bước 250 ms; không chạy khi pause) |
| `ZombieType` (enum) | Dữ liệu cấu hình: Walker (100 HP), Runner (60 HP, nhanh), Tank (300 HP) |

```text
IDLE --(ồn lớn / người chơi lại gần)--> DETECT --(hết thời gian phản ứng)--> CHASE
CHASE --(vào tầm đánh)--> ATTACK            bất kỳ trạng thái nào --(HP = 0)--> DEAD
```

### 4.6 Giao diện 2.5D (`ui/CombatPanel.java`)

- `javax.swing.Timer` làm **vòng lặp game**: mỗi khung hình gọi `engine.tick()` rồi `repaint()`.
- **Painter's algorithm:** sắp xếp các đối tượng theo độ sâu (`Comparator`) rồi vẽ từ xa đến gần, tạo cảm giác 3D.
- `AffineTransform` dùng để co giãn theo khoảng cách, `GradientPaint` cho bầu trời, sương và ánh sáng.
- `HashSet<Integer>` lưu các phím đang giữ, nên đi lại mượt khi giữ phím.

| Phím | Hành động |
|---|---|
| W / S | Tiến / lùi (tối đa 8 m) |
| A / D | Xoay hướng nhìn |
| 1–5 | Chọn súng, dao, bom, hộp cứu thương, serum |
| Space | Dùng món đang cầm |
| F | Đổi qua lại súng / dao |
| B / H / E | Dùng ngay bom / hồi máu / serum |
| P | Tạm dừng |
| M, -, + | Tắt/bật tiếng, chỉnh âm lượng |

### 4.7 Chế độ 5 màn

Mỗi màn bắt người chơi dùng một ý DSA. Bảng mô phỏng (`AlgorithmPanel`) dưới bản đồ cho bấm **Bước tiếp / Tự chạy / Làm lại** để xem thuật toán của màn chạy từ vị trí hiện tại, hiện Queue hoặc Stack ở mỗi bước. Bảng chỉ đọc lại các bước đã ghi trong `SearchTrace`; thuật toán của game và của bảng mô phỏng dùng chung một hàm nên kết quả luôn giống nhau.

| Màn | Tên | Ý DSA | Luật chính |
|---|---|---|---|
| 1 | Lối thoát đầu tiên | BFS + Queue | Xăng = số road ít nhất + 1, đi lòng vòng là hết xăng |
| 2 | Hai con đường | DFS quay lui + Stack | Route ít road đi qua khu đầy zombie; route ít zombie dài hơn |
| 3 | Thành phố chia cắt | DFS tìm thành phần liên thông | Cứ 2 lượt một cây cầu sập; phải sang bờ có Haven trước khi bị cô lập. Combat ban đêm |
| 4 | Nhiều người kẹt lại | Insertion Sort + Queue | 3 survivor có hạn chờ; xe chở 2 người, ai lên trước xuống trước |
| 5 | Phòng tuyến cuối | BFS tính lại route + Queue wave | Cứu Mai, road đổi theo lượt, boss ở wave cuối trên đường vào Stadium |

- **Mở màn và sao:** thắng màn trước mới mở màn sau. Sao = 1 khi thắng, +1 nếu còn từ 50 máu, +1 nếu không quá số lượt chuẩn. Tiến độ lưu bằng `Properties` (`game/ProgressStore`).
- **Combat theo màn:** `CombatProfile.forLevel(level)` cho tỉ lệ Walker/Runner/Tank, số zombie cùng lúc, ban đêm và boss của từng màn.
- Chi tiết Big-O: [DSA_BIGO.md](DSA_BIGO.md) §9 (bản đồ, trace, thứ tự cứu) và [DSA_COMBAT.md](DSA_COMBAT.md) (wave, profile, boss).

---

## 5. Kiểm thử

Nhóm dùng **bộ test tự viết** (`test/TestUtils.java`) với các hàm `check()` và `checkEquals()`, chạy qua `AllTests.main()`. Nếu có test fail thì thoát với mã lỗi 1.

| File | Nội dung | Số test |
|---|---|---|
| `BFSTest` | Kích thước bản đồ; 12 route mẫu (4 tuyến × 3 strategy); không đi qua BLOCKED; oracle "BFS ngắn nhất"; trường hợp biên, tham số null | 24 |
| `DFSTest` | Liên thông; node bị cô lập bởi BLOCKED; chu trình; so khớp với BFS trên 169 cặp; kết quả ổn định và chỉ đọc | 32 |
| `UseCaseL01Test` | Kịch bản mission: safe zone, survivor, ambush, bị nhốt, bản đồ 900 node | 19 |
| `RoutePlannerTest` | Evaluator; route mẫu; luật hòa; oracle trên mọi cặp; cắt nhánh; giới hạn tìm kiếm; ambush | 35 |
| `InventoryTest` | Item, gộp cùng loại, giới hạn số lượng, dùng/bỏ đồ, chỉ đọc | 29 |
| `ItemSpawnerTest` | Cùng seed cùng kết quả; tỉ lệ rơi đồ; mỗi nơi nhặt một lần | 21 |
| `SupplyRouteTest` | Route ghé tiếp tế; oracle trên 2197 bộ điểm; ambush; nhặt đồ theo route | 18 |
| `LevelMapsTest` | Bản đồ màn 1–4, route mong đợi của từng màn, cầu sập ở màn 3, `createCity` không đổi | 23 |
| `SearchTraceTest` | Các bước BFS/DFS/thành phần liên thông; trace khớp kết quả `findRoute`/`RoutePlanner` | 37 |
| `RescueOrderTest` | Thứ tự cứu màn 4 (hạn chờ → số road → tên), các bước đổi chỗ của Insertion Sort, đồ rơi theo màn | 18 |
| `InventorySorterTest` | Hai cách sắp xếp, tính ổn định, so với `List.sort` | 10 |
| `InventoryPanelTest` | Hiển thị, nút sắp xếp, nút "Dùng" không tự trừ đồ, icon 24 px | 16 |
| `SpriteTest`, `SoundTest` | Ảnh đúng kích thước, không bị cắt viền; đủ file âm thanh và đọc được | 38 + 29 |
| `GraphTest` | Road dùng chung hai chiều, `updateRoad`, version, chặn dữ liệu sai | 47 |
| `GameStateTest` | Trạng thái ban đầu, rescue, ambush | 25 |
| `CityMapPanelTest` | Vẽ bản đồ, chọn địa điểm, tô node đã thăm và vùng liên thông | 28 |
| `AlgorithmPanelTest` | Bước tiếp / Làm lại, hiện Queue/Stack, không có trace | 16 |
| `GameEngineTest` | Di chuyển, nhặt đồ, combat, thắng / thua, tính lại route | 64 |
| `MissionTest` | Chơi trọn mission | 20 |
| `LevelTest` | 5 màn: xăng, lượt, road đổi theo lượt, cầu sập, xe FIFO, boss, thắng/thua | 70 |
| `GameWindowTest` | Chọn route hiện trên bản đồ, có và không ghé tiếp tế | 10 |
| `LevelSelectTest` | Mở màn lần lượt, sao, lưu/đọc tiến độ, chọn màn bị khóa | 32 |
| `CombatTargetTest`, `CombatMoveTest`, `CombatControlsTest` | Ngắm bắn, tiến/lùi, phím điều khiển | 14 + 9 + 9 |
| `CombatTestRunner` | 6 kịch bản combat bắt buộc (máu, tốc độ, Noise, wave hữu hạn, thua, cùng seed) | 1 (6 kịch bản) |
| `CombatProfileTest` | Profile 5 màn, ban đêm, boss | 35 |
| **Tổng** | | **710/710 PASS** |

**Test hồi quy (regression):** chốt kết quả BFS hiện tại thành "đáp án mẫu". Khi Graph được sửa (task D-02), chỉ cần chạy lại test là biết hành vi cũ có bị phá không.

### Cách chạy

```bat
REM Windows, cần JDK 17+ trong PATH
run-tests.bat
```

```bash
# Cách thủ công (mọi hệ điều hành)
javac -encoding UTF-8 -d out $(find src test -name "*.java")
java -cp out AllTests        # chạy test
java -cp out Main            # demo console BFS
java -cp out ui.CombatPanel  # demo màn chiến đấu
java -cp out ui.InventoryPanel  # demo balo
java -cp out:. ui.GameWindow   # mở game, chọn 1 trong 5 màn (Windows: out;.)
```

---

## 6. Quy trình làm việc nhóm

- **Task board:** mỗi task (D-xx, L-xx, P-xx) có người phụ trách, phụ thuộc và trạng thái trong [TASK_BOARD.md](TASK_BOARD.md).
- **Branch theo task:** ví dụ `feature/L-06-level-maps`, `fix/combat-audit-and-tests`. Test phải pass trước khi merge vào `main`.
- **Pull Request:** task combat và inventory vào `main` qua PR (#6–#16); các task còn lại được Đức merge trực tiếp từ branch sau khi chạy đủ test.
- **Definition of Done:** code đã merge, test pass, API tương thích, task board đã cập nhật.
- **Architecture Contracts:** thống nhất API trước, nên 3 người code song song được mà không đụng file của nhau.

---

## 7. Tiến độ hiện tại

| Module | Phụ trách | Trạng thái |
|---|---|---|
| Graph, BFS, SampleMaps, Main console | Đức / Long | ✅ Hoàn thành |
| DFS + test hồi quy BFS/DFS (L-01) | Long | ✅ Hoàn thành |
| RoutePlanner: ít đường nhất / ít zombie nhất (L-02) | Long | ✅ Hoàn thành (đọc zombie thật trên Road từ D-02) |
| Combat: Engine, ZombieAI, Noise, Wave, CombatPanel | Phú | ✅ Chạy độc lập được |
| Shared Road, `updateRoad`, `graphVersion` (D-02) + sửa audit G1–G4 | Đức | ✅ Hoàn thành |
| GameState, GameEngine, CityMapPanel, GameWindow (D-03..D-05) | Đức | ✅ Hoàn thành |
| Item, Inventory, ItemSpawner (L-03) | Long | ✅ Hoàn thành |
| Supply route, Insertion Sort, InventoryPanel (L-04) | Long | ✅ Hoàn thành; `CityMapPanel.setRoute(...)` đã có để vẽ route |
| Test Route/Item, tài liệu DSA + Big-O (L-05) | Long | ✅ Hoàn thành |
| Tích hợp end-to-end: mission chơi được + `MissionTest` (D-06) | Đức | ✅ Hoàn thành |
| Sửa lỗi combat C1–C4 trong audit, cân bằng NORMAL (PR #12) | Phú | ✅ Hoàn thành |
| Giao diện, combat, âm thanh làm lại (D-07) | Đức | ✅ Hoàn thành |
| Bản đồ màn 1–4, trace từng bước, thứ tự cứu, bảng mô phỏng (L-06..L-09) | Long | ✅ Hoàn thành |
| `CombatProfile` 5 màn, HUD hàng đợi zombie, ban đêm, boss, test combat (P-06..P-09) | Phú | ✅ Hoàn thành |
| Hệ thống màn, chọn màn, sao, lưu tiến độ (D-08, D-09) | Đức | ✅ Hoàn thành |

---

## 8. Hạn chế và hướng phát triển

- **Hạn chế hiện tại:** 5 màn có bản đồ cố định, chưa có trình tạo bản đồ ngẫu nhiên; chưa lưu/tải giữa chừng một màn (chỉ lưu màn đã mở và số sao).
- **DFS liệt kê mọi đường đi** có độ phức tạp hàm mũ. Cách này chấp nhận được với bản đồ 13 node; với bản đồ lớn nên chuyển sang **Dijkstra** (trọng số là số zombie) với độ phức tạp O((V + E) log V) dùng `PriorityQueue`.
- **Build:** có thể chuyển sang **Maven + JUnit 5** và thêm **GitHub Actions** để tự chạy test mỗi khi mở PR.
- **Gameplay:** thêm độ khó EASY/HARD (tạo `CombatProfile` mới) và lưu/tải giữa màn.
