package com.example.teamdining.domain.user.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 用户特征实体。
 */
@Entity
@Table(name = "user_feature")
public class UserFeatureEntity {
    
    @Id
    @Column(name = "user_id", length = 64)
    private String userId;
    
    @Column(name = "cuisine_prefs", columnDefinition = "TEXT")
    private String cuisinePrefsJson; // JSON格式存储菜系偏好列表
    
    /**
     * 口味向量（多维向量：甜度、辣度、咸度）
     */
    @Column(name = "taste_vector_json", columnDefinition = "TEXT")
    private String tasteVectorJson; // JSON格式存储口味向量
    
    @Column(name = "taste_profile", length = 32)
    @Deprecated
    private String tasteProfile; // 保留用于兼容，已废弃
    
    @Column(name = "avg_spend", columnDefinition = "DECIMAL(10,2)")
    private Double avgSpend;
    
    @Column(name = "location", length = 128)
    private String location;
    
    /**
     * 当前地理位置（入队时获取）
     */
    @Column(name = "current_lat", columnDefinition = "DECIMAL(10,7)")
    private Double currentLat;
    
    @Column(name = "current_lng", columnDefinition = "DECIMAL(10,7)")
    private Double currentLng;
    
    /**
     * 常驻位置（可选）
     */
    @Column(name = "home_lat", columnDefinition = "DECIMAL(10,7)")
    private Double homeLat;
    
    @Column(name = "home_lng", columnDefinition = "DECIMAL(10,7)")
    private Double homeLng;
    
    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
    
    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    @Column(name = "last_crawled_at")
    private LocalDateTime lastCrawledAt;
    
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<UserVisitRecordEntity> visitRecords = new ArrayList<>();
    
    // Getters and Setters
    public String getUserId() {
        return userId;
    }
    
    public void setUserId(String userId) {
        this.userId = userId;
    }
    
    public String getCuisinePrefsJson() {
        return cuisinePrefsJson;
    }
    
    public void setCuisinePrefsJson(String cuisinePrefsJson) {
        this.cuisinePrefsJson = cuisinePrefsJson;
    }
    
    public String getTasteVectorJson() {
        return tasteVectorJson;
    }
    
    public void setTasteVectorJson(String tasteVectorJson) {
        this.tasteVectorJson = tasteVectorJson;
    }
    
    @Deprecated
    public String getTasteProfile() {
        return tasteProfile;
    }
    
    @Deprecated
    public void setTasteProfile(String tasteProfile) {
        this.tasteProfile = tasteProfile;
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
    
    public Double getAvgSpend() {
        return avgSpend;
    }
    
    public void setAvgSpend(Double avgSpend) {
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
    
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
    
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
    
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
    
    public LocalDateTime getLastCrawledAt() {
        return lastCrawledAt;
    }
    
    public void setLastCrawledAt(LocalDateTime lastCrawledAt) {
        this.lastCrawledAt = lastCrawledAt;
    }
    
    public List<UserVisitRecordEntity> getVisitRecords() {
        return visitRecords;
    }
    
    public void setVisitRecords(List<UserVisitRecordEntity> visitRecords) {
        this.visitRecords = visitRecords;
    }
}