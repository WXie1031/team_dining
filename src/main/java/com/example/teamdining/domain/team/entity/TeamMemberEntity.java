package com.example.teamdining.domain.team.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * 团队成员实体。
 */
@Entity
@Table(name = "team_member", 
    uniqueConstraints = @UniqueConstraint(columnNames = {"team_id", "user_id"}),
    indexes = {
        @Index(name = "idx_team_member", columnList = "team_id,user_id"),
        @Index(name = "idx_user_teams", columnList = "user_id")
    })
public class TeamMemberEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "team_id", length = 64, nullable = false)
    private String teamId;
    
    @Column(name = "user_id", length = 64, nullable = false)
    private String userId;
    
    @CreationTimestamp
    @Column(name = "joined_at", nullable = false, updatable = false)
    private LocalDateTime joinedAt;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id", insertable = false, updatable = false)
    private TeamEntity team;
    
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
    
    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }
    
    public void setJoinedAt(LocalDateTime joinedAt) {
        this.joinedAt = joinedAt;
    }
    
    public TeamEntity getTeam() {
        return team;
    }
    
    public void setTeam(TeamEntity team) {
        this.team = team;
    }
}