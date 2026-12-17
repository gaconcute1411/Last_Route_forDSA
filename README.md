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
| Mở game (mission đầy đủ) | `play.bat [seed]` | `./play.sh [seed]` |
| Chỉ màn combat | `play-combat.bat` | `java -cp out:. ui.CombatPanel` |
| Demo console BFS | `java -cp out Main` | `java -cp out Main` |

Build thủ công: `javac -encoding UTF-8 -d out $(find src test -name "*.java")` rồi `java -cp out AllTests`.
Thư mục `out/` là output, xóa được.

## Cách chơi (mission demo)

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
- Thắng khi bạn và Mai cùng còn sống tới Stadium.

## Cấu trúc
- `src/model` dữ liệu · `src/graph` đồ thị + BFS/DFS/RoutePlanner · `src/item` đồ vật
- `src/combat` logic chiến đấu · `src/game` GameState/GameEngine · `src/ui` Swing/Java2D
- `test/` bộ test tự viết, chạy qua `AllTests`

## Project Management
- [Team Task Board](docs/TASK_BOARD.md)
- [Architecture Contracts](docs/ARCHITECTURE_CONTRACTS.md)
- [Tech stack report](docs/TECHSTACK_REPORT.md) · [DSA & Big-O](docs/DSA_BIGO.md)
- [GitHub Issues](../../issues)
