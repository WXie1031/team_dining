package com.example.teamdining.domain.scoring.model;

import com.example.teamdining.domain.common.model.LocationPoint;
import java.util.List;

public class FilterRequest {
    private String teamId;
    private Double maxBudget;
    private Double maxDistanceKm;
    private List<String> avoidMerchants;
    private List<String> avoidCuisines;
    private Boolean needPrivateRoom;
    /**
     * 用餐时间段，格式示例：2025-12-24T19:00/2025-12-24T21:00
     */
    private String timeSlot;
    /**
     * 上车点/集合点坐标，优先用于距离计算；为空时可回退到用户 homeLat/homeLng
     */
    private LocationPoint originLocation;

    public String getTeamId() {
        return teamId;
    }

    public void setTeamId(String teamId) {
        this.teamId = teamId;
    }

    public Double getMaxBudget() {
        return maxBudget;
    }

    public void setMaxBudget(Double maxBudget) {
        this.maxBudget = maxBudget;
    }

    public Double getMaxDistanceKm() {
        return maxDistanceKm;
    }

    public void setMaxDistanceKm(Double maxDistanceKm) {
        this.maxDistanceKm = maxDistanceKm;
    }

    public List<String> getAvoidMerchants() {
        return avoidMerchants;
    }

    public void setAvoidMerchants(List<String> avoidMerchants) {
        this.avoidMerchants = avoidMerchants;
    }

    public List<String> getAvoidCuisines() {
        return avoidCuisines;
    }

    public void setAvoidCuisines(List<String> avoidCuisines) {
        this.avoidCuisines = avoidCuisines;
    }

    public Boolean getNeedPrivateRoom() {
        return needPrivateRoom;
    }

    public void setNeedPrivateRoom(Boolean needPrivateRoom) {
        this.needPrivateRoom = needPrivateRoom;
    }

    public String getTimeSlot() {
        return timeSlot;
    }

    public void setTimeSlot(String timeSlot) {
        this.timeSlot = timeSlot;
    }

    public LocationPoint getOriginLocation() {
        return originLocation;
    }

    public void setOriginLocation(LocationPoint originLocation) {
        this.originLocation = originLocation;
    }
}