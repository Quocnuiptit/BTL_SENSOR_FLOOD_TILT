package com.tlit.sensorflood.model;

public record SystemConfig(
        String deviceId,
        String brokerUri,
        String sensorTopic,
        String commandTopic,
        int warningThreshold,
        int floodThreshold
) {
}
