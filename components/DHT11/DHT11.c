#include "dht11.h"
#include "rom/ets_sys.h"
#include "freertos/FreeRTOS.h"
#include "freertos/task.h"

// Hàm phụ trợ: Chờ chân tín hiệu đạt trạng thái mong muốn với timeout
static int wait_for_state(int state, int timeout_us) {
    int time_count = 0;
    while (gpio_get_level(DHT11_PIN) != state) {
        if (time_count >= timeout_us) {
            return -1; // Timeout
        }
        ets_delay_us(1);
        time_count++;
    }
    return time_count;
}

void dht11_init(void) {
    gpio_reset_pin(DHT11_PIN);
    // Để chân ở trạng thái Open-Drain kết hợp pull-up nội
    gpio_set_direction(DHT11_PIN, GPIO_MODE_INPUT_OUTPUT_OD);
    gpio_set_pull_mode(DHT11_PIN, GPIO_PULLUP_ONLY);
    gpio_set_level(DHT11_PIN, 1);
}

dht11_data_t dht11_read(void) {
    dht11_data_t result = {0, 0, -1};
    uint8_t data[5] = {0, 0, 0, 0, 0};

    // 1. Gửi tín hiệu Start (Kéo xuống LOW ít nhất 18ms)
    gpio_set_level(DHT11_PIN, 0);
    vTaskDelay(pdMS_TO_TICKS(20));

    // 2. Kéo lên HIGH và đợi cảm biến phản hồi
    gpio_set_level(DHT11_PIN, 1);
    ets_delay_us(30);

    // 3. Đọc tín hiệu phản hồi từ cảm biến
    if (wait_for_state(0, 80) == -1) return result; // Cảm biến phải kéo xuống LOW ~80us
    if (wait_for_state(1, 80) == -1) return result; // Cảm biến phải kéo lên HIGH ~80us
    if (wait_for_state(0, 80) == -1) return result; // Chuẩn bị truyền bit đầu tiên

    // 4. Đọc 40 bit dữ liệu (5 byte)
    for (int i = 0; i < 40; i++) {
        // Đợi tín hiệu kéo lên HIGH (bắt đầu truyền bit)
        if (wait_for_state(1, 60) == -1) return result;
        
        // Đo thời gian mức HIGH để xác định bit 0 hay bit 1
        int high_time = wait_for_state(0, 100);
        if (high_time == -1) return result;

        int byte_idx = i / 8;
        data[byte_idx] <<= 1;
        // Nếu mức HIGH dài hơn 40us -> bit 1. Ngắn hơn (khoảng 26-28us) -> bit 0
        if (high_time > 40) {
            data[byte_idx] |= 1;
        }
    }

    // 5. Kiểm tra tính toàn vẹn của dữ liệu (Checksum)
    if (data[4] == ((data[0] + data[1] + data[2] + data[3]) & 0xFF)) {
        result.humidity = data[0];
        result.temperature = data[2];
        result.status = 0; // Đọc thành công
    } else {
        result.status = -2; // Lỗi Checksum
    }

    return result;
}