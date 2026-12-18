# GIẢI THÍCH DSA VÀ BIG-O — PHẦN ROUTE VÀ ITEM

**Phụ trách:** Long
**Liên quan:** [TECHSTACK_REPORT.md](TECHSTACK_REPORT.md) · [ARCHITECTURE_CONTRACTS.md](ARCHITECTURE_CONTRACTS.md)

Ký hiệu: **V** = số địa điểm (13), **E** = số đường (22), **n** = số món trong danh sách cần sắp xếp (balo có tối đa 6 loại).

## 1. Bảng tổng hợp

| Thao tác | Cấu trúc / giải thuật | Thời gian | Bộ nhớ |
|---|---|---|---|
| `BFS.findRoute` | Queue + `parent` | O(V + E) | O(V) |
| `DFS.reachableNodes` | Đệ quy + `visited` | O(V + E) | O(V) |
| `RoutePlanner.plan` FEWEST_EDGES | BFS | O(V + E) | O(V) |
| `RoutePlanner.plan` LOWEST_ZOMBIES | DFS quay lui + cắt nhánh | Xấu nhất hàm mũ, cỡ O(V!) | O(V) |
| `RoutePlanner.planViaSupply` | Hai lần LOWEST_ZOMBIES rồi ghép | Như trên, nhân 2 | O(V) |
| `Inventory.add / use / remove / count` | `EnumMap` (mảng theo enum) | O(1) | O(số loại) |
| `InventorySorter.sort` | Insertion Sort | Tốt nhất O(n), xấu nhất O(n²) | O(n) |

## 2. BFS và DFS khác nhau ở đâu?

- **BFS** dùng hàng đợi (vào trước ra trước), lan ra theo từng lớp. Lần đầu chạm đích là đường **ít đoạn nhất**.
- **DFS** đi sâu hết một nhánh rồi quay lại. Hợp để hỏi "**có tới được không**" và để liệt kê các đường đi.

Cả hai thăm mỗi node một lần và nhìn mỗi road hai lần (một lần từ mỗi đầu), nên đều là O(V + E).

## 3. Đường ngắn nhất chưa chắc an toàn nhất

Hospital → School trên bản đồ mẫu:

| Mục tiêu | Route | Số road | Zombie |
|---|---|---|---|
| FEWEST_EDGES | Hospital → Factory → Highway → School | 3 | 5 |
| LOWEST_ZOMBIES | Hospital → Factory → Highway → Stadium → School | 4 | 2 |

BFS coi mọi road như nhau nên không thấy zombie. LOWEST_ZOMBIES thử các đường đi bằng **quay lui**:

1. Thêm một địa điểm vào `path`.
2. Đệ quy đi tiếp từ địa điểm đó.
3. Xóa địa điểm khỏi `path` để thử hướng khác.

**Cắt nhánh:** nếu đường đang đi đã nhiều zombie hơn route tốt nhất thì bỏ luôn. Cách này đúng vì số zombie trên road không bao giờ âm, đi tiếp chỉ có thể bằng hoặc tăng.

**Sao không dùng Dijkstra?** Dijkstra nhanh hơn nhiều trên bản đồ lớn: O((V + E) log V). Ở đây bản đồ chỉ có 13 địa điểm nên quay lui vẫn đủ nhanh, và nó thể hiện rõ kỹ thuật đệ quy. Bộ test dùng Dijkstra để kiểm tra lại kết quả trên mọi cặp điểm.

## 4. Ghé điểm tiếp tế: `planViaSupply`

Bài toán: từ Hospital đến School, nhưng phải ghé Store lấy đồ.

Chia thành hai bài nhỏ rồi ghép:

```text
Chặng 1: Hospital → Apartment → Store                                     (0 zombie)
Chặng 2: Store → Apartment → Police → Highway → Stadium → School          (2 zombie)
Ghép:    Hospital → Apartment → Store → Apartment → Police → Highway → Stadium → School
         7 road, 2 zombie, distance 33
```

- **Vì sao ghép lại vẫn tối ưu?** Đã bắt buộc qua Store thì hai chặng không ảnh hưởng nhau. Tổng = chặng 1 + chặng 2, nên mỗi chặng nhỏ nhất thì tổng nhỏ nhất.
- **Store chỉ xuất hiện một lần** khi ghép, vì nó vừa là cuối chặng 1 vừa là đầu chặng 2.
- **Apartment xuất hiện hai lần** là bình thường: mỗi chặng không lặp địa điểm, nhưng cả hành trình thì được.
- **Quy ước:** road đi hai lần thì zombie tính hai lần. Con số này có thể cao hơn thực tế nếu người chơi đã diệt zombie ở lượt đầu.

## 5. Insertion Sort cho balo

Giống xếp bài trên tay: lấy từng món, chèn vào đúng chỗ trong phần bên trái đã xếp xong.

