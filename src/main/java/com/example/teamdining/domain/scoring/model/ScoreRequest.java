package com.example.teamdining.domain.scoring.model;

import com.example.teamdining.domain.common.model.LocationPoint;
import java.util.List;

public class ScoreRequest {
    private String teamId;
    private List<String> merchantIds;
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

    public List<String> getMerchantIds() {
        return merchantIds;
    }

    public void setMerchantIds(List<String> merchantIds) {
        this.merchantIds = merchantIds;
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