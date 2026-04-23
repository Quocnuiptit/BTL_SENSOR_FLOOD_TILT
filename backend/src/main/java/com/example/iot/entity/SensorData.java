package com.example.iot.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.OffsetDateTime;

@Entity
@Table(name = "sensor_data", schema = "public")
@Data
public class SensorData {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Integer water;
    private Boolean quake;
    private Double distance;

    @Column(name = "msg_id")
    private String msgId;

    @Column(name = "is_alert")
    private Boolean isAlert;

    @Column(name = "created_at", insertable = false, updatable = false)
    private OffsetDateTime createdAt;
}