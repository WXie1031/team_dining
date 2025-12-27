package com.example.teamdining.domain.team.model;

import com.example.teamdining.domain.user.model.TasteVector;

/**
 * 入队请求。
 */
public class InviteRequest {
    
    private String inviteeId;
    
    /**
     * 用户当前地理位置（入队时获取）
     */
    private Double currentLat;
    private Double currentLng;
    
    /**
     * 用户口味向量（可选，如果不提供则从爬虫获取）
     */
    private TasteVector tasteVector;
    
    public String getInviteeId() {
        return inviteeId;
    }
    
    public void setInviteeId(String inviteeId) {
        this.inviteeId = inviteeId;
    }
    
    public Double getCurrentLat() {
        return currentLat;
    }
    
    public void setCurrentLat(Double currentLat) {
        this.currentLat = currentLat;
    }
    
    public Double getCurrentLng() {
        return currentLng;
    }
    
    public void setCurrentLng(Double currentLng) {
        this.currentLng = currentLng;
    }
    
    public TasteVector getTasteVector() {
        return tasteVector;
    }
    
    public void setTasteVector(TasteVector tasteVector) {
        this.tasteVector = tasteVector;
    }
}

