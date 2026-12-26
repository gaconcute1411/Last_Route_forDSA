# AUDIT BACKEND — Last Route

**Người thực hiện:** Long · **Ngày:** 2026-12-12
**Phạm vi:** `src/model`, `src/graph`, `src/combat` (không gồm UI).
**Cách làm:** đọc code, đối chiếu [ARCHITECTURE_CONTRACTS.md](ARCHITECTURE_CONTRACTS.md), rồi **chạy chương trình thử để xác nhận từng lỗi**. Mọi lỗi dưới đây đều đã tái hiện được.

> Theo luật nhóm, Long **không tự sửa** module của người khác. Mỗi lỗi có đề xuất cách sửa để chủ module xem và tạo Issue/PR.

## Tổng quan

| Mức độ | Số lỗi | Ý nghĩa |
|---|---|---|
| 🔴 Cao | 2 | Làm sai dữ liệu một cách âm thầm, hoặc vi phạm trực tiếp contract |
| 🟠 Trung bình | 4 | Sai logic gameplay hoặc làm hỏng dữ liệu khi dùng sai cách |
| 🟢 Thấp | 3 | Thiếu kiểm tra đầu vào, lệch nhỏ về thời gian |

---

## 1. Graph / Model — chủ module: Đức

> **Cập nhật (D-02):** G1, G2, G3 đã sửa, có test trong `test/GraphTest.java`. G4 đã sửa phần `addRoad` (status null, distance/zombie âm) và `Node.setSurvivorCount` âm; phần `BFS.findRoute` Long đã sửa: strategy null ném `IllegalArgumentException`, graph null trả route rỗng (test trong `BFSTest`).

### 🔴 G1. `addNode` trùng tên xóa sạch đường của node đó
**File:** `graph/Graph.java` — `addNode(String)`
**Tái hiện:** `createCity()` rồi gọi `addNode("Hospital")`. Hospital từ 3 đường còn **0 đường**, nhưng Factory vẫn trỏ tới **object Hospital cũ**, nên đồ thị không còn nhất quán (cạnh một chiều, trỏ vào node "ma").
**Vi phạm:** Contract §4 quy tắc 5: "Không thêm node/road trùng".
**Đề xuất:** Nếu tên đã tồn tại thì trả về node cũ (hoặc ném `IllegalArgumentException`), không tạo list kề mới.

### 🔴 G2. Adjacency list và tập tên node bị lộ ra ngoài và sửa được
**File:** `Graph.getNeighbors()`, `Graph.getNodeNames()`
**Tái hiện:**
- `getNeighbors("Hospital").clear()` làm BFS Hospital → SafeZone trả về rỗng.
- `getNodeNames().remove("Store")` làm `getNode("Store") == null`, nhưng Hospital vẫn còn cạnh tới Store.
**Vi phạm:** Contract §4 quy tắc 5: "không trả adjacency list có thể sửa tùy ý từ bên ngoài". UI hoặc module khác có thể vô tình phá Graph.
**Đề xuất:** Trả về `Collections.unmodifiableList(...)` / `Collections.unmodifiableSet(...)`. Cả hai chỉ tốn O(1) và không phá code đang có, vì BFS/DFS chỉ đọc.

### 🟠 G3. `addRoad` cho phép đường trùng và đường tự nối vào chính nó
**Tái hiện:** `addRoad(A,B,SAFE)` rồi `addRoad(A,B,BLOCKED)` cho ra 2 cạnh A–B mâu thuẫn nhau. `addRoad(A,A)` thêm 2 cạnh tự nối A→A. Phép đếm "số road = tổng cạnh / 2" trong `Main` và trong test sẽ sai.
**Đề xuất:** Từ chối `from.equals(to)`, và từ chối nếu A–B đã tồn tại. Nên làm cùng task D-02, khi chuyển sang `Road` dùng chung.

### 🟢 G4. Thiếu kiểm tra đầu vào
- `BFS.findRoute(..., null)` ném `NullPointerException`. Nên trả route rỗng hoặc ném lỗi có thông báo rõ ràng.
- `addRoad` nhận `status == null` hoặc `distance < 0`; `Node.setSurvivorCount` nhận số âm.

---

## 2. Combat — chủ module: Phú

