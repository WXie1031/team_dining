package com.example.teamdining.domain.user.repository;

import com.example.teamdining.domain.user.entity.AuthSessionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface AuthSessionRepository extends JpaRepository<AuthSessionEntity, Long> {
    
    /**
     * 根据会话token查找会话
     */
    Optional<AuthSessionEntity> findBySessionToken(String sessionToken);
    
    /**
     * 查找有效的会话（未过期且未完成）
     */
    @Query("SELECT s FROM AuthSessionEntity s WHERE s.sessionToken = :token AND s.expiresAt > :now AND s.status != 'COMPLETED'")
    Optional<AuthSessionEntity> findValidSession(@Param("token") String token, @Param("now") LocalDateTime now);
    
    /**
     * 根据邀请token查找会话
     */
    Optional<AuthSessionEntity> findByInviteToken(String inviteToken);
}

