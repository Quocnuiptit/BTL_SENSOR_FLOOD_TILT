package com.example.iot.controller;

import com.example.iot.dto.SensorDataDto;
import com.example.iot.service.MqttSubscriberService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class SensorController {
    @GetMapping("/sensors")
    public SensorDataDto getSensorData() {
        return MqttSubscriberService.getLatestData();
    }
}