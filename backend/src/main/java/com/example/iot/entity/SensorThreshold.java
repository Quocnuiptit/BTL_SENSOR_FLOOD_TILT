package com.example.iot.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "sensor_thresholds", schema = "public")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SensorThreshold {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sensor_type", nullable = false, unique = true)
    private String sensorType;

    @Column(name = "min_value")
    private Double minValue;

    @Column(name = "max_value")
    private Double maxValue;

    @Column(name = "is_active")
    private Boolean isActive;

    @Column(name = "updated_at")
    private OffsetDateTime updatedAt;
}