package com.tlit.sensorflood.model;

import com.fasterxml.jackson.annotation.JsonAlias;

import java.time.Instant;

public record TelemetryPayload(
        @JsonAlias({"deviceId", "device_id"}) String deviceId,
        @JsonAlias({"water", "waterLevel", "water_level"}) Integer waterLevel,
        @JsonAlias({"quake", "earthquake"}) Boolean earthquake,
        @JsonAlias({"recordedAt", "createdAt", "timestamp"}) Instant recordedAt
) {
}
