package com.example.teamdining.domain.team.model;

import com.example.teamdining.domain.user.model.TasteVector;

/**
 * 通过邀请链接加入团队的请求。
 */
public class JoinInvitationRequest {
    
    private String userId;
    
    /**
     * 用户当前地理位置（可选）
     */
    private Double currentLat;
    private Double currentLng;
    
    /**
     * 用户口味向量（可选）
     */
    private TasteVector tasteVector;
    
    public String getUserId() {
        return userId;
    }
    
    public void setUserId(String userId) {
        this.userId = userId;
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

