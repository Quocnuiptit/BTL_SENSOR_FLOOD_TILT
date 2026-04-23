package com.example.iot.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class SensorDataDto {

    @JsonProperty("water")
    private int water;

    @JsonProperty("quake")
    private boolean quake;

    @JsonProperty("distance")
    private double distance;

    // BẮT BUỘC PHẢI CÓ CONSTRUCTOR RỖNG NÀY
    public SensorDataDto() {
    }

    // ==== BẮT BUỘC PHẢI CÓ ĐỦ 6 HÀM GET/SET BÊN DƯỚI ====

    public int getWater() {
        return water;
    }

    public void setWater(int water) {
        this.water = water;
    }

    public boolean isQuake() {
        return quake;
    }

    public void setQuake(boolean quake) {
        this.quake = quake;
    }

    public double getDistance() {
        return distance;
    }

    public void setDistance(double distance) {
        this.distance = distance;
    }
}