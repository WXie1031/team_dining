package com.example.teamdining.domain.team.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * 团队邀请令牌实体。
 * 用于生成邀请链接，用户可以通过链接选择是否加入团队。
 */
@Entity
@Table(name = "team_invitation", indexes = {
    @Index(name = "idx_token", columnList = "token", unique = true),
    @Index(name = "idx_team_id", columnList = "team_id"),
    @Index(name = "idx_expires_at", columnList = "expires_at")
})
public class TeamInvitationEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "team_id", length = 64, nullable = false)
    private String teamId;
    
    @Column(name = "token", length = 64, nullable = false, unique = true)
    private String token;
    
    /**
     * 邀请创建者ID
     */
    @Column(name = "creator_id", length = 64, nullable = false)
    private String creatorId;
    
    /**
     * 邀请过期时间
     */
    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;
    
    /**
     * 是否已被使用
     */
    @Column(name = "used", nullable = false)
    private Boolean used = false;
    
    /**
     * 使用时间（用户通过链接加入时）
     */
    @Column(name = "used_at")
    private LocalDateTime usedAt;
    
    /**
     * 使用该邀请的用户ID
     */
    @Column(name = "used_by", length = 64)
    private String usedBy;
    
    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
    
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public String getTeamId() {
        return teamId;
    }
    
    public void setTeamId(String teamId) {
        this.teamId = teamId;
    }
    
    public String getToken() {
        return token;
    }
    
    public void setToken(String token) {
        this.token = token;
    }
    
    public String getCreatorId() {
        return creatorId;
    }
    
    public void setCreatorId(String creatorId) {
        this.creatorId = creatorId;
    }
    
    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }
    
    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }
    
    public Boolean getUsed() {
        return used;
    }
    
    public void setUsed(Boolean used) {
        this.used = used;
    }
    
    public LocalDateTime getUsedAt() {
        return usedAt;
    }
    
    public void setUsedAt(LocalDateTime usedAt) {
        this.usedAt = usedAt;
    }
    
    public String getUsedBy() {
        return usedBy;
    }
    
    public void setUsedBy(String usedBy) {
        this.usedBy = usedBy;
    }
    
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
    
    /**
     * 检查邀请是否有效（未使用且未过期）
     */
    public boolean isValid() {
        return !used && expiresAt.isAfter(LocalDateTime.now());
    }
}

