package com.example.iot.repository;

import com.example.iot.entity.SensorThreshold;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface SensorThresholdRepository extends JpaRepository<SensorThreshold, Long> {
    Optional<SensorThreshold> findBySensorType(String sensorType);
}