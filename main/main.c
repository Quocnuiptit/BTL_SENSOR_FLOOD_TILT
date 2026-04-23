#include <stdio.h>
#include "freertos/FreeRTOS.h"
#include "freertos/task.h"
#include "esp_log.h"
#include "nvs_flash.h"
#include "nvs.h"

#include "sensors.h"
#include "app_mqtt.h"
#include "buzzer.h"
#include "HC-SR04.h"

static const char *TAG = "MAIN";

// Khai báo biến Global
int g_water_max = 100;
float g_dist_min = 10.0;
float g_dist_max = 50.0;

static void main_task(void *pvParameters)
{
    int publish_count = 0;

    while (1) {
        bool is_earthquake = check_earthquake_status();
        int water_level = read_water_level();
        float distance = hcsr04_read_distance();

        bool is_flood = (water_level > g_water_max);
        bool is_dist_alert = (distance != -1.0) && (distance < g_dist_min || distance > g_dist_max);

        if (is_earthquake || is_flood || is_dist_alert) {
            buzzer_toggle();
            ESP_LOGW(TAG, "🚨 ALERT! Water: %d/%d | Dist: %.1f (Min:%.1f, Max:%.1f) | Quake: %d", 
                     water_level, g_water_max, distance, g_dist_min, g_dist_max, is_earthquake);
        } else {
            buzzer_off();
        }

        publish_count++;
        if (publish_count >= 5) {
            mqtt_publish_data(water_level, is_earthquake, distance);
            publish_count = 0;
        }

        vTaskDelay(pdMS_TO_TICKS(1000));
    }
}

void app_main(void)
{
    ESP_LOGI(TAG, "Hệ thống đang khởi động...");

    sensors_init();
    buzzer_init();
    hcsr04_init();
    
    app_mqtt_init();
    
    // Load cấu hình từ NVS
    nvs_handle_t my_handle;
    if (nvs_open("storage", NVS_READONLY, &my_handle) == ESP_OK) {
        nvs_get_i32(my_handle, "wMax", (int32_t *)&g_water_max);
        
        int32_t dmin, dmax;
        if (nvs_get_i32(my_handle, "dMin", &dmin) == ESP_OK) g_dist_min = dmin / 100.0f;
        if (nvs_get_i32(my_handle, "dMax", &dmax) == ESP_OK) g_dist_max = dmax / 100.0f;
        
        nvs_close(my_handle);
        ESP_LOGI(TAG, "✅ Đã load Flash -> WaterMax: %d, DistMin: %.1f, DistMax: %.1f", 
                 g_water_max, g_dist_min, g_dist_max);
    }

    xTaskCreate(main_task, "main_task", 4096, NULL, 5, NULL);
}