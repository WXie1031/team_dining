package com.example.teamdining.domain.team.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * 团队申请实体。
 * 存储用户申请加入团队的记录。
 */
@Entity
@Table(name = "team_application", indexes = {
    @Index(name = "idx_team_status", columnList = "team_id,status"),
    @Index(name = "idx_user_team", columnList = "user_id,team_id", unique = true)
})
public class TeamApplicationEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "team_id", length = 64, nullable = false)
    private String teamId;
    
    @Column(name = "user_id", length = 64, nullable = false)
    private String userId;
    
    /**
     * 申请状态：PENDING（待审批）、APPROVED（已通过）、REJECTED（已拒绝）
     */
    @Column(name = "status", length = 32, nullable = false)
    @Enumerated(EnumType.STRING)
    private ApplicationStatus status = ApplicationStatus.PENDING;
    
    /**
     * 审批者ID（创建者）
     */
    @Column(name = "reviewer_id", length = 64)
    private String reviewerId;
    
    /**
     * 审批时间
     */
    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;
    
    /**
     * 申请理由（可选）
     */
    @Column(name = "message", columnDefinition = "TEXT")
    private String message;
    
    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
    
    /**
     * 申请状态枚举
     */
    public enum ApplicationStatus {
        PENDING,    // 待审批
        APPROVED,   // 已通过
        REJECTED    // 已拒绝
    }
    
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
    
    public String getUserId() {
        return userId;
    }
    
    public void setUserId(String userId) {
        this.userId = userId;
    }
    
    public ApplicationStatus getStatus() {
        return status;
    }
    
    public void setStatus(ApplicationStatus status) {
        this.status = status;
    }
    
    public String getReviewerId() {
        return reviewerId;
    }
    
    public void setReviewerId(String reviewerId) {
        this.reviewerId = reviewerId;
    }
    
    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }
    
    public void setReviewedAt(LocalDateTime reviewedAt) {
        this.reviewedAt = reviewedAt;
    }
    
    public String getMessage() {
        return message;
    }
    
    public void setMessage(String message) {
        this.message = message;
    }
    
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}

