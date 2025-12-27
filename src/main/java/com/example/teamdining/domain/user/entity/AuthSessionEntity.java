package com.example.teamdining.domain.user.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * 授权会话实体。
 * 管理用户授权流程的状态。
 */
@Entity
@Table(name = "auth_session", indexes = {
    @Index(name = "idx_session_token", columnList = "session_token", unique = true),
    @Index(name = "idx_invite_token", columnList = "invite_token")
})
public class AuthSessionEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    /**
     * 会话token（用于前端状态管理）
     */
    @Column(name = "session_token", length = 64, nullable = false, unique = true)
    private String sessionToken;
    
    /**
     * 关联的邀请token
     */
    @Column(name = "invite_token", length = 64)
    private String inviteToken;
    
    /**
     * 团队ID（从邀请token解析）
     */
    @Column(name = "team_id", length = 64)
    private String teamId;
    
    /**
     * 用户ID（授权后设置）
     */
    @Column(name = "user_id", length = 64)
    private String userId;
    
    /**
     * 授权状态：PENDING（待授权）、AUTHORIZED（已授权）、COMPLETED（已完成）
     */
    @Column(name = "status", length = 32, nullable = false)
    private String status = "PENDING";
    
    /**
     * 美团Cookie（临时存储，授权后转移到UserEntity）
     */
    @Column(name = "meituan_cookie", columnDefinition = "TEXT")
    private String meituanCookie;
    
    /**
     * 是否同意获取历史订单
     */
    @Column(name = "order_crawl_consent")
    private Boolean orderCrawlConsent;
    
    /**
     * 会话过期时间
     */
    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;
    
    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
    
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public String getSessionToken() {
        return sessionToken;
    }
    
    public void setSessionToken(String sessionToken) {
        this.sessionToken = sessionToken;
    }
    
    public String getInviteToken() {
        return inviteToken;
    }
    
    public void setInviteToken(String inviteToken) {
        this.inviteToken = inviteToken;
    }
    
    public String getTeamId() {
        return teamId;
    }
    
    public void setTeamId(String teamId) {
        this.teamId = teamId;
    }
    
    public String getUserId() {
        return userId;
    }
    
    public void setUserId(String userId) {
        this.userId = userId;
    }
    
    public String getStatus() {
        return status;
    }
    
    public void setStatus(String status) {
        this.status = status;
    }
    
    public String getMeituanCookie() {
        return meituanCookie;
    }
    
    public void setMeituanCookie(String meituanCookie) {
        this.meituanCookie = meituanCookie;
    }
    
    public Boolean getOrderCrawlConsent() {
        return orderCrawlConsent;
    }
    
    public void setOrderCrawlConsent(Boolean orderCrawlConsent) {
        this.orderCrawlConsent = orderCrawlConsent;
    }
    
    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }
    
    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }
    
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
    
    /**
     * 检查会话是否有效（未过期且未完成）
     */
    public boolean isValid() {
        return expiresAt.isAfter(LocalDateTime.now()) && !"COMPLETED".equals(status);
    }
}

