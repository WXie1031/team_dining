package com.example.teamdining.domain.user.model;

import java.util.List;

public class UserFeature {
    private String userId;
    private List<String> cuisinePrefs;
    /**
     * 口味向量（多维向量：甜度、辣度、咸度）
     * 替代原来的单一tasteProfile字段
     */
    private TasteVector tasteVector;
    private double avgSpend;
    private String location; // city/geo hash placeholder
    /**
     * 当前地理位置（入队时获取）
     */
    private Double currentLat; // 当前纬度
    private Double currentLng; // 当前经度
    /**
     * 常驻位置（可选）
     */
    private Double homeLat; // 常驻纬度
    private Double homeLng; // 常驻经度
    private List<VisitRecord> recentVisits;

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public List<String> getCuisinePrefs() {
        return cuisinePrefs;
    }

    public void setCuisinePrefs(List<String> cuisinePrefs) {
        this.cuisinePrefs = cuisinePrefs;
    }

    /**
     * @deprecated 使用 tasteVector 替代
     */
    @Deprecated
    public String getTasteProfile() {
        // 兼容旧代码，从tasteVector转换
        if (tasteVector != null) {
            if (tasteVector.getSpiciness() > 0.7) return "spicy";
            if (tasteVector.getSweetness() > 0.7) return "sweet";
            if (tasteVector.getSaltiness() > 0.7) return "salty";
            return "mild";
        }
        return null;
    }

    /**
     * @deprecated 使用 tasteVector 替代
     */
    @Deprecated
    public void setTasteProfile(String tasteProfile) {
        // 兼容旧代码，转换为tasteVector
        if (tasteVector == null) {
            tasteVector = new TasteVector();
        }
        if ("spicy".equals(tasteProfile)) {
            tasteVector.setSpiciness(0.8);
        } else if ("sweet".equals(tasteProfile)) {
            tasteVector.setSweetness(0.8);
        } else if ("salty".equals(tasteProfile)) {
            tasteVector.setSaltiness(0.8);
        } else {
            tasteVector = new TasteVector(0.5, 0.5, 0.5); // mild
        }
    }
    
    public TasteVector getTasteVector() {
        return tasteVector;
    }
    
    public void setTasteVector(TasteVector tasteVector) {
        this.tasteVector = tasteVector;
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

    public double getAvgSpend() {
        return avgSpend;
    }

    public void setAvgSpend(double avgSpend) {
        this.avgSpend = avgSpend;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public Double getHomeLat() {
        return homeLat;
    }

    public void setHomeLat(Double homeLat) {
        this.homeLat = homeLat;
    }

    public Double getHomeLng() {
        return homeLng;
    }

    public void setHomeLng(Double homeLng) {
        this.homeLng = homeLng;
    }

    public List<VisitRecord> getRecentVisits() {
        return recentVisits;
    }

    public void setRecentVisits(List<VisitRecord> recentVisits) {
        this.recentVisits = recentVisits;
    }
}