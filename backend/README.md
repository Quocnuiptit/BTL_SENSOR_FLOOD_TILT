# Sensor Flood Backend

Java backend nay duoc dat giua firmware ESP32 hien co va giao dien web:

- Nhan telemetry tu MQTT topic `sensor/flood_earthquake`
- Chuan hoa thanh du lieu trang thai va canh bao
- Cung cap REST API cho dashboard
- Phuc vu frontend tinh ngay tu Spring Boot
- Cho phep cap nhat nguong va publish lenh cau hinh nguoc lai qua MQTT

## Data flow

1. ESP32 publish JSON nhu hien tai: `{"water": 2345, "quake": false}`
2. Backend subscribe topic sensor va luu lich su in-memory
3. Frontend goi REST API dinh ky de cap nhat dashboard
4. Khi nguoi van hanh doi nguong, backend publish JSON cau hinh len command topic

## Run

May hien tai co Java 21 nhung chua co Maven, nen toi da scaffold theo chuan Maven/Spring Boot nhung chua build thu truc tiep duoc.

Khi may co Maven:

```powershell
cd backend
mvn spring-boot:run
```

Sau do mo `http://localhost:8080`.
