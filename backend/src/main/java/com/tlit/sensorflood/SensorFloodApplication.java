package com.tlit.sensorflood;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SensorFloodApplication {

    public static void main(String[] args) {
        SpringApplication.run(SensorFloodApplication.class, args);
    }
}
