package com.tlit.sensorflood.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "sensor-flood")
public class AppProperties {

    private final Mqtt mqtt = new Mqtt();
    private final Alert alert = new Alert();
    private final History history = new History();

    public Mqtt getMqtt() {
        return mqtt;
    }

    public Alert getAlert() {
        return alert;
    }

    public History getHistory() {
        return history;
    }

    public static class Mqtt {
        private String brokerUri = "tcp://broker.emqx.io:1883";
        private String sensorTopic = "sensor/flood_earthquake";
        private String commandTopic = "sensor/flood_earthquake/commands";
        private String clientIdPrefix = "sensor-flood-server";
        private String deviceId = "esp32-node-01";

        public String getBrokerUri() {
            return brokerUri;
        }

        public void setBrokerUri(String brokerUri) {
            this.brokerUri = brokerUri;
        }

        public String getSensorTopic() {
            return sensorTopic;
        }

        public void setSensorTopic(String sensorTopic) {
            this.sensorTopic = sensorTopic;
        }

        public String getCommandTopic() {
            return commandTopic;
        }

        public void setCommandTopic(String commandTopic) {
            this.commandTopic = commandTopic;
        }

        public String getClientIdPrefix() {
            return clientIdPrefix;
        }

        public void setClientIdPrefix(String clientIdPrefix) {
            this.clientIdPrefix = clientIdPrefix;
        }

        public String getDeviceId() {
            return deviceId;
        }

        public void setDeviceId(String deviceId) {
            this.deviceId = deviceId;
        }
    }

    public static class Alert {
        private int warningThreshold = 2000;
        private int floodThreshold = 2500;

        public int getWarningThreshold() {
            return warningThreshold;
        }

        public void setWarningThreshold(int warningThreshold) {
            this.warningThreshold = warningThreshold;
        }

        public int getFloodThreshold() {
            return floodThreshold;
        }

        public void setFloodThreshold(int floodThreshold) {
            this.floodThreshold = floodThreshold;
        }
    }

    public static class History {
        private int maxReadings = 120;
        private int maxAlerts = 40;

        public int getMaxReadings() {
            return maxReadings;
        }

        public void setMaxReadings(int maxReadings) {
            this.maxReadings = maxReadings;
        }

        public int getMaxAlerts() {
            return maxAlerts;
        }

        public void setMaxAlerts(int maxAlerts) {
            this.maxAlerts = maxAlerts;
        }
    }
}
