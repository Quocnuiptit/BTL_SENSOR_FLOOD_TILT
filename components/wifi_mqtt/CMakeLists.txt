idf_component_register(
    SRCS "app_mqtt.c"
    INCLUDE_DIRS "."
    REQUIRES mqtt esp_wifi esp_event esp_netif nvs_flash json sensors
)
