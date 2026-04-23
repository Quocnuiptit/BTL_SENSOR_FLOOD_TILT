package com.example.iot.repository;

import com.example.iot.entity.SensorData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface SensorDataRepository extends JpaRepository<SensorData, Long> {
    // Hàm mới: Lấy 50 bản ghi mới nhất, sắp xếp theo ID giảm dần
    List<SensorData> findTop50ByOrderByIdDesc();
}