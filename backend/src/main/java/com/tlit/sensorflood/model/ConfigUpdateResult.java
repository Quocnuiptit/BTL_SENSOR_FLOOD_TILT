package com.tlit.sensorflood.model;

public record ConfigUpdateResult(
        SystemConfig config,
        boolean mqttPublished,
        boolean mqttConnected,
        String message
) {
}
