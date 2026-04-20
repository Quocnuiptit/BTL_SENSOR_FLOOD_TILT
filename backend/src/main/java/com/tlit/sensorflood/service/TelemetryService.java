package com.tlit.sensorflood.service;

import com.tlit.sensorflood.config.AppProperties;
import com.tlit.sensorflood.model.AlertLevel;
import com.tlit.sensorflood.model.SystemConfig;
import com.tlit.sensorflood.model.SystemStatus;
import com.tlit.sensorflood.model.TelemetryPayload;
import com.tlit.sensorflood.model.TelemetryReading;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class TelemetryService {

    private final Deque<TelemetryReading> readings = new ArrayDeque<>();
    private final Deque<TelemetryReading> alerts = new ArrayDeque<>();
    private final AtomicLong totalReadings = new AtomicLong();
    private final AtomicLong totalAlerts = new AtomicLong();
    private final AppProperties properties;
    private final ConfigService configService;
    private final AlertEvaluator alertEvaluator;

    private volatile TelemetryReading latestReading;

    public TelemetryService(AppProperties properties, ConfigService configService, AlertEvaluator alertEvaluator) {
        this.properties = properties;
        this.configService = configService;
        this.alertEvaluator = alertEvaluator;
    }

    public TelemetryReading ingest(TelemetryPayload payload, String sourceTopic) {
        SystemConfig config = configService.current();
        int waterLevel = payload.waterLevel() == null ? 0 : payload.waterLevel();
        boolean earthquake = Boolean.TRUE.equals(payload.earthquake());
        boolean flood = waterLevel >= config.floodThreshold();
        AlertLevel alertLevel = alertEvaluator.evaluate(waterLevel, earthquake, config);
        Instant recordedAt = payload.recordedAt() == null ? Instant.now() : payload.recordedAt();
        String deviceId = StringUtils.hasText(payload.deviceId()) ? payload.deviceId().trim() : config.deviceId();

        TelemetryReading reading = new TelemetryReading(
                deviceId,
                waterLevel,
                earthquake,
                flood,
                alertLevel,
                recordedAt,
                sourceTopic
        );

        synchronized (this) {
            readings.addFirst(reading);
            trimToSize(readings, properties.getHistory().getMaxReadings());

            if (alertLevel != AlertLevel.NORMAL) {
                alerts.addFirst(reading);
                trimToSize(alerts, properties.getHistory().getMaxAlerts());
                totalAlerts.incrementAndGet();
            }
        }

        latestReading = reading;
        totalReadings.incrementAndGet();
        return reading;
    }

    public synchronized List<TelemetryReading> latestReadings(int limit) {
        List<TelemetryReading> snapshot = new ArrayList<>();
        int count = 0;
        for (TelemetryReading reading : readings) {
            if (count >= limit) {
                break;
            }
            snapshot.add(reading);
            count++;
        }
        return snapshot;
    }

    public synchronized List<TelemetryReading> latestAlerts(int limit) {
        List<TelemetryReading> snapshot = new ArrayList<>();
        int count = 0;
        for (TelemetryReading alert : alerts) {
            if (count >= limit) {
                break;
            }
            snapshot.add(alert);
            count++;
        }
        return snapshot;
    }

    public SystemStatus currentStatus(boolean mqttConnected) {
        TelemetryReading current = latestReading;
        AlertLevel overallLevel = current == null ? AlertLevel.NORMAL : current.alertLevel();
        Instant lastUpdated = current == null ? null : current.recordedAt();

        return new SystemStatus(
                current,
                overallLevel,
                totalReadings.get(),
                totalAlerts.get(),
                overallLevel == AlertLevel.NORMAL ? 0 : 1,
                mqttConnected,
                lastUpdated
        );
    }

    private static void trimToSize(Deque<TelemetryReading> deque, int maxSize) {
        while (deque.size() > maxSize) {
            deque.removeLast();
        }
    }
}
