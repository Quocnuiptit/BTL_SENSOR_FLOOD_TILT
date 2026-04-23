package com.example.iot.controller;

import com.example.iot.dto.SensorDataDto;
import com.example.iot.entity.SensorData;
import com.example.iot.repository.SensorDataRepository;
import com.example.iot.service.MqttSubscriberService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class SensorController {

    @Autowired
    private SensorDataRepository repository;

    // API lấy dữ liệu Real-time (đã có)
    @GetMapping("/sensors")
    public SensorDataDto getSensorData() {
        return MqttSubscriberService.getLatestData();
    }

    // API MỚI: Lấy 50 dòng lịch sử mới nhất
    @GetMapping("/sensors/history")
    public List<SensorData> getSensorHistory() {
        return repository.findTop50ByOrderByIdDesc();
    }
}