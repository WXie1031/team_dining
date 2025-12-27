package com.example.teamdining.domain.team.repository;

import com.example.teamdining.domain.team.entity.TeamApplicationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TeamApplicationRepository extends JpaRepository<TeamApplicationEntity, Long> {
    
    /**
     * 查询团队的所有申请
     */
    List<TeamApplicationEntity> findByTeamId(String teamId);
    
    /**
     * 查询团队指定状态的申请
     */
    List<TeamApplicationEntity> findByTeamIdAndStatus(String teamId, TeamApplicationEntity.ApplicationStatus status);
    
    /**
     * 查询用户的申请
     */
    List<TeamApplicationEntity> findByUserId(String userId);
    
    /**
     * 查询用户对指定团队的申请（用于检查是否已申请）
     */
    Optional<TeamApplicationEntity> findByUserIdAndTeamId(String userId, String teamId);
    
    /**
     * 查询待审批的申请（用于创建者查看）
     */
    @Query("SELECT a FROM TeamApplicationEntity a WHERE a.teamId = :teamId AND a.status = 'PENDING' ORDER BY a.createdAt DESC")
    List<TeamApplicationEntity> findPendingApplications(@Param("teamId") String teamId);
}

