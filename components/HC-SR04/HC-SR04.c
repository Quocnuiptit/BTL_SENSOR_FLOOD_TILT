#include "HC-SR04.h"
#include "freertos/FreeRTOS.h"
#include "freertos/task.h"      // <--- THÊM DÒNG NÀY VÀO ĐÂY
#include "esp_timer.h"
#include "rom/ets_sys.h" 
#include "esp_log.h"

// ... (phần code bên dưới giữ nguyên) ...
static const char *TAG = "HC-SR04";

void hcsr04_init(void) {
    // 1. Cấu hình chân TRIG là Output
    gpio_reset_pin(TRIG_PIN);
    gpio_set_direction(TRIG_PIN, GPIO_MODE_OUTPUT);
    gpio_set_level(TRIG_PIN, 0); // Đưa về mức LOW ban đầu

    // 2. Cấu hình chân ECHO là Input
    gpio_reset_pin(ECHO_PIN);
    gpio_set_direction(ECHO_PIN, GPIO_MODE_INPUT);
}

float hcsr04_read_distance(void) {
    // Đảm bảo TRIG đang ở mức LOW
    gpio_set_level(TRIG_PIN, 0);
    ets_delay_us(2);
    
    // Phát xung mức HIGH trong 10 micro-giây để kích hoạt cảm biến
    gpio_set_level(TRIG_PIN, 1);
    ets_delay_us(10);
    gpio_set_level(TRIG_PIN, 0);

    // Bắt đầu tính thời gian để xử lý timeout
    int64_t max_wait_time = esp_timer_get_time() + 30000; // Timeout 30ms (tương đương khoảng cách đo > 4m)

    // Chờ chân ECHO bật lên mức CAO (1)
    while (gpio_get_level(ECHO_PIN) == 0) {
        if (esp_timer_get_time() > max_wait_time) {
            ESP_LOGW(TAG, "Lỗi: Quá thời gian chờ ECHO lên mức 1 (Không có cảm biến hoặc hỏng dây)");
            return -1.0;    
        }
    }
    // Ghi nhận thời điểm sóng âm bắt đầu dội về
    int64_t start_time = esp_timer_get_time();

    // Chờ chân ECHO hạ xuống mức THẤP (0)
    while (gpio_get_level(ECHO_PIN) == 1) {
        if (esp_timer_get_time() > max_wait_time) {
            ESP_LOGW(TAG, "Lỗi: Quá thời gian chờ ECHO xuống mức 0");
            return -1.0;
        }
    }
    // Ghi nhận thời điểm kết thúc nhận sóng
    int64_t end_time = esp_timer_get_time();

    // Tính toán thời gian sóng đi và về (micro-giây)
    int64_t duration = end_time - start_time;

    // Tính khoảng cách
    // Vận tốc âm thanh là 340 m/s = 0.034 cm/us
    // Khoảng cách = (Thời gian * 0.034) / 2 = Thời gian / 58.82
    float distance = (float)duration / 58.82f;

    return distance;

    
}   
void hcsr04_measure_and_print(uint32_t delay_ms) {
    // 1. Gọi hàm đo khoảng cách
    float distance = hcsr04_read_distance();
    
    // 2. In kết quả
    if (distance > 0) {
        printf("Khoang cach do duoc: %.2f cm\n", distance);
    } else {
        printf("Khong the do duoc khoang cach!\n");
    }
    
    // 3. Nghỉ delay (nếu delay_ms > 0)
    if (delay_ms > 0) {
        vTaskDelay(pdMS_TO_TICKS(delay_ms));
    }
}