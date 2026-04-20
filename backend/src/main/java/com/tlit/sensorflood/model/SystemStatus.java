package com.tlit.sensorflood.model;

import java.time.Instant;

public record SystemStatus(
        TelemetryReading latestReading,
        AlertLevel overallLevel,
        long totalReadings,
        long totalAlerts,
        int activeAlerts,
        boolean mqttConnected,
        Instant lastUpdated
) {
}
