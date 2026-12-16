# Phần 1: B cơ bản

## Cách build
1. Cài JDK 17.
2. Mở terminal trong thư mục này, chạy `./gradlew build` (Windows: `gradlew.bat build`). Lần đầu cần mạng và hơi lâu.
3. Lấy `build/libs/abstory-1.0.0.jar` bỏ vào thư mục `mods`, cùng Fabric API cho 1.20.1.
4. Chạy thử nhanh khi đang phát triển: `./gradlew runClient`.

## Cần thử
- Vào thế giới sinh tồn mới: B xuất hiện cạnh bạn, nơi đó là nhà. `/bhome` để đổi nhà.
- Chuột phải để nói chuyện; cầm hoa rồi chuột phải để tặng.
- B đánh quái, né creeper, tối về nhà, ngắm hoa, thỉnh thoảng tìm bạn.
- B chết thì hồi sinh ở nhà sau 10 giây (khi bạn ở gần nhà).

## Phần 2: cần thử thêm
- Đặt giường gần nhà (trong 8 khối): tối B đi ngủ.
- Trồng lúa hoặc cà rốt gần nhà: B gặt và trồng lại.
- B chặt phần thân dưới của cây tự nhiên quanh nhà. Tắt việc làm ruộng và chặt gỗ bằng `/gamerule mobGriefing false`.
- Chuột phải khi cầm thức ăn hoặc giáp để đưa cho B.

## Phần 3: cần thử thêm
- Đứng gần B (16 khối) rồi gõ: "chào", "bạn khỏe không", "nhớ gì không".
- Chờ B hỏi, mở khung chat (phím T) và bấm vào câu trả lời màu xanh (hiệu lực 60 giây).
- Tặng hoa, hạ quái đang đánh B, rồi nghe B nhắc lại.

## Phần 4: cần thử thêm
Nên dùng thế giới mới và bật cheat.
- Chương 1: B dựng nhà khi gần nhà có đất phẳng trống.
- `/bstory next` để sang chương sau; `/bstory dossier` thay cho việc tìm ra hồ sơ (Phần 5 sẽ thay thế).
- Chương 3 sau khi có hồ sơ: tay không, cúi người, chuột phải vào B.
- Chương 5: sau 4 ngày, đứng gần B và gần nhà để xem đoạn kết.

## Phần 5: manh mối
- Thùng gỗ (barrel) xuất hiện quanh nhà từ chương 2. Phòng trắng có thêm một thùng.
- Gửi người chơi thư mục `kho_luu_tru`. Không gửi file GIAI_MA.md và thư mục tools.

## Phần 6: kết thúc
- Sau đoạn kết có 5 bông hoa ký ức quanh nhà. Chuột phải để xem hồi tưởng.
- Xem đủ 5 đoạn: cầm hoa, cúi người, chuột phải mặt đất gần nhà.

## Build trên GitHub (không cần cài Java)
1. Tạo repository mới, tải toàn bộ nội dung đã giải nén lên (gồm cả thư mục `.github`).
2. Mở tab Actions, chọn "build". Xong thì tải file `abstory-jar`.
3. Nếu báo đỏ, chép đoạn lỗi có chữ `error:`.

## Các phần đã làm
2. Sinh hoạt: ăn, ngủ, làm ruộng, chặt gỗ, hái hoa, trang bị.
3. Trí nhớ và hội thoại: nhớ sự kiện, lựa chọn trả lời, độ thân thiết.
4. Cốt truyện: chương 1 đến 6 và suy giảm trí nhớ.
5. Manh mối và ARG: sách, mật mã, tài liệu PDF.
6. Kết thúc, hồi tưởng, hoàn thiện.
