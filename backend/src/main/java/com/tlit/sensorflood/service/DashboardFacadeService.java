package com.tlit.sensorflood.service;

import com.tlit.sensorflood.model.DashboardSnapshot;
import org.springframework.stereotype.Service;

@Service
public class DashboardFacadeService {

    private final ConfigService configService;
    private final TelemetryService telemetryService;
    private final MqttBridgeService mqttBridgeService;

    public DashboardFacadeService(
            ConfigService configService,
            TelemetryService telemetryService,
            MqttBridgeService mqttBridgeService
    ) {
        this.configService = configService;
        this.telemetryService = telemetryService;
        this.mqttBridgeService = mqttBridgeService;
    }

    public DashboardSnapshot snapshot(int limit) {
        return new DashboardSnapshot(
                configService.current(),
                telemetryService.currentStatus(mqttBridgeService.isConnected()),
                telemetryService.latestReadings(limit),
                telemetryService.latestAlerts(limit)
        );
    }
}
