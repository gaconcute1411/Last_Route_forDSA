# Giải thích DSA và Big-O — phần combat

**Phạm vi:** `src/combat`, dữ liệu `src/model/Zombie.java` và phần chọn zombie để hiển thị trong `src/ui/CombatPanel.java`.

Ký hiệu: **N** = tổng số zombie của wave, **A** = số zombie đang hoạt động, **Q** = số zombie trong hàng đợi, **k** = số zombie tối đa cần hiển thị gần nhất. Hồ sơ hiện giới hạn số zombie trên sân; `WaveManager.Config.maxWaveSize` mặc định chặn wave ở 10.000 con.

## 1. Bảng cấu trúc dữ liệu và độ phức tạp

| Thành phần | Cấu trúc / cách làm | Thời gian | Bộ nhớ |
|---|---|---:|---:|
| `CombatEncounter.activeZombies` | `ArrayList<Zombie>` cho zombie đang ở trên sân | Duyệt / tìm mục tiêu O(A); thêm, xóa cuối danh sách O(1) / O(A) khi xóa giữa | O(A) |
| `CombatEncounter.spawnQueue` | `ArrayDeque<Zombie>` theo FIFO | Thêm cuối và lấy đầu O(1) | O(Q) |
| `WaveManager.prepareWave` | Vòng lặp tạo zombie với `Random(seed)` rồi xếp vào queue | O(N) | O(N) |
| `WaveManager.update` | Lấy tối đa một zombie ở đầu queue để đưa ra sân | O(1) | O(1) phụ |
| `CombatPanel.nearestZombies` | `PriorityQueue` (min-heap) theo khoảng cách, hòa thì theo id | Tạo heap bằng cách thêm A phần tử O(A log A); lấy k con O(k log A) | O(A) |
| `CombatSnapshot` | Sao chép từng zombie đang hoạt động và tối đa 5 zombie sắp ra | O(A + min(5, Q)) = O(A) | O(A + min(5, Q)) = O(A) |
| `CombatProfile.forLevel` | Tra cứu mảng cố định 5 phần tử | O(1) | O(1) |
| `ZombieAI.update` | Máy trạng thái trên một zombie | O(1) | O(1) |

## 2. Queue spawn và nhịp wave

`CombatEncounter` tách zombie thành hai nhóm:

- `activeZombies`: các zombie đang được AI cập nhật và có thể tương tác với người chơi.
- `spawnQueue`: các zombie đã được tạo nhưng chưa xuất hiện.

Queue dùng `ArrayDeque` và hoạt động theo FIFO: zombie được thêm cuối bằng `add`, và `WaveManager.releaseNext` lấy con đầu bằng `poll`. Mỗi lần cập nhật chỉ thả tối đa một con; sân không vượt `getMaxActive`. Khi queue rỗng sẽ không có zombie mới tự sinh.

`prepareWave` dùng seed để tạo toàn bộ N zombie một lần. Với profile cấp độ, mỗi zombie được chọn theo ba tỷ lệ WALKER/RUNNER/TANK. Với NORMAL kế thừa, tỷ lệ được tính từ cấu hình và stage. Nếu profile có boss, phần tử cuối của wave được thay thành boss. Vì mỗi zombie chỉ được tạo một lần, chuẩn bị wave tốn O(N) thời gian và O(N) bộ nhớ. Sau đó, một lần `update` lấy queue và đưa tối đa một zombie lên sân trong O(1).

Nhịp spawn giảm khi stage hoặc tiếng ồn tăng, nhưng bị chặn bởi `minSpawnIntervalMs`. Do số lượng wave bị giới hạn, hàng chờ có kích thước hữu hạn và có thể dự đoán.

## 3. `PriorityQueue` chỉ phục vụ hiển thị

`CombatPanel.nearestZombies` đưa các zombie còn sống vào `PriorityQueue`, ưu tiên khoảng cách nhỏ nhất; nếu khoảng cách bằng nhau thì ưu tiên id nhỏ hơn. Nó lấy ra tối đa `k` zombie để vẽ trong bảng trạng thái.

Với A zombie đầu vào, tạo heap bằng cách thêm lần lượt tốn O(A log A); lấy k phần tử đầu heap tốn O(k log A), tổng quát O(A log A + k log A). Heap cần O(A) bộ nhớ phụ. Queue này không quyết định zombie nào bị đánh trong luật combat: `CombatEngine` tìm mục tiêu bằng cách duyệt danh sách hoạt động, O(A).

