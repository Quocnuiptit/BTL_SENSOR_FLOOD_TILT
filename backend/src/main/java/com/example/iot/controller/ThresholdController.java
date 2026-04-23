package com.example.iot.controller;

import com.example.iot.entity.SensorThreshold;
import com.example.iot.repository.SensorThresholdRepository;
import com.example.iot.service.MqttSubscriberService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/thresholds")
@CrossOrigin(origins = "*")
public class ThresholdController {

    @Autowired
    private SensorThresholdRepository repository;
    @Autowired
    private ObjectMapper mapper;
    @Autowired
    private MqttSubscriberService mqttService;

    // HÀM MỚI: API lấy ngưỡng hiện tại để hiển thị "VD: ..." trên Web
    @GetMapping
    public Map<String, Object> getCurrentThresholds() {
        SensorThreshold water = repository.findBySensorType("water").orElse(new SensorThreshold());
        SensorThreshold dist = repository.findBySensorType("distance").orElse(new SensorThreshold());

        return Map.of(
                "waterMax", water.getMaxValue() != null ? water.getMaxValue() : 0,
                "distMin", dist.getMinValue() != null ? dist.getMinValue() : 0,
                "distMax", dist.getMaxValue() != null ? dist.getMaxValue() : 0);
    }

    @PutMapping("/{type}")
    public SensorThreshold update(@PathVariable String type, @RequestBody SensorThreshold dto) {
        SensorThreshold existing = repository.findBySensorType(type).orElse(new SensorThreshold());

        existing.setSensorType(type);
        existing.setMaxValue(dto.getMaxValue());

        if (dto.getMinValue() != null) {
            existing.setMinValue(dto.getMinValue());
        } else if (existing.getMinValue() == null) {
            existing.setMinValue(0.0);
        }

        existing.setIsActive(true);
        existing.setUpdatedAt(OffsetDateTime.now());

        SensorThreshold saved = repository.save(existing);
        publishToEsp();
        return saved;
    }

    private void publishToEsp() {
        try {
            SensorThreshold water = repository.findBySensorType("water").orElse(null);
            SensorThreshold dist = repository.findBySensorType("distance").orElse(null);

            if (water == null || dist == null)
                return;

            var config = Map.of(
                    "waterMax", water.getMaxValue(),
                    "distMin", dist.getMinValue(),
                    "distMax", dist.getMaxValue());

            String json = mapper.writeValueAsString(config);
            mqttService.publishMessage("ptit/iot/config", json);

        } catch (Exception e) {
            System.err.println("❌ Lỗi khi đóng gói JSON MQTT: " + e.getMessage());
        }
    }
}