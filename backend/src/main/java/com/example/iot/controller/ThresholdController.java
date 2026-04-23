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

    @PutMapping("/{type}")
    public SensorThreshold update(@PathVariable String type, @RequestBody SensorThreshold dto) {
        // Nếu tìm thấy thì lấy ra, nếu CHƯA CÓ thì tự động tạo mới (Tránh lỗi 500)
        SensorThreshold existing = repository.findBySensorType(type).orElse(new SensorThreshold());

        existing.setSensorType(type); // Đảm bảo gán đúng loại (water hoặc distance)
        existing.setMaxValue(dto.getMaxValue());

        // Nếu Frontend có gửi minValue (như distance) thì cập nhật, không thì giữ
        // nguyên/mặc định 0
        if (dto.getMinValue() != null) {
            existing.setMinValue(dto.getMinValue());
        } else if (existing.getMinValue() == null) {
            existing.setMinValue(0.0);
        }

        existing.setIsActive(true);
        existing.setUpdatedAt(OffsetDateTime.now());

        SensorThreshold saved = repository.save(existing);

        // Cố gắng đồng bộ xuống ESP32
        publishToEsp();

        return saved;
    }

    private void publishToEsp() {
        try {
            // Lấy an toàn cả 2 ngưỡng, nếu chưa có thì gán giá trị mặc định để tránh lỗi
            // 500
            SensorThreshold water = repository.findBySensorType("water").orElse(null);
            SensorThreshold dist = repository.findBySensorType("distance").orElse(null);

            // Nếu DB bị thiếu 1 trong 2, không đồng bộ để tránh gửi dữ liệu sai xuống ESP32
            if (water == null || dist == null) {
                System.out.println("⚠️ Cảnh báo: Thiếu dữ liệu water hoặc distance trong DB, tạm dừng đồng bộ MQTT.");
                return;
            }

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