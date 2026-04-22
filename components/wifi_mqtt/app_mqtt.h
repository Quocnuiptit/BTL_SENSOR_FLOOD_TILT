#ifndef APP_MQTT_H
#define APP_MQTT_H

#include <stdbool.h>

#ifdef __cplusplus
extern "C" {
#endif

#define WIFI_SSID            CONFIG_WIFI_SSID
#define WIFI_PASSWORD        CONFIG_WIFI_PASSWORD
#define MQTT_BROKER_URI      CONFIG_MQTT_BROKER_URI
#define MQTT_TOPIC_SENSOR    CONFIG_MQTT_TOPIC_SENSOR
#define MQTT_TOPIC_COMMAND   CONFIG_MQTT_TOPIC_COMMAND

void app_mqtt_init(void);

// CẬP NHẬT: Thêm tham số float distance
bool mqtt_publish_data(int water_val, bool is_earthquake, float distance);

#ifdef __cplusplus
}
#endif

#endif