package com.example.teamdining.service;

import com.example.teamdining.domain.team.model.Team;
import com.example.teamdining.domain.user.model.UserFeature;
import com.example.teamdining.service.InMemoryStore;
import com.example.teamdining.domain.crawler.service.UserFeatureCrawlerService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 基于爬虫的用户特征数据源实现。
 * 从公开平台爬取真实用户特征数据。
 * 
 * 注意：此实现需要团队信息来获取成员列表，因此依赖 InMemoryStore 或类似的团队数据源。
 */
public class CrawlerUserFeatureDataSource implements UserFeatureDataSource {
    
    private static final Logger logger = LoggerFactory.getLogger(CrawlerUserFeatureDataSource.class);
    
    private final UserFeatureCrawlerService crawlerService;
    private final InMemoryStore teamStore; // 用于获取团队成员列表
    
    // 缓存已爬取的用户特征，避免重复爬取
    private final Map<String, UserFeature> featureCache = new ConcurrentHashMap<>();
    
    public CrawlerUserFeatureDataSource(UserFeatureCrawlerService crawlerService, InMemoryStore teamStore) {
        this.crawlerService = crawlerService;
        this.teamStore = teamStore;
    }
    
    @Override
    public List<UserFeature> getFeaturesForTeam(String teamId) {
        // 从团队存储中获取团队成员列表
        Team team = teamStore.findTeam(teamId).orElse(null);
        if (team == null) {
            logger.warn("团队不存在，teamId: {}", teamId);
            return Collections.emptyList();
        }
        
        List<String> memberIds = team.getMemberIds();
        if (memberIds == null || memberIds.isEmpty()) {
            logger.warn("团队成员列表为空，teamId: {}", teamId);
            return Collections.emptyList();
        }
        
        List<UserFeature> features = new ArrayList<>();
        List<String> missingIds = new ArrayList<>();
        
        // 先从缓存获取
        for (String userId : memberIds) {
            UserFeature feature = featureCache.get(userId);
            if (feature != null) {
                features.add(feature);
            } else {
                missingIds.add(userId);
            }
        }
        
        // 对于缓存中没有的，进行爬取
        if (!missingIds.isEmpty()) {
            logger.info("开始爬取用户特征，teamId: {}, 需要爬取的用户数: {}", teamId, missingIds.size());
            
            // 循环调用单个方法爬取
            for (String userId : missingIds) {
                try {
                    UserFeature feature = crawlerService.crawlUserFeature(userId);
                    if (feature != null && feature.getUserId() != null) {
                        featureCache.put(feature.getUserId(), feature);
                        features.add(feature);
                    }
                } catch (Exception e) {
                    logger.error("爬取用户特征失败，userId: {}", userId, e);
                }
            }
            
            logger.info("成功获取 {} 个用户特征", features.size());
        }
        
        return features;
    }
    
    /**
     * 清除缓存。
     */
    public void clearCache() {
        featureCache.clear();
        logger.info("已清除用户特征缓存");
    }
    
    /**
     * 预加载用户特征到缓存。
     */
    public void preloadFeatures(List<String> userIds) {
        logger.info("预加载用户特征，用户数: {}", userIds.size());
        int successCount = 0;
        for (String userId : userIds) {
            try {
                UserFeature feature = crawlerService.crawlUserFeature(userId);
                if (feature != null && feature.getUserId() != null) {
                    featureCache.put(feature.getUserId(), feature);
                    successCount++;
                }
            } catch (Exception e) {
                logger.error("预加载用户特征失败，userId: {}", userId, e);
            }
        }
        logger.info("预加载完成，成功加载 {} 个用户特征", successCount);
    }
}

