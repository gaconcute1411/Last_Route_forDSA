# Last Route · Chỉ đạo hình ảnh

Mở [bảng tham chiếu](REFERENCE_BOARD.html) trực tiếp trong trình duyệt. Chọn một thẻ để xem các góc nhìn, nguồn và file. [Manifest](ASSET_MANIFEST.json) lưu đường dẫn tương đối từ assets/references.

![Combat Demo](../../assets/references/style/demo3.png)

## Mốc hình ảnh

Khung hình lấy trực tiếp từ CombatPanel với seed 42. Camera cao 1,2 m. Ở 960 × 600, đường chân trời nằm gần y = 253 và trục đường ở x = 480. Giữ dải giữa thoáng. Đặt vật thể lớn ở mép đường. Kiểm tra lại ở 640 × 400.

| Vai trò | Màu đề xuất | Cách áp dụng |
|---|---|---|
| Trời | #080816 → #8C3E38 | Dải tối xuống đỏ gạch theo code hiện tại |
| Mặt đường | #232126 | Tối hơn vỉa hè |
| Sương | #76515F | Tập trung quanh đường chân trời |
| Đèn | #F6CB78 | Quầng hẹp, tránh phủ đầu nhân vật |
| Walker / Runner / Tank | #45547B / #A83939 / #654367 | Áo kết hợp dáng và ký tự W, R, T |
| Tuyến đường | #60BB92 / #F3BB53 / #F06C64 / #89929D | SAFE, DANGEROUS, INFESTED, BLOCKED kèm kiểu nét và icon |

## Cách đọc cảnh

- Cảnh chiến đấu dùng dáng người nhìn thẳng, sương và nhịp cửa sổ để thể hiện chiều sâu. Kiểm tra hai nhân vật chồng bên trái trong FRAME_03.
- Bản đồ dùng hình khối nhìn chéo từ trên xuống. Giữ vị trí 13 node, 22 đường và nhãn tên. Không suy ra trạng thái an toàn từ kiến trúc.
- Kho đồ ưu tiên nét sáng 2 px trên lưới 24 px, số lượng tách khỏi biểu tượng. Phương tiện nằm ngoài kho đồ.
- Ảnh ban ngày chỉ dùng để đọc vật liệu và tỷ lệ. Ánh sáng cuối lấy từ demo và Graaff Reinet. Mọi đề xuất này nằm ngoài runtime.
