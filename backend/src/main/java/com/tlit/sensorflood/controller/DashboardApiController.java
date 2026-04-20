package com.tlit.sensorflood.controller;

import com.tlit.sensorflood.model.ConfigUpdateResult;
import com.tlit.sensorflood.model.DashboardSnapshot;
import com.tlit.sensorflood.model.SystemConfig;
import com.tlit.sensorflood.model.TelemetryPayload;
import com.tlit.sensorflood.model.TelemetryReading;
import com.tlit.sensorflood.service.ConfigService;
import com.tlit.sensorflood.service.DashboardFacadeService;
import com.tlit.sensorflood.service.MqttBridgeService;
import com.tlit.sensorflood.service.TelemetryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class DashboardApiController {

    private final DashboardFacadeService dashboardFacadeService;
    private final ConfigService configService;
    private final TelemetryService telemetryService;
    private final MqttBridgeService mqttBridgeService;

    public DashboardApiController(
            DashboardFacadeService dashboardFacadeService,
            ConfigService configService,
            TelemetryService telemetryService,
            MqttBridgeService mqttBridgeService
    ) {
        this.dashboardFacadeService = dashboardFacadeService;
        this.configService = configService;
        this.telemetryService = telemetryService;
        this.mqttBridgeService = mqttBridgeService;
    }

    @GetMapping("/dashboard")
    public DashboardSnapshot dashboard(@RequestParam(defaultValue = "20") int limit) {
        return dashboardFacadeService.snapshot(Math.max(1, Math.min(limit, 100)));
    }

    @GetMapping("/config")
    public SystemConfig config() {
        return configService.current();
    }

    @PutMapping("/config")
    public ConfigUpdateResult updateConfig(@RequestBody SystemConfig requested) {
        SystemConfig previous = configService.current();
        SystemConfig updated = configService.update(requested);

        mqttBridgeService.syncWith(previous, updated);
        boolean published = mqttBridgeService.publishConfig(updated);

        return new ConfigUpdateResult(
                updated,
                published,
                mqttBridgeService.isConnected(),
                published
                        ? "Runtime config updated and MQTT command published."
                        : "Runtime config updated, but MQTT command was not published."
        );
    }

    @GetMapping("/readings")
    public List<TelemetryReading> readings(@RequestParam(defaultValue = "50") int limit) {
        return telemetryService.latestReadings(Math.max(1, Math.min(limit, 100)));
    }

    @GetMapping("/alerts")
    public List<TelemetryReading> alerts(@RequestParam(defaultValue = "20") int limit) {
        return telemetryService.latestAlerts(Math.max(1, Math.min(limit, 100)));
    }

    @PostMapping("/ingest/manual")
    public TelemetryReading ingestManual(@RequestBody TelemetryPayload payload) {
        return telemetryService.ingest(payload, "manual");
    }
}