Ví dụ xếp theo số lượng giảm dần:

```text
[1, 12, 2]   ban đầu
[12, 1, 2]   chèn 12: lớn hơn 1 nên đứng trước
[12, 2, 1]   chèn 2: lớn hơn 1, nhỏ hơn 12
```

| | Insertion Sort | Merge Sort |
|---|---|---|
| Xấu nhất | O(n²) | O(n log n) |
| Đã sắp sẵn | O(n) | O(n log n) |
| Bộ nhớ phụ (bản kinh điển) | O(1) | O(n) |
| Ổn định | Có | Có |

- **Vì sao chọn Insertion Sort?** Balo tối đa 6 loại, nên nhiều nhất chỉ 6 × 5 / 2 = 15 lần so sánh. Code ngắn và dễ kiểm tra.
- **Ổn định (stable)** nghĩa là hai món cùng số lượng giữ nguyên thứ tự ban đầu. Có được nhờ chỉ dời khi món mới **thật sự** phải đứng trước, bằng nhau thì không dời.
- Hàm `sort` tạo bản sao để không làm đổi danh sách gốc, nên bộ nhớ của cả hàm là O(n).

## 6. Kiểm chứng bằng test

| Phần | Cách kiểm tra độc lập |
|---|---|
| BFS | So với liệt kê toàn bộ đường đi trên 169 cặp điểm |
| LOWEST_ZOMBIES | So với Dijkstra và với liệt kê toàn bộ trên 169 cặp điểm |
| `planViaSupply` | So với Floyd–Warshall trên cả 2197 bộ (đầu, tiếp tế, đích) |
| Insertion Sort | So với `List.sort` của Java trên 500 danh sách ngẫu nhiên |

## 7. Câu hỏi có thể gặp khi thuyết trình

**Vì sao BFS dùng Queue mà không dùng Stack?** Queue xử lý hết các node gần trước rồi mới tới node xa. Đổi sang Stack thì thành đi sâu, không còn đảm bảo đường ít đoạn nhất.

**Sao cắt nhánh dùng `>` mà không dùng `>=`?** Một đường bằng số zombie vẫn có thể ít road hơn. Dùng `>=` sẽ bỏ mất đường đó.

**Bản đồ lớn thì sao?** Quay lui có thể rất chậm, nên có giới hạn `MAX_EXPLORED` = 100.000 bước cho mỗi lần tìm. Chạm giới hạn thì kết quả ghi `searchComplete = false`. Lúc đó nên đổi sang Dijkstra.

**Vì sao balo dùng `EnumMap`?** Loại đồ là enum cố định nên dùng được làm chỉ số mảng: đếm, thêm, bớt đều O(1).

## 8. Số zombie thật trên road

Trước D-02, `RouteEvaluator` chỉ **ước lượng** zombie theo trạng thái road. Bây giờ nó đọc số thật từ `Road`.

| | Trước D-02 | Hiện tại |
|---|---|---|
| `RouteEvaluator.zombiesOn(edge)` | Suy từ status: SAFE 0, DANGEROUS 2, INFESTED 5 | `edge.getZombieCount()`, đọc từ `Road` |
| Version ghi vào `RouteResult` | Luôn là 0 | `graph.getVersion()` lúc tính route |
| Road BLOCKED | Ném lỗi | Vẫn ném lỗi: road không đi được thì không có chi phí |

Các số 0 / 2 / 5 vẫn là giá trị **mặc định** khi tạo road mà không ghi số zombie. Vì vậy các route mẫu trong test cũ không đổi.

**Thuật toán không đổi.** `RoutePlanner` chỉ hỏi số zombie qua một hàm `zombiesOn`, nên đổi nguồn dữ liệu chỉ phải sửa một chỗ. Cắt nhánh vẫn đúng vì `Road` không cho số zombie âm.

### Ví dụ trên bản đồ mission (`createRescueDemo`)

| Highway – School | Route Hospital → School ít zombie nhất | Số road | Zombie |
|---|---|---|---|
| DANGEROUS, 2 zombie (ban đầu) | Hospital → Factory → Highway → School | 3 | 2 |
| DANGEROUS, 4 zombie | Hospital → Factory → Highway → Stadium → School | 4 | 2 |

Trạng thái vẫn là DANGEROUS, chỉ số zombie tăng từ 2 lên 4 là route tốt nhất đổi theo. Cách ước lượng cũ không thấy được khác biệt này.

### Version dùng để làm gì?

1. `Graph.updateRoad` đổi được dữ liệu thì `version` tăng 1. Gọi lại với dữ liệu y hệt thì không tăng.
2. `RouteResult` nhớ version lúc nó được tính.
3. `GameEngine.isRouteStillValid` so hai số. Bằng nhau thì route chắc chắn còn đi được, chỉ tốn O(1). Khác nhau thì kiểm tra lại từng road, tốn O(L × d), với L = số địa điểm trên route và d = số road tối đa của một địa điểm.