Danh sách dùng để hiển thị đến từ `CombatSnapshot` (bản sao), nên `poll` trên heap không làm thay đổi queue spawn hay trận đấu.

## 4. Snapshot và sao chép zombie

Mỗi lần engine trả kết quả, `CombatSnapshot` sao chép trạng thái scalar và tạo bản sao riêng cho từng zombie hoạt động. Phần xem trước duyệt queue bằng iterator, lấy tối đa `UPCOMING_PREVIEW_LIMIT = 5` phần tử mà không `poll` queue thật; snapshot tiếp tục gọi `Zombie.copy()` cho các phần tử đó.

`Zombie.copy()` sao chép trạng thái của một zombie trong O(1). Vì vậy snapshot tốn O(A + min(5, Q)) thời gian và bộ nhớ, tức O(A) với giới hạn xem trước cố định. Danh sách getter không cho sửa cấu trúc danh sách; các `Zombie` bên trong là bản sao riêng, nên thay đổi chúng không ảnh hưởng `CombatEncounter`.

## 5. Hồ sơ combat theo level

`CombatProfile` là đối tượng bất biến, giữ tỷ lệ ba loại zombie, giới hạn zombie đồng thời, tầm phát hiện, thông tin ban đêm và boss. `forLevel` kiểm tra level thuộc 1..5 rồi lấy hồ sơ từ mảng, O(1).

| Level | WALKER / RUNNER / TANK | Tối đa cùng lúc | Tầm phát hiện | Bối cảnh |
|---:|---:|---:|---:|---|
| 1 | 77% / 20% / 3% | 4 | 6.0 m | Bình thường |
| 2 | 70% / 23% / 7% | 5 | 6.5 m | Bình thường |
| 3 | 63% / 26% / 11% | 5 | 4.5 m | Ban đêm; tầm nhìn 12 m |
| 4 | 56% / 29% / 15% | 6 | 7.5 m | Bình thường |
| 5 | 49% / 32% / 19% | 6 | 8.0 m | Có boss |

Level ngoài khoảng này bị từ chối bằng `IllegalArgumentException`; `forLevelClamped` là lựa chọn riêng nếu caller muốn kẹp level về biên hợp lệ.

## 6. Wave, AI và chi phí mỗi tick

`ZombieAI` cập nhật từng zombie theo máy trạng thái:

```text
IDLE → DETECT → CHASE → ATTACK
  └────────────────────→ DEAD
```

Zombie `IDLE` phát hiện người chơi khi đủ gần hoặc tiếng ồn đạt ngưỡng. Sau thời gian phản ứng, nó đuổi theo theo tốc độ của `ZombieType`; khi vào tầm đánh thì tấn công sau hồi chiêu. Một lần cập nhật một zombie chỉ làm một số phép so sánh/tính toán cố định nên là O(1), không dùng bộ nhớ phụ đáng kể.

`CombatEngine.tick` chia thời gian lớn thành các bước tối đa 250 ms để tránh zombie di chuyển xuyên qua người chơi. Nếu có **S** bước con và mỗi bước có A zombie hoạt động, phần cập nhật AI là O(S × A), ngoài ra còn có các lượt duyệt danh sách O(A) để dọn zombie chết/xét điều kiện kết thúc. Hành động tìm mục tiêu hoặc gây sát thương diện rộng cũng duyệt danh sách active, O(A).

`NoiseSystem` lưu mức ồn và bộ đếm thời gian trên `CombatEncounter`. Tăng/đọc mức ồn O(1). `update` giảm ồn theo từng khoảng thời gian đã trôi; nếu có **r** chu kỳ giảm trong một lần gọi thì tốn O(r), bộ nhớ phụ O(1).

## 7. Ý chính khi thuyết trình

- Dùng **FIFO queue** để zombie xuất hiện theo thứ tự đã sinh; queue không tự tạo thêm phần tử.
- Dùng **PriorityQueue/min-heap** để lấy các zombie gần nhất cần hiển thị, nhưng không đưa luật gameplay vào UI.
- Snapshot sao chép dữ liệu để UI quan sát mà không vô tình làm đổi trận.
- Profile bất biến giúp mỗi level chứa một cấu hình rõ ràng; tra cứu level là O(1).
- AI là **finite-state machine**; một zombie cập nhật O(1), chi phí chính của mỗi bước là duyệt A zombie đang hoạt động.
