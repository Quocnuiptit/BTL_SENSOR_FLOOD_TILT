package com.tlit.sensorflood.model;

import java.util.List;

public record DashboardSnapshot(
        SystemConfig config,
        SystemStatus status,
        List<TelemetryReading> readings,
        List<TelemetryReading> alerts
) {
}
