idf_component_register(
    SRCS "main.c"
    INCLUDE_DIRS "."
    REQUIRES sensors wifi_mqtt buzzer HC-SR04 DHT11
)
