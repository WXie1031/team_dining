package com.example.teamdining.domain.team.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 团队实体。
 */
@Entity
@Table(name = "team")
public class TeamEntity {
    
    @Id
    @Column(name = "id", length = 64)
    private String id;
    
    @Column(name = "name", length = 128, nullable = false)
    private String name;
    
    @Column(name = "creator_id", length = 64, nullable = false)
    private String creatorId;
    
    /**
     * 团队状态：ACTIVE（活跃）、DISSOLVED（已解散）
     */
    @Column(name = "status", length = 32, nullable = false)
    @Enumerated(EnumType.STRING)
    private TeamStatus status = TeamStatus.ACTIVE;
    
    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
    
    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    /**
     * 团队状态枚举
     */
    public enum TeamStatus {
        ACTIVE,     // 活跃
        DISSOLVED   // 已解散
    }
    
    @OneToMany(mappedBy = "team", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TeamMemberEntity> members = new ArrayList<>();
    
    public String getId() {
        return id;
    }
    
    public void setId(String id) {
        this.id = id;
    }
    
    public String getName() {
        return name;
    }
    
    public void setName(String name) {
        this.name = name;
    }
    
    public String getCreatorId() {
        return creatorId;
    }
    
    public void setCreatorId(String creatorId) {
        this.creatorId = creatorId;
    }
    
    public TeamStatus getStatus() {
        return status;
    }
    
    public void setStatus(TeamStatus status) {
        this.status = status;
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
    
    public List<TeamMemberEntity> getMembers() {
        return members;
    }
    
    public void setMembers(List<TeamMemberEntity> members) {
        this.members = members;
    }
}