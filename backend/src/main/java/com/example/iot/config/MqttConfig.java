// package com.example.iot.config;

// import com.example.iot.entity.SensorData;
// import com.example.iot.entity.SensorThreshold;
// import com.example.iot.repository.SensorDataRepository;
// import com.example.iot.repository.SensorThresholdRepository;
// import com.fasterxml.jackson.databind.JsonNode;
// import com.fasterxml.jackson.databind.ObjectMapper;
// import org.eclipse.paho.client.mqttv3.*;
// import org.springframework.beans.factory.annotation.Autowired;
// import org.springframework.beans.factory.annotation.Value;
// import org.springframework.context.annotation.Configuration;

// import jakarta.annotation.PostConstruct;
// import jakarta.annotation.PreDestroy;

// @Configuration
// public class MqttConfig {

// @Autowired
// private SensorDataRepository sensorRepository;

// @Autowired
// private SensorThresholdRepository thresholdRepository;

// @Value("${mqtt.broker.url}")
// private String brokerUrl;

// @Value("${mqtt.topic.sensor}")
// private String topic;

// private MqttClient client; // Biến instance để tránh rò rỉ bộ nhớ

// @PostConstruct
// public void init() {
// try {
// client = new MqttClient(brokerUrl, MqttClient.generateClientId());
// MqttConnectOptions options = new MqttConnectOptions();
// options.setAutomaticReconnect(true);

// client.setCallback(new MqttCallback() {
// @Override
// public void connectionLost(Throwable cause) {
// System.out.println("Mất kết nối MQTT!");
// }

// @Override
// public void messageArrived(String topic, MqttMessage message) throws
// Exception {
// String payload = new String(message.getPayload());
// processAndSave(payload);
// }

// @Override
// public void deliveryComplete(IMqttDeliveryToken token) {
// }
// });

// client.connect(options);
// client.subscribe(topic);
// } catch (MqttException e) {
// e.printStackTrace();
// }
// }

// private void processAndSave(String payload) {
// try {
// ObjectMapper mapper = new ObjectMapper();
// int start = payload.indexOf("{");
// int end = payload.lastIndexOf("}") + 1;
// JsonNode root = mapper.readTree(payload.substring(start, end));

// int water = root.get("water").asInt();
// boolean quake = root.get("quake").asBoolean();
// double distance = root.get("distance").asDouble();

// boolean isAlert = false;

// // Kiểm tra ngưỡng Nước
// SensorThreshold wt =
// thresholdRepository.findBySensorType("water").orElse(null);
// if (wt != null && wt.getIsActive()) {
// if (water > wt.getMaxValue() || water < wt.getMinValue())
// isAlert = true;
// }

// // Kiểm tra ngưỡng Khoảng cách
// SensorThreshold dt =
// thresholdRepository.findBySensorType("distance").orElse(null);
// if (distance == -1) {
// isAlert = true;
// } else if (dt != null && dt.getIsActive()) {
// if (distance > dt.getMaxValue() || distance < dt.getMinValue())
// isAlert = true;
// }

// if (quake)
// isAlert = true;

// // Lưu dữ liệu
// SensorData data = new SensorData();
// data.setWater(water);
// data.setQuake(quake);
// data.setDistance(distance);
// data.setIsAlert(isAlert);

// if (payload.contains("msg_id=")) {
// data.setMsgId(payload.substring(payload.indexOf("msg_id=") + 7,
// payload.lastIndexOf(")")));
// }

// sensorRepository.save(data);
// } catch (Exception e) {
// System.err.println("Lỗi xử lý bản tin: " + e.getMessage());
// }
// }

// @PreDestroy
// public void cleanup() {
// try {
// if (client != null && client.isConnected()) {
// client.disconnect();
// client.close(); // Sửa lỗi Resource leak
// }
// } catch (MqttException e) {
// e.printStackTrace();
// }
// }
// }