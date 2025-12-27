package com.example.teamdining.domain.user.repository;

import com.example.teamdining.domain.user.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<UserEntity, String> {
    
    /**
     * 根据美团用户ID查找用户
     */
    Optional<UserEntity> findByMeituanUserId(String meituanUserId);
    
    /**
     * 根据用户名查找用户
     */
    Optional<UserEntity> findByUsername(String username);
}

