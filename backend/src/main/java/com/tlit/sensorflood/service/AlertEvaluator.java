package com.tlit.sensorflood.service;

import com.tlit.sensorflood.model.AlertLevel;
import com.tlit.sensorflood.model.SystemConfig;
import org.springframework.stereotype.Service;

@Service
public class AlertEvaluator {

    public AlertLevel evaluate(int waterLevel, boolean earthquake, SystemConfig config) {
        boolean flood = waterLevel >= config.floodThreshold();
        boolean warningWater = waterLevel >= config.warningThreshold();

        if (earthquake && flood) {
            return AlertLevel.CRITICAL;
        }
        if (earthquake || flood) {
            return AlertLevel.WARNING;
        }
        if (warningWater) {
            return AlertLevel.WATCH;
        }
        return AlertLevel.NORMAL;
    }
}
