package com.example.teamdining.service;

import com.example.teamdining.domain.team.entity.TeamMemberEntity;
import com.example.teamdining.domain.user.model.UserFeature;
import com.example.teamdining.domain.team.repository.TeamMemberRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 基于数据库的用户特征数据源实现。
 * 支持Redis缓存。
 */
@Component
public class DatabaseUserFeatureDataSource implements UserFeatureDataSource {
    
    private static final Logger logger = LoggerFactory.getLogger(DatabaseUserFeatureDataSource.class);
    
    private final UserFeatureService userFeatureService;
    private final TeamMemberRepository teamMemberRepository;
    private final CacheService cacheService;
    
    public DatabaseUserFeatureDataSource(
            UserFeatureService userFeatureService,
            TeamMemberRepository teamMemberRepository,
            CacheService cacheService
    ) {
        this.userFeatureService = userFeatureService;
        this.teamMemberRepository = teamMemberRepository;
        this.cacheService = cacheService;
    }
    
    @Override
    public List<UserFeature> getFeaturesForTeam(String teamId) {
        // 先尝试从缓存获取
        List<UserFeature> cached = cacheService.getTeamFeatures(teamId);
        if (cached != null) {
            logger.debug("从缓存获取团队特征列表，teamId: {}", teamId);
            return cached;
        }
        
        // 查询团队成员
        List<TeamMemberEntity> members = teamMemberRepository.findByTeamId(teamId);
        if (members.isEmpty()) {
            return Collections.emptyList();
        }
        
        // 提取用户ID列表
        List<String> userIds = members.stream()
                .map(TeamMemberEntity::getUserId)
                .collect(Collectors.toList());
        
        // 从数据库批量查询用户特征（带缓存）
        List<UserFeature> features = userIds.stream()
                .map(userId -> {
                    // 先查缓存
                    UserFeature cachedFeature = cacheService.getUserFeature(userId);
                    if (cachedFeature != null) {
                        return cachedFeature;
                    }
                    // 查数据库
                    UserFeature feature = userFeatureService.getUserFeature(userId).orElse(null);
                    if (feature != null) {
                        // 写入缓存
                        cacheService.cacheUserFeature(userId, feature);
                    }
                    return feature;
                })
                .filter(f -> f != null)
                .collect(Collectors.toList());
        
        // 缓存团队特征列表
        if (!features.isEmpty()) {
            cacheService.cacheTeamFeatures(teamId, features);
        }
        
        return features;
    }
}

