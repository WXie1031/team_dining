package com.example.teamdining.domain.user.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * 用户实体。
 * 存储用户基本信息，包括美团授权信息。
 */
@Entity
@Table(name = "app_user", indexes = {
    @Index(name = "idx_meituan_user_id", columnList = "meituan_user_id", unique = true)
})
public class UserEntity {
    
    @Id
    @Column(name = "user_id", length = 64)
    private String userId;
    
    /**
     * 用户名（与美团用户名一致）
     */
    @Column(name = "username", length = 128, nullable = false)
    private String username;
    
    /**
     * 用户头像URL（与美团头像一致）
     */
    @Column(name = "avatar_url", length = 512)
    private String avatarUrl;
    
    /**
     * 美团用户ID（用于关联）
     */
    @Column(name = "meituan_user_id", length = 128)
    private String meituanUserId;
    
    /**
     * 是否已授权美团账号
     */
    @Column(name = "meituan_authorized", nullable = false)
    private Boolean meituanAuthorized = false;
    
    /**
     * 是否同意获取历史订单信息
     */
    @Column(name = "order_crawl_consent", nullable = false)
    private Boolean orderCrawlConsent = false;
    
    /**
     * 美团Cookie（加密存储，可选）
     */
    @Column(name = "meituan_cookie", columnDefinition = "TEXT")
    private String meituanCookie;
    
    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
    
    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    public String getUserId() {
        return userId;
    }
    
    public void setUserId(String userId) {
        this.userId = userId;
    }
    
    public String getUsername() {
        return username;
    }
    
    public void setUsername(String username) {
        this.username = username;
    }
    
    public String getAvatarUrl() {
        return avatarUrl;
    }
    
    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }
    
    public String getMeituanUserId() {
        return meituanUserId;
    }
    
    public void setMeituanUserId(String meituanUserId) {
        this.meituanUserId = meituanUserId;
    }
    
    public Boolean getMeituanAuthorized() {
        return meituanAuthorized;
    }
    
    public void setMeituanAuthorized(Boolean meituanAuthorized) {
        this.meituanAuthorized = meituanAuthorized;
    }
    
    public Boolean getOrderCrawlConsent() {
        return orderCrawlConsent;
    }
    
    public void setOrderCrawlConsent(Boolean orderCrawlConsent) {
        this.orderCrawlConsent = orderCrawlConsent;
    }
    
    public String getMeituanCookie() {
        return meituanCookie;
    }
    
    public void setMeituanCookie(String meituanCookie) {
        this.meituanCookie = meituanCookie;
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
}

