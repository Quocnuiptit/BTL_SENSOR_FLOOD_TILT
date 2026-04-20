# Hệ Thống Cảnh Báo Thiên Tai (Lũ Lụt & Động Đất) - ESP32

## 🛠 Cấu hình Phần cứng (Hardware)
- **MCU:** ESP32-WROOM
- **Cảm biến nghiêng (Tilt):** 03 đầu cảm biến rời (mạch RC lọc nhiễu) kết nối chân **GPIO 12, 14, 27**.
- **Cảm biến nước (Water):** Chân Analog **GPIO 34**.
- **Còi báo (Buzzer):** Chân **GPIO 25**.
- **Giao thức:** MQTT (gửi dữ liệu lên App người dùng).

## 📋 Danh sách 9 Use Cases cho Nhóm 3 Người
1. **Khởi tạo hệ thống:** Cấu hình Driver GPIO (Input/Output) và ADC.
2. **Xử lý chống nhiễu:** Thuật toán Debouncing cho 3 cảm biến nghiêng (linh kiện rời).
3. **Phát hiện động đất:** Logic xác nhận khi ≥ 2 cảm biến nghiêng bị kích hoạt đồng thời.
4. **Phát hiện lũ lụt:** Đọc và xử lý ngưỡng điện áp từ cảm biến nước chân 34.
5. **Cảnh báo cục bộ:** Điều khiển còi chân 25 kêu theo các nhịp khác nhau tùy loại thiên tai.
6. **Kết nối mạng:** Quản lý Wifi và kết nối đến MQTT Broker.
7. **Truyền tin:** Đóng gói JSON và Publish dữ liệu cảm biến định kỳ.
8. **Cấu hình từ xa:** App người dùng gửi lệnh MQTT để thay đổi ngưỡng (Threshold) báo động.
9. **Chế độ khẩn cấp:** Lưu trạng thái vào bộ nhớ NVS và tối ưu hóa điện năng.

## 📂 Cấu trúc thư mục đề xuất
- `/main`: Chứa luồng chạy chính (app_main.c).
- `/components/sensors`: Driver đọc cảm biến nghiêng và nước.
- `/components/network`: Xử lý Wifi và MQTT.