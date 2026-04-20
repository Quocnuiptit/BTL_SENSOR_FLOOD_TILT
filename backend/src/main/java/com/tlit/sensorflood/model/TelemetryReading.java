package com.tlit.sensorflood.model;

import java.time.Instant;

public record TelemetryReading(
        String deviceId,
        int waterLevel,
        boolean earthquake,
        boolean flood,
        AlertLevel alertLevel,
        Instant recordedAt,
        String sourceTopic
) {
}
