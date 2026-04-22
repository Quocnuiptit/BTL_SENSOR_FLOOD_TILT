#include <stdio.h>
#include "freertos/FreeRTOS.h"
#include "freertos/task.h"
#include "esp_log.h"

#include "sensors.h"
#include "app_mqtt.h"
#include "buzzer.h"
#include "HC-SR04.h" // THÊM THƯ VIỆN HC-SR04

static const char *TAG = "MAIN";

#define TASK_LOOP_DELAY_MS    1000
#define MQTT_PUBLISH_INTERVAL 5

static void main_task(void *pvParameters)
{
    (void)pvParameters;

    int loop_count = 0;

    while (1) {
        bool is_earthquake = check_earthquake_status();
        int water_level = read_water_level();
        int flood_threshold = sensors_get_flood_threshold();    
        bool is_flood = (water_level > flood_threshold);
        
        // THÊM DÒNG NÀY: Đọc khoảng cách từ HC-SR04
        float distance = hcsr04_read_distance();

        // CẬP NHẬT LOG: In thêm giá trị distance ra terminal để dễ debug
        ESP_LOGI(TAG, "[Loop %d] Earthquake=%s Water=%d Flood=%s Threshold=%d Distance=%.2fcm",
                 loop_count,
                 is_earthquake ? "YES" : "NO",
                 water_level,
                 is_flood ? "YES" : "NO",
                 flood_threshold,
                 distance);

        if (is_earthquake || is_flood) {
            buzzer_toggle();
            ESP_LOGW(TAG, "ALERT ACTIVE! Buzzer toggling...");
        } else {
            buzzer_off();
        }

        loop_count++;
        if (loop_count >= MQTT_PUBLISH_INTERVAL) {
            // CẬP NHẬT HÀM: Gửi thêm distance lên MQTT
            mqtt_publish_data(water_level, is_earthquake, distance);
            loop_count = 0;
        }

        vTaskDelay(pdMS_TO_TICKS(TASK_LOOP_DELAY_MS));
    }
}

void app_main(void)
{
    ESP_LOGI(TAG, "System booting...");

    sensors_init();
    buzzer_init();
    app_mqtt_init();
    hcsr04_init(); // THÊM DÒNG NÀY: Khởi tạo cảm biến siêu âm
    
    sensors_load_thresholds();

    xTaskCreate(
        main_task,
        "main_task",
        4096,
        NULL,
        5,
        NULL);

    ESP_LOGI(TAG, "System started. Loop=%dms MQTT every %ds",
             TASK_LOOP_DELAY_MS,
             MQTT_PUBLISH_INTERVAL);
}