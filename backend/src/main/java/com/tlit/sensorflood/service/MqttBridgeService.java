package com.tlit.sensorflood.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tlit.sensorflood.config.AppProperties;
import com.tlit.sensorflood.model.SystemConfig;
import com.tlit.sensorflood.model.TelemetryPayload;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttAsyncClient;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class MqttBridgeService {

    private static final Logger log = LoggerFactory.getLogger(MqttBridgeService.class);

    private final AppProperties properties;
    private final ConfigService configService;
    private final TelemetryService telemetryService;
    private final ObjectMapper objectMapper;

    private volatile MqttAsyncClient client;
    private volatile boolean connected;

    public MqttBridgeService(
            AppProperties properties,
            ConfigService configService,
            TelemetryService telemetryService,
            ObjectMapper objectMapper
    ) {
        this.properties = properties;
        this.configService = configService;
        this.telemetryService = telemetryService;
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void start() {
        try {
            connectCurrentBroker();
        } catch (Exception ex) {
            connected = false;
            log.warn("MQTT bridge did not start: {}", ex.getMessage());
        }
    }

    public boolean isConnected() {
        MqttAsyncClient current = this.client;
        return connected && current != null && current.isConnected();
    }

    public synchronized void syncWith(SystemConfig previous, SystemConfig current) {
        if (configService.requiresReconnect(previous, current)) {
            reconnect();
            return;
        }

        if (configService.requiresResubscribe(previous, current) && isConnected()) {
            try {
                client.unsubscribe(previous.sensorTopic()).waitForCompletion();
            } catch (Exception ex) {
                log.warn("Failed to unsubscribe previous topic {}: {}", previous.sensorTopic(), ex.getMessage());
            }
            subscribe(current.sensorTopic());
        }
    }

    public synchronized boolean publishConfig(SystemConfig config) {
        if (!isConnected()) {
            return false;
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("type", "config_update");
        payload.put("deviceId", config.deviceId());
        payload.put("warningThreshold", config.warningThreshold());
        payload.put("floodThreshold", config.floodThreshold());
        payload.put("updatedAt", Instant.now().toString());

        try {
            byte[] body = objectMapper.writeValueAsBytes(payload);
            MqttMessage mqttMessage = new MqttMessage(body);
            mqttMessage.setQos(1);
            client.publish(config.commandTopic(), mqttMessage).waitForCompletion();
            return true;
        } catch (Exception ex) {
            log.warn("Failed to publish MQTT config: {}", ex.getMessage());
            return false;
        }
    }

    public synchronized void reconnect() {
        closeQuietly();
        try {
            connectCurrentBroker();
        } catch (Exception ex) {
            connected = false;
            log.warn("MQTT reconnect failed: {}", ex.getMessage());
        }
    }

    private void connectCurrentBroker() throws MqttException {
        SystemConfig config = configService.current();
        if (!StringUtils.hasText(config.brokerUri())) {
            connected = false;
            return;
        }

        String clientId = properties.getMqtt().getClientIdPrefix() + "-" + UUID.randomUUID().toString().substring(0, 8);
        MqttAsyncClient mqttClient = new MqttAsyncClient(config.brokerUri(), clientId);
        mqttClient.setCallback(new TelemetryCallback());

        MqttConnectOptions options = new MqttConnectOptions();
        options.setAutomaticReconnect(true);
        options.setCleanSession(true);
        options.setConnectionTimeout(5);

        mqttClient.connect(options).waitForCompletion();
        this.client = mqttClient;
        this.connected = mqttClient.isConnected();
        subscribe(config.sensorTopic());
        log.info("MQTT connected to {} and subscribed to {}", config.brokerUri(), config.sensorTopic());
    }

    private void subscribe(String topic) {
        if (!StringUtils.hasText(topic) || client == null) {
            return;
        }

        try {
            client.subscribe(topic, 1).waitForCompletion();
        } catch (MqttException ex) {
            log.warn("Failed to subscribe {}: {}", topic, ex.getMessage());
        }
    }

    private void closeQuietly() {
        MqttAsyncClient current = this.client;
        this.client = null;
        this.connected = false;

        if (current == null) {
            return;
        }

        try {
            if (current.isConnected()) {
                current.disconnect().waitForCompletion();
            }
        } catch (Exception ex) {
            log.debug("MQTT disconnect warning: {}", ex.getMessage());
        }

        try {
            current.close();
        } catch (Exception ex) {
            log.debug("MQTT close warning: {}", ex.getMessage());
        }
    }

    @PreDestroy
    public void shutdown() {
        closeQuietly();
    }

    private final class TelemetryCallback implements MqttCallbackExtended {

        @Override
        public void connectComplete(boolean reconnect, String serverURI) {
            connected = true;
            subscribe(configService.current().sensorTopic());
            log.info("MQTT connect complete. reconnect={}, server={}", reconnect, serverURI);
        }

        @Override
        public void connectionLost(Throwable cause) {
            connected = false;
            log.warn("MQTT connection lost: {}", cause == null ? "unknown" : cause.getMessage());
        }

        @Override
        public void messageArrived(String topic, MqttMessage message) {
            String rawPayload = new String(message.getPayload(), StandardCharsets.UTF_8);
            try {
                TelemetryPayload payload = objectMapper.readValue(rawPayload, TelemetryPayload.class);
                telemetryService.ingest(payload, topic);
            } catch (JsonProcessingException ex) {
                log.warn("Discarded invalid telemetry payload on {}: {}", topic, rawPayload);
            }
        }

        @Override
        public void deliveryComplete(IMqttDeliveryToken token) {
        }
    }
}
