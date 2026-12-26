# LAST ROUTE — TASK BOARD

**Nhóm:** Đức (Leader) · Long · Phú  
**Repository:** [Last_Route_forDSA](https://github.com/gaconcute1411/Last_Route_forDSA)  
**Baseline:** `main` — `515acd8` (bản console ban đầu)
**Trạng thái:** Đã hoàn thành cả 27 task (Sprint 0–4); `main` build được, 710/710 test pass.

## 1. Mục tiêu và code hiện có

Từ bản Java console hiện tại, xây dựng **một mission chơi được**:

`Hospital → [Store: nhặt item] → School: cứu 1 survivor → Ambush → Stadium: Safe Zone`

- Sau rescue: `School–Stadium` chuyển **BLOCKED**, `School–Highway` chuyển **INFESTED**; game tính lại route. Road BLOCKED không thể đi qua.
- BFS tìm đường **ít cạnh**; DFS duyệt/đánh giá các route **ít zombie** trên map nhỏ.
- Đi qua đường có zombie sẽ mở Combat View: zombie di chuyển, tấn công, phản ứng với Noise; thắng khi **player và survivor còn sống** đến Stadium.
- **Đã có:** `Graph`, `Node`, `Edge`, `RoadStatus`, `BFS`, `RouteStrategy`, `SampleMaps` (13 locations, 22 roads), `Main` chạy console.
- **Chưa có:** Dynamic Road, DFS, GameState, Items, Combat, GUI, tests/build chuẩn. **Giữ `SampleMaps.createCity()` để kiểm thử hồi quy.**

## 2. Phân công chính

| Thành viên | Phụ trách | Module chính |
|---|---|---|
| **Đức (Leader)** | Core Architecture, GameState, Map UI, Integration, review/merge | `graph/Graph.java`, `model/Road.java`, `game/*`, `ui/CityMapPanel.java`, `Main.java` |
| **Long** | BFS/DFS, RoutePlanner, Inventory/Items, Sorting | `graph/BFS.java`, `graph/DFS.java`, `graph/RoutePlanner.java`, `item/*`, `ui/InventoryPanel.java` |
| **Phú** | Zombie models, CombatEngine, AI, Noise, Combat UI | `model/Zombie*.java`, `combat/*`, `ui/CombatPanel.java` |

> Mỗi module có một người chịu trách nhiệm chính. Thống nhất public API trước khi thay đổi module của nhau.

## 3. Danh sách nhiệm vụ (27 tasks)

**Trạng thái:** `TODO` → `IN PROGRESS` → `IN REVIEW` → `DONE`; dùng `BLOCKED` nếu có phụ thuộc chưa giải quyết.

### Sprint 0 — Foundation

| ID | Người | Task / kết quả cần có | Phụ thuộc | Status |
|---|---|---|---|---|
| D-01 | Đức | Chốt JDK, build/test và API contracts (`README`, `docs/ARCHITECTURE_CONTRACTS.md`) | — | DONE |
| D-02 | Đức | Shared mutable `Road`, cập nhật hai chiều, `graphVersion` và tests | D-01 | DONE |
| L-01 | Long | BFS regression tests; DFS traversal + connectivity | API Graph | DONE |
| P-01 | Phú | `Zombie`, `ZombieType`, `CombatEncounter`, combat contracts | D-01 | DONE |

**Mốc M0:** Build chạy; Sample Map cũ không hỏng; thay đổi road đồng bộ hai chiều; 3 người thống nhất API.

### Sprint 1 — Core Gameplay Logic

| ID | Người | Task / kết quả cần có | Phụ thuộc | Status |
|---|---|---|---|---|
| D-03 | Đức | `GameState`, `Player`, 1 `Survivor`, rescue/ambush event | D-02 | DONE |
| L-02 | Long | DFS simple paths, risk score, BFS vs safest route, tests | D-02, L-01 | DONE |
| L-03 | Long | Item/Inventory, seeded random, pickup một lần, tests | GameState API | DONE |
| P-02 | Phú | `CombatEngine`: HP, damage, ammo, Walker/Runner/Tank, tests | P-01, Inventory API | DONE |

**Mốc M1:** Có thể kiểm thử Graph, route, item pickup, combat độc lập, chưa cần GUI.

### Sprint 2 — Playable Game & UI

| ID | Người | Task / kết quả cần có | Phụ thuộc | Status |
|---|---|---|---|---|
| D-04 | Đức | Java Swing/Java2D City Map + ambush warning | D-03, L-02 | DONE |
| D-05 | Đức | `GameEngine`: move, rescue, encounter, win/lose | D-03, L-02, L-03, P-02 | DONE |
| L-04 | Long | Supply Route, Insertion Sort, Inventory UI, route overlay | L-02, L-03, Map UI API | DONE |
| P-03 | Phú | Zombie chase/attack, Noise, finite waves, NORMAL difficulty | P-02 | DONE |
| P-04 | Phú | Combat View 2.5D, controls, HUD/zombie counter | P-02, P-03 | DONE |

**Mốc M2:** Đi được từ Map View đến rescue, đường thay đổi, gặp zombie và chiến đấu trở lại Map View.

### Sprint 3 — Integration & Documentation

| ID | Người | Task / kết quả cần có | Phụ thuộc | Status |
|---|---|---|---|---|
| D-06 | Đức | Tích hợp end-to-end, build/run, README, win/lose tests, review PR | M2 | DONE |
| L-05 | Long | Route/Item tests, giải thích DSA + Big-O | L-04 | DONE |
| P-05 | Phú | Combat tests, cân bằng NORMAL, pause/noise/HP/counter | P-04 | DONE |

**Mốc M3:** Clone mới → build → test → chạy trọn một mission, không crash.

### Sprint 4 — Chế độ 5 màn

Mỗi màn bắt người chơi dùng một ý DSA và có bảng mô phỏng thuật toán chạy từng bước. Interface chốt: `docs/ARCHITECTURE_CONTRACTS.md` §8b.

| ID | Người | Task / kết quả cần có | Phụ thuộc | Status |
|---|---|---|---|---|
| D-07 | Đức | Đưa bản làm lại UI/combat/âm thanh lên `main` | — | DONE |
| L-06 | Long | `LevelMaps.level1()..level4()` + thứ tự cầu sập màn 3 | — | DONE |
| L-07 | Long | `SearchStep`, `SearchTrace`, `BFS.trace`, `DFS.traceLowestZombies`, `DFS.connectedComponents`, `DFS.traceComponents` | — | DONE |
| P-06 | Phú | `CombatProfile` cho 5 màn | — | DONE |
| P-07 | Phú | HUD: 5 zombie sắp vào (`spawnQueue`) và 3 con gần nhất | D-07 | DONE |
| L-09 | Long | `RescueOrderPlanner` (Insertion Sort, trace đổi chỗ), đồ rơi theo màn, `DSA_BIGO.md` | L-06 | DONE |
| D-08 | Đức | `LevelDefinition`, `LevelCatalog`, `GameEngine.newLevel`, xăng/lượt/road đổi theo lượt, xe FIFO, hook tô bản đồ | D-07 | DONE |
| L-08 | Long | `AlgorithmPanel`: Bước tiếp / Tự chạy / Làm lại, hiện Queue/Stack | L-07, D-08 | DONE |
| P-08 | Phú | Ban đêm (màn 3), boss (màn 5) | P-06, P-07 | DONE |
| P-09 | Phú | Test 5 profile, `CombatTestRunner` vào `test/`, `DSA_COMBAT.md` | P-08 | DONE |
| D-09 | Đức | Màn hình chọn màn, sao 1–3, lưu tiến độ (`Properties`), thẻ giới thiệu DSA, ghép L-08 + P-07/P-08 | D-08, L-08, P-08 | DONE |
| D-10 | Đức | Rút gọn còn 3 màn: BFS, DFS quay lui, Insertion Sort + Queue (bỏ màn cầu sập và màn cứu Mai) | D-09 | DONE |
| D-11 | Đức | Hướng dẫn chơi trong game cho người mới: 9 trang, phím F1, tự mở ở lần chơi đầu | D-10 | DONE |

**Mốc M4:** Clone mới → build → test → chọn màn 1 chơi tới màn 3; mỗi màn xem được thuật toán chạy từng bước.

## 4. Quy ước tích hợp bắt buộc

- **Đức:** `Graph.updateRoad(...)` cập nhật trạng thái đường hai chiều; `GameEngine` quyết định state/game flow.
- **Long:** `RoutePlanner` đọc Graph nhưng **không sửa Graph**; BFS chỉ tối ưu số cạnh; DFS đánh giá risk trên map nhỏ.
- **Phú:** `CombatEngine` quản lý HP, zombie còn sống, damage và Noise; UI chỉ hiển thị state.
- Route phải được kiểm tra lại sau ambush; INFESTED đi được nhưng cần combat, BLOCKED không đi được.
- Item dùng seeded random để test tái lập; zombie waves hữu hạn; rescue chỉ trigger một lần.

## 5. GitHub workflow & Definition of Done

1. Tạo **1 GitHub Issue cho mỗi Task ID**; gắn assignee, Sprint và dependency. Dùng GitHub Projects theo dõi status.
2. Làm trên branch riêng, ví dụ: `feature/D-02-shared-road`, `feature/L-02-route-planner`, `feature/P-03-zombie-ai`.
3. Mở Pull Request vào `main`, ghi `Closes #<issue-number>`; **không push trực tiếp lên `main`**.
4. PR được ít nhất 1 người khác review; PR của Đức do Long hoặc Phú review. Đức phụ trách merge và giữ `main` build được.
5. Chỉ đánh dấu **DONE** khi code đã merge, test/build thực sự pass, API tương thích và Issue/Project đã cập nhật.

> **Thực tế áp dụng:** nhóm theo dõi tiến độ trên bảng này thay vì GitHub Issues. Task của Phú và L-04/L-05 vào `main` qua Pull Request (#6–#16). Các task còn lại làm trên branch `feature/<TaskID>-...` hoặc `fix/...`, chạy đủ test rồi Đức merge vào `main`; riêng L-01..L-03 được commit thẳng lên `main` ở giai đoạn đầu.

**Smoke tests cuối dự án:** Map vẫn có 13 nodes/22 roads; BFS cũ không lỗi; road đổi hai chiều; rescue chỉ xảy ra một lần; không đi qua BLOCKED; item nhặt một lần; zombie chase/attack + Noise đúng; counter giảm khi zombie chết; pause dừng combat; chỉ thắng khi cả hai về Stadium an toàn; 3 màn mở lần lượt, mô phỏng khớp route của game.
