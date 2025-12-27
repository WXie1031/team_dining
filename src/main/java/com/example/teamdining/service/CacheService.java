package com.example.teamdining.service;

import com.example.teamdining.domain.merchant.model.Merchant;
import com.example.teamdining.domain.user.model.UserFeature;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Redis缓存服务。
 * 用于缓存用户特征和商户数据，提高查询性能。
 */
@Service
public class CacheService {
    
    private static final Logger logger = LoggerFactory.getLogger(CacheService.class);
    
    private static final String USER_FEATURE_PREFIX = "user:feature:";
    private static final String MERCHANT_PREFIX = "merchant:";
    private static final String TEAM_FEATURES_PREFIX = "team:features:";
    
    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;
    
    @Value("${app.cache.user-feature.ttl:3600}")
    private long userFeatureTtl; // 用户特征缓存TTL（秒），默认1小时
    
    @Value("${app.cache.merchant.ttl:1800}")
    private long merchantTtl; // 商户缓存TTL（秒），默认30分钟
    
    @Value("${app.cache.team-features.ttl:1800}")
    private long teamFeaturesTtl; // 团队特征列表缓存TTL（秒），默认30分钟
    
    public CacheService(RedisTemplate<String, String> redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }
    
    /**
     * 获取用户特征（从缓存）。
     */
    public UserFeature getUserFeature(String userId) {
        try {
            String key = USER_FEATURE_PREFIX + userId;
            String json = redisTemplate.opsForValue().get(key);
            if (json != null) {
                return objectMapper.readValue(json, UserFeature.class);
            }
        } catch (Exception e) {
            logger.error("从缓存获取用户特征失败，userId: {}", userId, e);
        }
        return null;
    }
    
    /**
     * 缓存用户特征。
     */
    public void cacheUserFeature(String userId, UserFeature feature) {
        try {
            String key = USER_FEATURE_PREFIX + userId;
            String json = objectMapper.writeValueAsString(feature);
            redisTemplate.opsForValue().set(key, json, userFeatureTtl, TimeUnit.SECONDS);
        } catch (Exception e) {
            logger.error("缓存用户特征失败，userId: {}", userId, e);
        }
    }
    
    /**
     * 删除用户特征缓存。
     */
    public void evictUserFeature(String userId) {
        try {
            String key = USER_FEATURE_PREFIX + userId;
            redisTemplate.delete(key);
        } catch (Exception e) {
            logger.error("删除用户特征缓存失败，userId: {}", userId, e);
        }
    }
    
    /**
     * 获取商户（从缓存）。
     */
    public Merchant getMerchant(String merchantId) {
        try {
            String key = MERCHANT_PREFIX + merchantId;
            String json = redisTemplate.opsForValue().get(key);
            if (json != null) {
                return objectMapper.readValue(json, Merchant.class);
            }
        } catch (Exception e) {
            logger.error("从缓存获取商户失败，merchantId: {}", merchantId, e);
        }
        return null;
    }
    
    /**
     * 缓存商户。
     */
    public void cacheMerchant(String merchantId, Merchant merchant) {
        try {
            String key = MERCHANT_PREFIX + merchantId;
            String json = objectMapper.writeValueAsString(merchant);
            redisTemplate.opsForValue().set(key, json, merchantTtl, TimeUnit.SECONDS);
        } catch (Exception e) {
            logger.error("缓存商户失败，merchantId: {}", merchantId, e);
        }
    }
    
    /**
     * 获取团队用户特征列表（从缓存）。
     */
    public List<UserFeature> getTeamFeatures(String teamId) {
        try {
            String key = TEAM_FEATURES_PREFIX + teamId;
            String json = redisTemplate.opsForValue().get(key);
            if (json != null) {
                return objectMapper.readValue(json, new TypeReference<List<UserFeature>>() {});
            }
        } catch (Exception e) {
            logger.error("从缓存获取团队特征列表失败，teamId: {}", teamId, e);
        }
        return null;
    }
    
    /**
     * 缓存团队用户特征列表。
     */
    public void cacheTeamFeatures(String teamId, List<UserFeature> features) {
        try {
            String key = TEAM_FEATURES_PREFIX + teamId;
            String json = objectMapper.writeValueAsString(features);
            redisTemplate.opsForValue().set(key, json, teamFeaturesTtl, TimeUnit.SECONDS);
        } catch (Exception e) {
            logger.error("缓存团队特征列表失败，teamId: {}", teamId, e);
        }
    }
    
    /**
     * 删除团队特征列表缓存。
     */
    public void evictTeamFeatures(String teamId) {
        try {
            String key = TEAM_FEATURES_PREFIX + teamId;
            redisTemplate.delete(key);
        } catch (Exception e) {
            logger.error("删除团队特征列表缓存失败，teamId: {}", teamId, e);
        }
    }
}

