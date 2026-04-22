#ifndef DHT11_H
#define DHT11_H

#include "driver/gpio.h"

// Bạn có thể đổi chân GPIO tùy ý ở đây
#define DHT11_PIN GPIO_NUM_27

// Cấu trúc chứa dữ liệu nhiệt độ, độ ẩm
typedef struct {
    int temperature;
    int humidity;
    int status; // 0: OK, -1: Lỗi Timeout, -2: Lỗi Checksum
} dht11_data_t;

// Khởi tạo chân DHT11
void dht11_init(void);

// Hàm đọc dữ liệu từ cảm biến
dht11_data_t dht11_read(void);

#endif // DHT11_H