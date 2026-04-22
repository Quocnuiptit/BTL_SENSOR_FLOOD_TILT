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
#include "sensors.h"

static const char *TAG = "WIFI_MQTT";
#define WIFI_CONNECTED_BIT BIT0

static EventGroupHandle_t s_wifi_event_group;
static esp_mqtt_client_handle_t s_mqtt_client = NULL;
static bool s_mqtt_connected = false;

static void wifi_event_handler(void *arg, esp_event_base_t event_base,
                               int32_t event_id, void *event_data)
{
    (void)arg;
    (void)event_data;

    if (event_base == WIFI_EVENT) {
        switch (event_id) {
        case WIFI_EVENT_STA_START:
            ESP_LOGI(TAG, "Wi-Fi STA started, connecting...");
            esp_wifi_connect();
            break;

        case WIFI_EVENT_STA_DISCONNECTED:
            ESP_LOGW(TAG, "Wi-Fi disconnected. Auto reconnect...");
            s_mqtt_connected = false;
            esp_wifi_connect();
            break;

        default:
            break;
        }
    } else if (event_base == IP_EVENT && event_id == IP_EVENT_STA_GOT_IP) {
        ip_event_got_ip_t *event = (ip_event_got_ip_t *)event_data;
        ESP_LOGI(TAG, "Got IP: " IPSTR, IP2STR(&event->ip_info.ip));
        xEventGroupSetBits(s_wifi_event_group, WIFI_CONNECTED_BIT);
    }
}

static bool topic_matches(const char *topic, int topic_len, const char *expected)
{
    size_t expected_len = strlen(expected);
    return (topic_len == (int)expected_len) && (strncmp(topic, expected, expected_len) == 0);
}

static void handle_threshold_command(const char *payload, int payload_len)
{
    cJSON *root = cJSON_ParseWithLength(payload, payload_len);
    if (root == NULL) {
        ESP_LOGW(TAG, "Invalid command JSON received");
        return;
    }

    cJSON *warning_item = cJSON_GetObjectItemCaseSensitive(root, "warningThreshold");
    cJSON *flood_item = cJSON_GetObjectItemCaseSensitive(root, "floodThreshold");

    int warning_threshold = sensors_get_warning_threshold();
    int flood_threshold = sensors_get_flood_threshold();

    if (cJSON_IsNumber(warning_item)) {
        warning_threshold = warning_item->valueint;
    }
    if (cJSON_IsNumber(flood_item)) {
        flood_threshold = flood_item->valueint;
    }

    if (sensors_update_thresholds(warning_threshold, flood_threshold, true)) {
        ESP_LOGI(TAG, "Remote thresholds updated: warning=%d flood=%d",
                 sensors_get_warning_threshold(),
                 sensors_get_flood_threshold());
    } else {
        ESP_LOGE(TAG, "Failed to apply remote thresholds");
    }

    cJSON_Delete(root);
}

static void mqtt_event_handler(void *handler_args, esp_event_base_t base,
                               int32_t event_id, void *event_data)
{
    (void)handler_args;
    (void)base;

    esp_mqtt_event_handle_t event = (esp_mqtt_event_handle_t)event_data;

    switch ((esp_mqtt_event_id_t)event_id) {
    case MQTT_EVENT_CONNECTED: {
        int msg_id = esp_mqtt_client_subscribe(s_mqtt_client, MQTT_TOPIC_COMMAND, 1);
        s_mqtt_connected = true;
        ESP_LOGI(TAG, "MQTT connected. Subscribed command topic %s (msg_id=%d)",
                 MQTT_TOPIC_COMMAND,
                 msg_id);
        break;
    }

    case MQTT_EVENT_DISCONNECTED:
        ESP_LOGW(TAG, "MQTT disconnected. Client will reconnect automatically.");
        s_mqtt_connected = false;
        break;

    case MQTT_EVENT_DATA:
        if (topic_matches(event->topic, event->topic_len, MQTT_TOPIC_COMMAND)) {
            ESP_LOGI(TAG, "MQTT command received on %s", MQTT_TOPIC_COMMAND);
            handle_threshold_command(event->data, event->data_len);
        }
        break;

    case MQTT_EVENT_ERROR:
        ESP_LOGE(TAG, "MQTT error occurred");
        break;

    default:
        break;
    }
}

