package com.tlit.sensorflood.service;

import com.tlit.sensorflood.config.AppProperties;
import com.tlit.sensorflood.model.SystemConfig;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class ConfigService {

    private final AtomicReference<SystemConfig> currentConfig;

    public ConfigService(AppProperties properties) {
        SystemConfig defaults = new SystemConfig(
                normalize(properties.getMqtt().getDeviceId(), "esp32-node-01"),
                normalize(properties.getMqtt().getBrokerUri(), "tcp://broker.emqx.io:1883"),
                normalize(properties.getMqtt().getSensorTopic(), "sensor/flood_earthquake"),
                normalize(properties.getMqtt().getCommandTopic(), "sensor/flood_earthquake/commands"),
                sanitizeWarningThreshold(properties.getAlert().getWarningThreshold()),
                sanitizeFloodThreshold(properties.getAlert().getFloodThreshold(),
                        properties.getAlert().getWarningThreshold()));
        this.currentConfig = new AtomicReference<>(defaults);
    }

    public SystemConfig current() {
        return currentConfig.get();
    }

    public SystemConfig update(SystemConfig requested) {
        SystemConfig previous = current();
        int warningThreshold = sanitizeWarningThreshold(requested.warningThreshold());
        int floodThreshold = sanitizeFloodThreshold(requested.floodThreshold(), warningThreshold);

        SystemConfig normalized = new SystemConfig(
                normalize(requested.deviceId(), previous.deviceId()),
                normalize(requested.brokerUri(), previous.brokerUri()),
                normalize(requested.sensorTopic(), previous.sensorTopic()),
                normalize(requested.commandTopic(), previous.commandTopic()),
                warningThreshold,
                floodThreshold);
        currentConfig.set(normalized);
        return normalized;
    }

    public boolean requiresReconnect(SystemConfig previous, SystemConfig current) {
        return !Objects.equals(previous.brokerUri(), current.brokerUri());
    }

    public boolean requiresResubscribe(SystemConfig previous, SystemConfig current) {
        return !Objects.equals(previous.sensorTopic(), current.sensorTopic());
    }

    private static String normalize(String value, String fallback) {
        return StringUtils.hasText(value) ? value.trim() : fallback;
    }

    private static int sanitizeWarningThreshold(int value) {
        return Math.max(0, value);
    }

    private static int sanitizeFloodThreshold(int value, int warningThreshold) {
        return Math.max(warningThreshold + 1, value);
    }
}
