# Last Route - DSA Project
A zombie survival and rescue game developed in Java,
applying Data Structures and Algorithms.

## Team Members
- Đức — Leader / Core Architecture & Integration
- Long — Pathfinding & Item System
- Phú — Zombie AI & Combat System

## Yêu cầu
- JDK 17 trở lên (`javac`, `java` trong PATH). Không cần thư viện ngoài, không cần Maven.

## Build, test, chạy

| Việc | Windows | macOS / Linux |
|---|---|---|
| Build + chạy toàn bộ test | `run-tests.bat` | `./run-tests.sh` |
| Mở game (chọn 1 trong 5 màn) | `play.bat [seed]` | `./play.sh [seed]` |
| Chỉ màn combat | `play-combat.bat` | `java -cp out:. ui.CombatPanel` |
| Demo console BFS | `java -cp out Main` | `java -cp out Main` |

Build thủ công: `javac -encoding UTF-8 -d out $(find src test -name "*.java")` rồi `java -cp out AllTests`.
Thư mục `out/` là output, xóa được.

## 5 màn chơi

Game mở ở màn hình **chọn màn**. Màn sau mở khi thắng màn trước; sao (1–3) và màn đã mở được lưu vào
`~/.last_route_progress.properties` (xóa file này để chơi lại từ đầu).

| Màn | Tên | Ý DSA | Luật |
|---|---|---|---|
| 1 | Lối thoát đầu tiên | BFS + Queue | Xăng = số road ít nhất + 1, đi lòng vòng là hết xăng |
| 2 | Hai con đường | DFS quay lui + Stack | Route ít road đi qua khu đầy zombie, route ít zombie thì dài hơn |
| 3 | Thành phố chia cắt | DFS tìm thành phần liên thông | Cứ 2 lượt một cây cầu sập; phải sang bờ có Haven trước khi bị cô lập. Combat ban đêm |
| 4 | Nhiều người kẹt lại | Insertion Sort + Queue | 3 survivor có hạn chờ; xe chở 2 người, ai lên trước xuống trước |
| 5 | Phòng tuyến cuối | BFS tính lại route + Queue wave | Mission cứu Mai, road đổi theo lượt, boss ở wave cuối (đường vào Stadium) |

Sao: 1 khi thắng, +1 nếu còn từ 50 máu, +1 nếu không quá số lượt chuẩn của màn.

**Bảng mô phỏng** dưới bản đồ: bấm **Bước tiếp** / **Tự chạy** / **Làm lại** để xem thuật toán của màn chạy từng bước
từ vị trí hiện tại. Node đã thăm được tô xanh, số vàng là vị trí trong Queue/Stack, màn 3 tô mỗi vùng liên thông một màu.

## Cách chơi (mission demo, màn 5)

`Hospital → (Store: nhặt đồ) → School: cứu Mai → bị phục kích → Stadium (Safe Zone)`

- Bấm vào một địa điểm **kề** trên bản đồ để đi. Road có zombie (số cạnh đầu zombie trên đường) sẽ mở màn combat;
  thắng thì tới nơi và road được dọn sạch.
- Màu road: xanh SAFE, cam DANGEROUS, đỏ INFESTED, xám gạch chéo BLOCKED (không đi được).
- Thùng tiếp tế cạnh địa điểm: còn đồ chưa nhặt. Viền vàng: mục tiêu hiện tại. Nét trắng đang chạy: route gợi ý
  (nút BFS = ít road nhất, DFS = ít zombie nhất).
- Muốn ghé lấy đồ trước: chọn địa điểm rồi bấm **Ghé tiếp tế**. Nhặt đồ xong, route tự quay về mục tiêu chính.
- Combat: W/S tiến/lùi (tối đa 8 m, lùi về tới chỗ xuất phát), A/D xoay (nhả phím thì giữ nguyên hướng).
  Phím 1-5 chọn súng, dao, bom, hộp cứu thương, serum; **Space** dùng món đang cầm. F đổi qua lại súng/dao, P tạm dừng, M tắt/bật tiếng, - và + chỉnh âm lượng
  (B/H/E vẫn dùng ngay bom/hồi máu/serum).
  Súng trúng con nằm dưới dấu + (dấu + chuyển xanh); bắn trượt không tốn đạn. Dao với tới 2,5 m:
  ưu tiên con dưới dấu +, không có thì chém con gần nhất.
- Thắng khi bạn và mọi survivor của màn cùng còn sống tới Safe Zone (màn 5: Mai, Stadium).

## Cấu trúc
- `src/model` dữ liệu · `src/graph` đồ thị + BFS/DFS/RoutePlanner · `src/item` đồ vật
- `src/combat` logic chiến đấu · `src/game` GameState/GameEngine · `src/ui` Swing/Java2D
- `test/` bộ test tự viết, chạy qua `AllTests`

## Project Management
- [Team Task Board](docs/TASK_BOARD.md)
- [Architecture Contracts](docs/ARCHITECTURE_CONTRACTS.md)
- [Tech stack report](docs/TECHSTACK_REPORT.md) · [DSA & Big-O](docs/DSA_BIGO.md)
- [GitHub Issues](../../issues)
