# Last Route · PNG cho Java2D

![Balo](../../docs/art/InventoryPanel.png)

## Kho đồ đã tích hợp

Chạy từ thư mục gốc sau khi build bằng `java -cp out ui.InventoryPanel`. Panel 380 × 360 đọc PNG 24 × 24 theo tên ItemType và BACKPACK. Khi đóng gói JAR, giữ đường dẫn assets/game/inventory/ ở gốc classpath. Nếu không tìm được PNG, tên vật phẩm và số lượng vẫn hiện.

Bản PNG đã có sẵn. Giữ hai file LICENSE trong inventory khi bàn giao.

## Cảnh chiến đấu

![CombatPanel hiện tại](../../docs/art/Combat335.png)

Mở `play-combat.bat` ở gốc dự án để biên dịch và chạy Combat Demo. Nếu đã build, chạy `java -cp out ui.CombatPanel` từ thư mục gốc. Main vẫn là demo console tìm đường.

CombatPanel sử dụng `zombies/WALKER`, `RUNNER`, `TANK`, ba ảnh tay cầm vũ khí trong `weapons` và 17 PNG trong street. CombatArt đọc từ classpath hoặc thư mục hiện hành lúc tạo panel. Khi thiếu ảnh nhân vật hoặc nhà, panel dùng hình vẽ dự phòng. Khởi động lại sau khi thay PNG.

Mặt tiền, xe và đạo cụ được xuất sẵn từ các model. Nguồn CC0 gồm [KayKit City Builder Bits](https://github.com/KayKit-Game-Assets/KayKit-City-Builder-Bits) và [Quaternius](https://quaternius.com/packs/zombieapocalypsekit.html). Vết nứt mặt đường dùng biên rút gọn từ Street_Straight_Crack1.

## Thông số sprite

![Sprite](../../docs/art/Sprites.png)

Các biểu tượng bản đồ, PLAYER và SURVIVOR vẫn dành cho màn hình khác.

### Bản đồ

Mỗi node lấy đúng tên từ SampleMaps, ví dụ `locations/SafeZone.png`. Ảnh vuông 128 px lấy từ góc 3/4 của 13 khối OBJ nội bộ. Đặt tâm ảnh lên tọa độ node. Thử cạnh 32 hoặc 48 px. Vẽ tuyến ở phía sau và tên node ở phía trước.

### Zombie trong combat

Mỗi file `zombies/<LOẠI>.png` rộng 1536 px, cao 1344 px. Lưới 4 cột × 3 hàng, mỗi ô 384 × 448 px, bàn chân ở (192, 436), người đứng cao 370 px. Khung 0-7 là bước đi, 8-11 là tấn công: giơ tay, chồm tới, vung xuống, thu tay. `CombatArt.frameFor` chọn khung theo trạng thái và hồi chiêu cắn. Ảnh tạo bằng Gemini.

Ba sheet WALKER, RUNNER, TANK trong `characters` là bản cũ, combat không còn dùng.

### Nhân vật

Mỗi file `characters/<ID>.png` rộng 2048 px, cao 512 px. Lưới 8 cột × 2 hàng, mỗi ô 256 px. Hàng 0 là Idle, một giây mỗi chu kỳ. Hàng 1 dùng thời lượng trong bảng. Cột bắt đầu từ 0. Mỗi file chỉ có góc chính diện.

| ID | Model Quaternius | Hàng 1 | Chu kỳ | Chiều cao đề xuất |
|---|---|---|---|---|
| WALKER | Zombie_Basic | Walk | 1,333 s | 1,80 m |
| RUNNER | Zombie_Basic, thu hẹp thân và đổi màu | Run | 0,667 s | 1,746 m |
| TANK | Zombie_Chubby | Walk | 1,333 s | 2,25 m |
| SURVIVOR | Characters_Lis | Walk | 1 s | Theo cảnh |
| PLAYER | Characters_Matt | Walk | 1 s | Theo cảnh |

Dùng chân tại (128, 244) trong ô làm điểm neo cố định. Vùng chuyển động cao 232 px. Nếu nhân vật cao h pixel trên màn hình, nhân cả kích thước ô và điểm neo với h / 232. Không căn lại theo từng khung vì sẽ làm mất độ nhún.

```java
int column = (int) (elapsedSeconds * 8 / cycleSeconds) % 8;
int row = moving ? 1 : 0;
BufferedImage frame = sheet.getSubimage(column * 256, row * 256, 256, 256);
```

Có thể cắt sẵn 16 ô khi nạp. Dùng thời gian chạy của game để đồng bộ khi tạm dừng. Chưa có hàng riêng cho các trạng thái khác. Màu phân loại trong sprite nằm trên da và quần của zombie thay cho màu áo đề xuất trong reference.

## Nguồn

- [Quaternius Zombie Apocalypse Kit](https://quaternius.com/packs/zombieapocalypsekit.html) · CC0. Sprite được dựng từ mesh, rig, atlas và clip của bộ này.
- [Lucide](inventory/LICENSE-ui.txt) cho BACKPACK, AMMO, BOMB. [Tabler](inventory/LICENSE-inventory.txt) cho MEDKIT, SERUM. GUN và KNIFE là ký hiệu nội bộ.
- [Nguồn và giấy phép](../../docs/art/ASSET_SOURCES.md).
