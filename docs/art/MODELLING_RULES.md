# Quy ước dựng hình

1. Tra ID trong [manifest](ASSET_MANIFEST.json). Với node, đọc OBJ cùng district.mtl, ảnh thực tế và model phụ ở support. Với glTF, giữ nguyên đường dẫn .bin và texture. Giữ bản gốc riêng khi chỉnh.
2. Lấy dáng theo rule. Bốn ô từ trái qua phải là 3/4, trước (+Z), bên (+X), sau (−Z). Mỗi ô tự căn vừa khung, không đo chiều cao bằng pixel giữa hai ô. Đây là phép chiếu mesh tĩnh, bỏ các phụ kiện rời của Lis và Matt. Kiểm tra clip trên rig gốc.
3. Dùng Y hướng lên, gốc tại mặt đất dưới tâm chân hoặc nền. Quy ước 1 đơn vị = 1 m cho mô hình làm việc. Chuẩn hóa bằng chiều cao mục tiêu chia chiều cao mesh ở tư thế đứng. Tránh kéo giãn riêng một trục. OBJ là khối phác, kích thước đề xuất, chưa có UV, nội thất hoặc collision.
4. Khi dựng nhân vật, so Walker 1,80 m, Runner 1,746 m, Tank 2,25 m theo ZOMBIE_UNIT_M và heightMul. Zombie_Arm chỉ cho nhịp chạy. Zombie_Ribcage chỉ cho họa tiết. Runner cuối cần đủ đầu và hai tay. Kiểm tra Idle, Walk hoặc Run ở khung đầu, giữa và cuối.
5. Nếu nhóm duyệt sprite, xuất PNG trong suốt với điểm neo giữa hai bàn chân. Thử dáng ở chiều cao 48, 96, 192 px. Với bản đồ, thử 32 và 48 px, giữ chi tiết nhận diện và tránh che cạnh. Kiểm tra hai kích thước màn hình trước khi bàn giao cho chủ module.
6. Test nhanh với Hospital → Store → SafeZone như ba mẫu hình riêng. Bệnh viện có khối sảnh cao, cửa hàng có mái sọc, khu an toàn có cổng xanh. Đường nối thực tế luôn lấy từ Graph.

## Phạm vi

Các model dùng cho tham chiếu ngoại tuyến. Combat Demo và [InventoryPanel](../../assets/references/style/inventory.png) phản ánh giao diện đã chạy. Kho đồ hiện có hàng cao 40 px trong panel 380 × 360. Khi thêm icon 24 px, chừa 8 px phía trên và dưới, giữ tên cùng số lượng bên trái và nút Dùng bên phải. Bản đồ, icon và màu phân tuyến là đề xuất. Không nạp glTF, OBJ hay SVG trực tiếp vào Swing. Không thay đổi API hoặc logic game.
