package com.example.teamdining.domain.user.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * 用户访问记录实体。
 */
@Entity
@Table(name = "user_visit_record", indexes = {
    @Index(name = "idx_user_visit", columnList = "user_id,visit_time"),
    @Index(name = "idx_merchant_visit", columnList = "merchant_id,visit_time")
})
public class UserVisitRecordEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "user_id", length = 64, nullable = false)
    private String userId;
    
    @Column(name = "merchant_id", length = 64, nullable = false)
    private String merchantId;
    
    @Column(name = "visit_time", nullable = false)
    private LocalDateTime visitTime;
    
    @Column(name = "spend", columnDefinition = "DECIMAL(10,2)")
    private Double spend;
    
    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", insertable = false, updatable = false)
    private UserFeatureEntity user;
    
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public String getUserId() {
        return userId;
    }
    
    public void setUserId(String userId) {
        this.userId = userId;
    }
    
    public String getMerchantId() {
        return merchantId;
    }
    
    public void setMerchantId(String merchantId) {
        this.merchantId = merchantId;
    }
    
    public LocalDateTime getVisitTime() {
        return visitTime;
    }
    
    public void setVisitTime(LocalDateTime visitTime) {
        this.visitTime = visitTime;
    }
    
    public Double getSpend() {
        return spend;
    }
    
    public void setSpend(Double spend) {
        this.spend = spend;
    }
    
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
    
    public UserFeatureEntity getUser() {
        return user;
    }
    
    public void setUser(UserFeatureEntity user) {
        this.user = user;
    }
}