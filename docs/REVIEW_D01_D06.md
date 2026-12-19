# REVIEW D-01 ĐẾN D-06

**Người review:** Long · **Chủ module:** Đức · **Ngày:** 2026-12-16
**Phạm vi:** code D-01 đến D-06 trên `main` tại commit `d2485c2`.

## Kết luận

**Không có lỗi nào chặn D-01 đến D-06.** Có 1 lỗi gameplay nên sửa (R1) và 3 điểm nhỏ. Long chưa sửa các lỗi này vì chúng nằm trong module của Đức.

Đã kiểm tra:
- Đọc code và đối chiếu với `ARCHITECTURE_CONTRACTS.md`.
- Build và chạy toàn bộ test tại `d2485c2`: 387/387 pass.
- Cho một bot đơn giản chơi trọn mission với 200 seed: không crash, thắng cả 200.

Chưa kiểm tra: chơi tay trọn mission trên cửa sổ game, và chạy `play.bat` trên một máy mới clone.

## Theo từng task

| Task | Kết quả | Ghi chú |
|---|---|---|
| D-01 Build, contracts | Đạt | |
| D-02 Shared `Road`, version | Đạt | Xem R3 |
| D-03 `GameState`, rescue, ambush | Đạt | Rescue và ambush chỉ xảy ra một lần |
| D-04 `CityMapPanel` | Đạt | UI không chứa luật chơi |
| D-05 `GameEngine` | Đạt, nên sửa R1 | Xem thêm R2 |
| D-06 Tích hợp | Đạt | Bot thắng 200/200 trận, nên xem lại độ khó NORMAL cùng Phú |

## Điểm cần sửa

> **Cập nhật 2026-12-19:** R3 Đức đã sửa (Javadoc của `Road.update`). R1, R2, R4 đã sửa trên branch `fix/R1-R2-review`, có test trong `test/ReviewFixesTest.java`, chờ Đức review rồi merge.

### R1. Nhặt đồ khi balo đầy: báo đã nhặt nhưng đồ bị mất (trung bình)

**File:** `src/game/GameEngine.java`, hàm `pickup()`

**Tái hiện** (seed 42): đi Hospital → Apartment → Police rồi nhặt đồ.

| | GUN | AMMO |
|---|---|---|
| Trước khi nhặt | 1 | 12 |
| Game báo nhặt được | 1 | 15 |
| Sau khi nhặt | **1** | 27 |

**Nguyên nhân:** `Inventory.add` chỉ cất phần còn chỗ, nhưng `pickup()` không xem đã cất được bao nhiêu. Địa điểm vẫn bị đánh dấu đã nhặt nên phần thừa mất luôn.

**Đề xuất:** trước khi gọi `add`, tính `Math.min(item.getQuantity(), inventory.spaceFor(item.getType()))`. Chỉ báo và trả về số thật sự cất được, phần thừa thì báo "balo đã đầy".

### R2. Thông báo sai khi dùng medkit trong combat (nhỏ)

**File:** `src/game/GameEngine.java`, hàm `useItem()`

Đang combat mà gọi `useItem(MEDKIT)` thì game báo "Món này chỉ dùng được trong combat.". Nguyên nhân là hai trường hợp "không được hành động lúc này" và "không phải medkit" dùng chung một câu.

**Đề xuất:** tách thành hai `if` với hai thông báo riêng.

### R3. `Road.update` là public nên có thể đổi road mà version không tăng (nhỏ)

**File:** `src/model/Road.java`

Gọi `graph.getRoad("Hospital", "Factory").update(BLOCKED, 0)` thì road bị chặn nhưng `getVersion()` vẫn là 1. Khi đó `isRouteStillValid` có thể coi một route hỏng là còn đúng. Code hiện tại luôn đi qua `Graph.updateRoad` nên chưa gây lỗi.

**Đề xuất:** ghi rõ trong Javadoc của `Road.update`: chỉ `Graph.updateRoad` được gọi.

### R4. `Graph.printMap()` không còn ai gọi (nhỏ)

**Đề xuất:** xóa nếu nhóm không cần.