Khác version không có nghĩa là route hỏng: road bị đổi có thể không nằm trên route đó.

### Một `Road` cho cả hai chiều

Mỗi road hai chiều có hai `Edge` cùng trỏ vào **một** `Road`. Sửa `Road` một lần thì cả hai chiều thấy ngay, không thể xảy ra chuyện A → B bị chặn mà B → A vẫn mở.

## 9. Chế độ 5 màn: bản đồ, mô phỏng từng bước, thứ tự cứu (L-06, L-07, L-09)

### Bản đồ màn 1–4 (`LevelMaps`)

| Màn | Bản đồ | Ý DSA | Điều test kiểm tra |
|---|---|---|---|
| 1 | 7 địa điểm, 9 road | BFS + Queue | Route ít road nhất Hospital → Checkpoint dài 3 road (xăng = 3 + 1) |
| 2 | 9 địa điểm, 12 road | DFS quay lui vs BFS | BFS: Camp → Alley → Mall → Shelter (3 road, 10 zombie). DFS: Camp → Subway → Tunnel → Farm → Shelter (4 road, 0 zombie) |
| 3 | 10 địa điểm, 2 bờ, 3 cầu | Thành phần liên thông | Sập 2 cầu vẫn 1 vùng; sập cả 3 thì tách thành 2 vùng |
| 4 | 11 địa điểm, 3 survivor | Sắp xếp + Queue | Thứ tự cứu theo độ khẩn rồi khoảng cách BFS |

Màn 5 dùng lại `SampleMaps.createRescueDemo()`. `createCity()` không đổi.

### Ghi lại từng bước (`SearchTrace`, `SearchStep`)

Mỗi bước chụp lại **container** (Queue của BFS, đầu hàng ở chỉ số 0; hoặc Stack của DFS, đáy ở chỉ số 0) và danh sách node đã thăm. Bảng mô phỏng chỉ đọc bước thứ i, không chạy lại thuật toán.

| Hàm | Các loại bước | Thời gian thuật toán | Thêm do chụp trạng thái |
|---|---|---|---|
| `BFS.trace` | ENQUEUE, VISIT (poll), FOUND | O(V + E) | O(V) mỗi bước |
| `DFS.traceLowestZombies` | VISIT (push), BACKTRACK (pop), FOUND | Hàm mũ (quay lui) | O(V) mỗi bước |
| `DFS.connectedComponents` | (không trace) | O(V + E) + O(V log V) sắp tên | — |
| `DFS.traceComponents` | NEW_COMPONENT, VISIT, BACKTRACK, FOUND | O(V + E) | O(V) mỗi bước |
| `RescueOrderPlanner.trace` | VISIT (lấy phần tử i), SWAP, FOUND | O(k²) | O(k) mỗi bước |

**Không viết thuật toán hai lần.** `BFS.findRoute` và `BFS.trace` dùng chung một hàm `search`; `RoutePlanner` (LOWEST_ZOMBIES) và `DFS.traceLowestZombies` dùng chung hàm quay lui. Khi không cần trace thì truyền `recorder = null`, nên kết quả game và kết quả mô phỏng chắc chắn giống nhau (test so sánh trên nhiều cặp điểm, `BFSTest.goldenRoutes` vẫn pass).

### Thành phần liên thông

1. Duyệt các node theo thứ tự tên.
2. Gặp node chưa thuộc vùng nào: chạy DFS từ đó (bỏ road BLOCKED). Mọi node DFS chạm tới là một vùng.
3. Lặp tới hết node. Mỗi node được thăm đúng một lần → O(V + E).

Ở màn 3, khi vùng chứa player không còn chứa Safe Zone thì không thể thắng nữa.

### Thứ tự cứu (`RescueOrderPlanner`)

- Khóa so sánh: ít lượt còn lại hơn → ít road hơn (BFS) → tên.
- Insertion Sort dạng đổi chỗ hai phần tử kề nhau: mỗi lần đổi chỗ là một bước vẽ được.
- k survivor: k lần BFS O(k(V + E)) + sắp xếp O(k²). Với k = 3 thì gần như tức thì.
- Xe chở tối đa 2 người, ai lên trước xuống trước: đó là **Queue (FIFO)**, dùng `ArrayDeque`.

### Đồ rơi theo màn

`ItemSpawner.spawn(seed, locations)` nhận danh sách điểm rơi đồ của màn. Địa điểm được xét theo thứ tự tên (`TreeSet`) nên cùng seed + cùng danh sách luôn ra cùng đồ, bất kể thứ tự danh sách đưa vào.