void app_mqtt_init(void)
{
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

    esp_event_handler_instance_t inst_wifi;
    esp_event_handler_instance_t inst_ip;
    ESP_ERROR_CHECK(esp_event_handler_instance_register(
        WIFI_EVENT, ESP_EVENT_ANY_ID, &wifi_event_handler, NULL, &inst_wifi));
    ESP_ERROR_CHECK(esp_event_handler_instance_register(
        IP_EVENT, IP_EVENT_STA_GOT_IP, &wifi_event_handler, NULL, &inst_ip));

    wifi_config_t wifi_config = {
        .sta = {
            .threshold.authmode = WIFI_AUTH_WPA2_PSK,
        },
    };
    strncpy((char *)wifi_config.sta.ssid, WIFI_SSID, sizeof(wifi_config.sta.ssid) - 1);
    strncpy((char *)wifi_config.sta.password, WIFI_PASSWORD, sizeof(wifi_config.sta.password) - 1);

    ESP_ERROR_CHECK(esp_wifi_set_mode(WIFI_MODE_STA));
    ESP_ERROR_CHECK(esp_wifi_set_config(WIFI_IF_STA, &wifi_config));
    ESP_ERROR_CHECK(esp_wifi_start());

    ESP_LOGI(TAG, "Waiting for Wi-Fi connection...");
    xEventGroupWaitBits(s_wifi_event_group, WIFI_CONNECTED_BIT, pdFALSE, pdFALSE, portMAX_DELAY);
    ESP_LOGI(TAG, "Wi-Fi connected");

    const esp_mqtt_client_config_t mqtt_cfg = {
        .broker.address.uri = MQTT_BROKER_URI,
    };

    s_mqtt_client = esp_mqtt_client_init(&mqtt_cfg);
    esp_mqtt_client_register_event(s_mqtt_client, ESP_EVENT_ANY_ID, mqtt_event_handler, NULL);
    esp_mqtt_client_start(s_mqtt_client);

    ESP_LOGI(TAG, "MQTT client started -> %s", MQTT_BROKER_URI);
}

// ... (Các phần ở trên giữ nguyên) ...

// CẬP NHẬT HÀM NÀY: Thêm tham số distance
// ... (Các hàm khởi tạo WiFi và MQTT giữ nguyên) ...

// ... (Các phần ở trên giữ nguyên) ...

// CẬP NHẬT HÀM NÀY: Thêm tham số distance
bool mqtt_publish_data(int water_val, bool is_earthquake, float distance)
{
    if (s_mqtt_client == NULL || !s_mqtt_connected) {
        ESP_LOGW(TAG, "MQTT not connected, skip publish");
        return false;
    }

    cJSON *root = cJSON_CreateObject();
    if (root == NULL) {
        return false;
    }

    // Đóng gói dữ liệu vào JSON
    cJSON_AddNumberToObject(root, "water", water_val);
    cJSON_AddBoolToObject(root, "quake", is_earthquake);
    cJSON_AddNumberToObject(root, "distance", distance); // THÊM DÒNG NÀY

    char *json_str = cJSON_PrintUnformatted(root);
    cJSON_Delete(root);

    if (json_str == NULL) {
        return false;
    }

    int msg_id = esp_mqtt_client_publish(
        s_mqtt_client,
        MQTT_TOPIC_SENSOR,
        json_str,
        0,
        1,
        0);

    ESP_LOGI(TAG, "Published: %s (msg_id=%d)", json_str, msg_id);
    free(json_str);

    return (msg_id >= 0);
}   