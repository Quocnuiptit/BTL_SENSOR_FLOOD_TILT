package com.example.iot.service;

import com.example.iot.dto.SensorDataDto;
import com.example.iot.entity.SensorData;
import com.example.iot.entity.SensorThreshold;
import com.example.iot.repository.SensorDataRepository;
import com.example.iot.repository.SensorThresholdRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.eclipse.paho.client.mqttv3.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

@Service
public class MqttSubscriberService {

    private static final Logger logger = LoggerFactory.getLogger(MqttSubscriberService.class);

    @Value("${mqtt.broker.url}")
    private String brokerUrl;
    @Value("${mqtt.topic.sensor}")
    private String sensorTopic;

    @Autowired
    private SensorDataRepository sensorRepository;
    @Autowired
    private SensorThresholdRepository thresholdRepository;
    @Autowired
    private ObjectMapper objectMapper;

    private MqttClient mqttClient;
    private static SensorDataDto latestData = new SensorDataDto();

    public static SensorDataDto getLatestData() {
        return latestData;
    }

    @PostConstruct
    public void init() {
        try {
            mqttClient = new MqttClient(brokerUrl, "SpringServer_" + System.currentTimeMillis());
            MqttConnectOptions options = new MqttConnectOptions();
            options.setAutomaticReconnect(true);
            options.setCleanSession(true);

            mqttClient.setCallback(new MqttCallback() {
                @Override
                public void messageArrived(String topic, MqttMessage message) {
                    processAndSave(new String(message.getPayload()));
                }

                @Override
                public void connectionLost(Throwable cause) {
                }

                @Override
                public void deliveryComplete(IMqttDeliveryToken token) {
                }
            });

            mqttClient.connect(options);
            mqttClient.subscribe(sensorTopic);
            logger.info("✅ Đã kết nối MQTT Broker");
        } catch (MqttException e) {
            logger.error("Lỗi MQTT: {}", e.getMessage());
        }
    }

    private void processAndSave(String payload) {
        try {
            int start = payload.indexOf("{");
            int end = payload.lastIndexOf("}") + 1;
            if (start == -1 || end == 0)
                return;

            JsonNode root = objectMapper.readTree(payload.substring(start, end));
            int water = root.get("water").asInt();
            boolean quake = root.get("quake").asBoolean();
            double distance = root.get("distance").asDouble();

            latestData.setWater(water);
            latestData.setQuake(quake);
            latestData.setDistance(distance);

            boolean isAlert = quake;

            SensorThreshold wt = thresholdRepository.findBySensorType("water").orElse(null);
            if (wt != null && wt.getIsActive() && water > wt.getMaxValue())
                isAlert = true;

            SensorThreshold dt = thresholdRepository.findBySensorType("distance").orElse(null);
            if (distance == -1.0)
                isAlert = true;
            else if (dt != null && dt.getIsActive() && (distance < dt.getMinValue() || distance > dt.getMaxValue()))
                isAlert = true;

            SensorData data = new SensorData();
            data.setWater(water);
            data.setQuake(quake);
            data.setDistance(distance);
            data.setIsAlert(isAlert);

            if (payload.contains("msg_id=")) {
                data.setMsgId(payload.substring(payload.indexOf("msg_id=") + 7, payload.lastIndexOf(")")));
            }
            sensorRepository.save(data);
        } catch (Exception e) {
            logger.error("Lỗi xử lý JSON: {}", e.getMessage());
        }
    }

    // Hàm gọi để bắn dữ liệu xuống ESP32
    public void publishMessage(String topic, String payload) {
        try {
            if (mqttClient != null && mqttClient.isConnected()) {
                MqttMessage message = new MqttMessage(payload.getBytes());
                message.setQos(1);
                mqttClient.publish(topic, message);
                logger.info("📤 Đã gửi cấu hình MQTT: {}", payload);
            }
        } catch (MqttException e) {
            logger.error("Lỗi gửi MQTT: {}", e.getMessage());
        }
    }

    @PreDestroy
    public void cleanup() {
        try {
            if (mqttClient != null)
                mqttClient.disconnect();
        } catch (Exception e) {
        }
    }
}