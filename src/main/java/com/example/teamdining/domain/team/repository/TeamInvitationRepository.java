package com.example.teamdining.domain.team.repository;

import com.example.teamdining.domain.team.entity.TeamInvitationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface TeamInvitationRepository extends JpaRepository<TeamInvitationEntity, Long> {
    
    /**
     * 根据token查找邀请
     */
    Optional<TeamInvitationEntity> findByToken(String token);
    
    /**
     * 查找有效的邀请（未使用且未过期）
     */
    @Query("SELECT i FROM TeamInvitationEntity i WHERE i.token = :token AND i.used = false AND i.expiresAt > :now")
    Optional<TeamInvitationEntity> findValidInvitation(@Param("token") String token, @Param("now") LocalDateTime now);
    
    /**
     * 查找团队的所有有效邀请
     */
    @Query("SELECT i FROM TeamInvitationEntity i WHERE i.teamId = :teamId AND i.used = false AND i.expiresAt > :now")
    java.util.List<TeamInvitationEntity> findValidInvitationsByTeamId(@Param("teamId") String teamId, @Param("now") LocalDateTime now);
}