> **Cập nhật (PR #12):** C1–C4 đã sửa. C1: `ZombieAI.takeDamage` chuyển zombie IDLE sang DETECT. C2: `CombatSnapshot` giữ bản sao `Zombie.copy()`, UI sửa snapshot không ảnh hưởng engine. C3: constructor `Zombie` gọi `setCurrentHp` nên HP bị giới hạn trong 0..maxHp. C4: vừa chuyển sang DETECT thì dừng bước đó, không trừ thời gian phản ứng ngay.

### 🟠 C1. Bắn zombie đang IDLE ở xa không làm nó thức dậy
**File:** `combat/ZombieAI.java` — `takeDamage()` / `update()`
**Tái hiện:** Walker IDLE ở khoảng cách 15 m bị bắn (mất 35 HP). Tiếng ồn của một phát bắn là 15, thấp hơn ngưỡng `wakeNoise = 20`, nên zombie **vẫn IDLE** và chỉ lững thững đi tới. Người chơi có thể bắn tỉa từng con mà không bị phản công.
**Đề xuất:** Trong `takeDamage`, nếu zombie còn sống và đang `IDLE` thì chuyển sang `DETECT` (hoặc `CHASE`).

### 🟠 C2. `CombatSnapshot` chia sẻ chung object `Zombie` với engine
**File:** `combat/CombatSnapshot.java`
**Tái hiện:** `snapshot.getActiveZombies().get(0).setCurrentHp(0)` làm zombie trong engine **chết thật**. List chỉ được sao chép nông: UI không thêm/xóa được phần tử, nhưng vẫn sửa được từng zombie.
**Vi phạm:** Contract §7: "`CombatSnapshot` … chỉ đọc từ UI", "UI không tự trừ HP".
**Ghi chú thêm:** `CombatPanel` cũng đọc thẳng `CombatEncounter`, mà class này có setter public.
**Đề xuất:** Snapshot chứa DTO chỉ đọc (ví dụ `ZombieView`: id, type, hp, state, distance), hoặc bản sao của từng `Zombie`.

### 🟠 C3. Constructor đầy đủ của `Zombie` không giới hạn HP
**File:** `model/Zombie.java`
**Tái hiện:** `new Zombie(..., hp = 9999, ...)` giữ nguyên 9999 dù WALKER chỉ có tối đa 100 HP. Với hp = −50, zombie bị coi là đã chết dù state là CHASE.
**Đề xuất:** Gọi `setCurrentHp(currentHp)` trong constructor để dùng lại logic giới hạn sẵn có.

### 🟢 C4. Thời gian phản ứng DETECT bị ngắn đi một bước
**File:** `ZombieAI.update()`
Khi chuyển IDLE → DETECT, timer bị trừ `dt` ngay trong cùng lần gọi. Ví dụ `detectDelayMs = 250` với bước 250 ms thì zombie chuyển sang CHASE ngay, không có thời gian phản ứng. Với khung hình 16 ms thì gần như không nhận ra.
**Đề xuất:** `return 0` ngay sau khi chuyển sang DETECT.

### 🟢 C5. Ghi chú thiết kế (không phải lỗi)
- `startEncounter` ép `maxPlayerHp = max(100, playerHp)`, nên chưa hỗ trợ trường hợp player có máu tối đa thấp hơn 100.
- `CombatResult` không có lượng tài nguyên **còn lại**. Đức cần trừ phần đã dùng vào Inventory, việc này cần chốt với Long (L-03).

---

## 3. Graph / DFS — chủ module: Long (tự kiểm tra)

### 🟢 D1. DFS đệ quy tràn stack khi đồ thị rất sâu
**Tái hiện:** chuỗi 1.000 node chạy OK; chuỗi 10.000 node bị `StackOverflowError`.
**Quyết định:** Giữ bản đệ quy vì dễ giải thích khi thuyết trình, và bản đồ game chỉ có vài chục node (lưới 30×30 = 900 node chạy trong 2 ms). Giới hạn này đã ghi trong Javadoc của `DFS`. Nếu sau này có bản đồ lớn thì đổi sang DFS dùng `ArrayDeque` làm stack.

### Những phần đã kiểm tra và đúng
- BFS: không bao giờ đi qua BLOCKED (đã thử mọi cặp điểm với cả 3 strategy), luôn trả đường ít cạnh nhất, xử lý đúng node không tồn tại và `from == to`.
- Combat: pause dừng thời gian và hồi chiêu; zombie chết không tấn công; wave hữu hạn; cùng seed cho cùng wave; hết đạn hoặc vũ khí đang hồi chiêu thì không tốn vật phẩm; người chơi chết được xét trước chiến thắng.

---

## 4. Kiểm thử bổ sung cho L-01

File `test/UseCaseL01Test.java` có 19 test theo kịch bản mission:

| Use case | Câu hỏi GameEngine sẽ hỏi |
|---|---|
| UC1 | Từ chỗ spawn có tới được cả 3 safe zone không? |
| UC2 | Tất cả 15 survivor có cứu được không? |
| UC3 | Người chơi chỉ đi đường SAFE thì thoát được về đâu? |
| UC4 | Các chặng của mission demo có đi được không? |
| UC5 | Sau ambush (School–Stadium BLOCKED, School–Highway INFESTED), còn đường thoát không, và đi qua đâu? |
| UC6 | Nếu ambush nhốt School lại, hệ thống có phát hiện được không? |
| UC7 | Đường INFESTED là đường tắt nhưng phải đánh nhau |
| UC8 | Bản đồ 900 node có còn chạy nhanh không? |

**Kết quả toàn bộ:** `run-tests.bat` cho **52/52 PASS** (BFS 20, DFS 13, Use case 19).

## 5. Việc cần làm tiếp (đã xong hết)

| Lỗi | Chủ module | Gợi ý gộp vào task |
|---|---|---|
| G1, G2, G3, G4 | Đức | D-02 (Shared Road) — ✅ đã sửa |
| C1, C2, C3, C4 | Phú | PR #12 — ✅ đã sửa |
| Cách trừ tài nguyên giữa `CombatResult` và Inventory | Long + Phú + Đức | D-05 — ✅ `GameEngine.applyCombatCost` trừ đồ đã dùng |
