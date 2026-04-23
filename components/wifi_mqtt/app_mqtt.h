#ifndef APP_MQTT_H
#define APP_MQTT_H

#include <stdbool.h>

#ifdef __cplusplus
extern "C" {
#endif

#define WIFI_SSID            CONFIG_WIFI_SSID
#define WIFI_PASSWORD        CONFIG_WIFI_PASSWORD
#define MQTT_BROKER_URI      CONFIG_MQTT_BROKER_URI
// CHỈ GIỮ LẠI TOPIC GỬI DỮ LIỆU
#define MQTT_TOPIC_SENSOR    "sensor/flood_earthquake" 

void app_mqtt_init(void);
bool mqtt_publish_data(int water_val, bool is_earthquake, float distance);

#ifdef __cplusplus
}
#endif

#endif