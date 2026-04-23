#include "app_mqtt.h"
#include <stdlib.h>
#include <string.h>
#include "cJSON.h"
#include "esp_event.h"
#include "esp_log.h"
#include "esp_netif.h"
#include "esp_wifi.h"
#include "freertos/FreeRTOS.h"
#include "freertos/event_groups.h"
#include "mqtt_client.h"
#include "nvs_flash.h"
#include "nvs.h"

static const char *TAG = "WIFI_MQTT";
#define WIFI_CONNECTED_BIT BIT0

static EventGroupHandle_t s_wifi_event_group;
static esp_mqtt_client_handle_t s_mqtt_client = NULL;
static bool s_mqtt_connected = false;

extern int g_water_max;
extern float g_dist_min;
extern float g_dist_max;

static void wifi_event_handler(void *arg, esp_event_base_t event_base, int32_t event_id, void *event_data) {
    if (event_base == WIFI_EVENT && event_id == WIFI_EVENT_STA_START) {
        esp_wifi_connect();
    } else if (event_base == WIFI_EVENT && event_id == WIFI_EVENT_STA_DISCONNECTED) {
        s_mqtt_connected = false;
        esp_wifi_connect();
    } else if (event_base == IP_EVENT && event_id == IP_EVENT_STA_GOT_IP) {
        xEventGroupSetBits(s_wifi_event_group, WIFI_CONNECTED_BIT);
    }
}

static void mqtt_event_handler(void *handler_args, esp_event_base_t base, int32_t event_id, void *event_data) {
    esp_mqtt_event_handle_t event = event_data;
    switch ((esp_mqtt_event_id_t)event_id) {
        case MQTT_EVENT_CONNECTED:
            s_mqtt_connected = true;
            esp_mqtt_client_subscribe(s_mqtt_client, "ptit/iot/config", 1);
            break;

        case MQTT_EVENT_DATA:
            if (strncmp(event->topic, "ptit/iot/config", event->topic_len) == 0) {
                cJSON *root = cJSON_Parse(event->data);
                if (root) {
                    cJSON *wMax = cJSON_GetObjectItem(root, "waterMax");
                    cJSON *dMin = cJSON_GetObjectItem(root, "distMin");
                    cJSON *dMax = cJSON_GetObjectItem(root, "distMax");

                    if (wMax && dMin && dMax) {
                        g_water_max = wMax->valueint;
                        g_dist_min = (float)dMin->valuedouble;
                        g_dist_max = (float)dMax->valuedouble;

                        nvs_handle_t my_handle;
                        if (nvs_open("storage", NVS_READWRITE, &my_handle) == ESP_OK) {
                            nvs_set_i32(my_handle, "wMax", g_water_max);
                            nvs_set_i32(my_handle, "dMin", (int32_t)(g_dist_min * 100));
                            nvs_set_i32(my_handle, "dMax", (int32_t)(g_dist_max * 100));
                            nvs_commit(my_handle);
                            nvs_close(my_handle);
                            ESP_LOGI(TAG, "✅ Đã lưu cấu hình mới vào Flash!");
                        }
                    }
                    cJSON_Delete(root);
                }
            }
            break;
        case MQTT_EVENT_DISCONNECTED:
            s_mqtt_connected = false;
            break;
        default: break;
    }
}

void app_mqtt_init(void) {
    esp_err_t ret = nvs_flash_init();
    if (ret == ESP_ERR_NVS_NO_FREE_PAGES || ret == ESP_ERR_NVS_NEW_VERSION_FOUND) {
        ESP_ERROR_CHECK(nvs_flash_erase());
        ret = nvs_flash_init();
    }
    ESP_ERROR_CHECK(ret);

    ESP_ERROR_CHECK(esp_netif_init());
    ESP_ERROR_CHECK(esp_event_loop_create_default());
    esp_netif_create_default_wifi_sta();

    wifi_init_config_t cfg = WIFI_INIT_CONFIG_DEFAULT();
    ESP_ERROR_CHECK(esp_wifi_init(&cfg));

    s_wifi_event_group = xEventGroupCreate();
    ESP_ERROR_CHECK(esp_event_handler_instance_register(WIFI_EVENT, ESP_EVENT_ANY_ID, &wifi_event_handler, NULL, NULL));
    ESP_ERROR_CHECK(esp_event_handler_instance_register(IP_EVENT, IP_EVENT_STA_GOT_IP, &wifi_event_handler, NULL, NULL));

    wifi_config_t wifi_config = {
        .sta = {
            .ssid = WIFI_SSID,
            .password = WIFI_PASSWORD,
            .threshold.authmode = WIFI_AUTH_WPA2_PSK,
        },
    };

    ESP_ERROR_CHECK(esp_wifi_set_mode(WIFI_MODE_STA));
    ESP_ERROR_CHECK(esp_wifi_set_config(WIFI_IF_STA, &wifi_config));
    ESP_ERROR_CHECK(esp_wifi_start());

    xEventGroupWaitBits(s_wifi_event_group, WIFI_CONNECTED_BIT, pdFALSE, pdFALSE, portMAX_DELAY);

    const esp_mqtt_client_config_t mqtt_cfg = { .broker.address.uri = MQTT_BROKER_URI };
    s_mqtt_client = esp_mqtt_client_init(&mqtt_cfg);
    esp_mqtt_client_register_event(s_mqtt_client, ESP_EVENT_ANY_ID, mqtt_event_handler, NULL);
    esp_mqtt_client_start(s_mqtt_client);
}

bool mqtt_publish_data(int water_val, bool is_earthquake, float distance) {
    if (!s_mqtt_connected) return false;

    cJSON *root = cJSON_CreateObject();
    cJSON_AddNumberToObject(root, "water", water_val);
    cJSON_AddBoolToObject(root, "quake", is_earthquake);
    cJSON_AddNumberToObject(root, "distance", distance);

    char *json_str = cJSON_PrintUnformatted(root);
    int msg_id = esp_mqtt_client_publish(s_mqtt_client, MQTT_TOPIC_SENSOR, json_str, 0, 1, 0);
    free(json_str);
    cJSON_Delete(root);
    return (msg_id >= 0);
}