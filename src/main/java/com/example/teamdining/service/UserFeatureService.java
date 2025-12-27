package com.example.teamdining.service;

import com.example.teamdining.domain.user.entity.UserEntity;
import com.example.teamdining.domain.user.entity.UserFeatureEntity;
import com.example.teamdining.domain.user.entity.UserVisitRecordEntity;
import com.example.teamdining.domain.user.model.UserFeature;
import com.example.teamdining.domain.user.model.VisitRecord;
import com.example.teamdining.domain.user.repository.UserFeatureRepository;
import com.example.teamdining.domain.user.repository.UserRepository;
import com.example.teamdining.domain.user.repository.UserVisitRecordRepository;
import com.example.teamdining.domain.crawler.service.UserFeatureCrawlerService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 用户特征服务。
 * 负责用户特征的爬取、存储和查询。
 */
@Service
public class UserFeatureService {
    
    private static final Logger logger = LoggerFactory.getLogger(UserFeatureService.class);
    
    private final UserFeatureRepository userFeatureRepository;
    private final UserVisitRecordRepository visitRecordRepository;
    private final UserRepository userRepository;
    private final UserFeatureCrawlerService crawlerService;
    private final ObjectMapper objectMapper;
    
    // 用户特征更新间隔（天）
    private static final int UPDATE_INTERVAL_DAYS = 30;
    
    public UserFeatureService(
            UserFeatureRepository userFeatureRepository,
            UserVisitRecordRepository visitRecordRepository,
            UserRepository userRepository,
            UserFeatureCrawlerService crawlerService,
            ObjectMapper objectMapper
    ) {
        this.userFeatureRepository = userFeatureRepository;
        this.visitRecordRepository = visitRecordRepository;
        this.userRepository = userRepository;
        this.crawlerService = crawlerService;
        this.objectMapper = objectMapper;
    }
    
    /**
     * 获取用户特征（从数据库）。
     */
    public Optional<UserFeature> getUserFeature(String userId) {
        return userFeatureRepository.findById(userId)
                .map(this::entityToModel);
    }
    
    /**
     * 批量获取用户特征。
     */
    public List<UserFeature> getUserFeatures(List<String> userIds) {
        List<UserFeatureEntity> entities = userFeatureRepository.findByUserIdIn(userIds);
        return entities.stream()
                .map(this::entityToModel)
                .collect(Collectors.toList());
    }
    
    /**
     * 确保用户特征存在，如果不存在或需要更新则触发爬虫。
     * 
     * @param userId 用户ID
     * @param forceUpdate 是否强制更新
     */
    @Async
    public void ensureUserFeature(String userId, boolean forceUpdate) {
        Optional<UserFeatureEntity> existing = userFeatureRepository.findById(userId);
        
        boolean needCrawl = false;
        if (!existing.isPresent()) {
            needCrawl = true;
            logger.info("用户特征不存在，触发爬虫，userId: {}", userId);
        } else if (forceUpdate || shouldUpdate(existing.get())) {
            needCrawl = true;
            logger.info("用户特征需要更新，触发爬虫，userId: {}", userId);
        }
        
        if (needCrawl) {
            crawlAndSaveUserFeature(userId);
        }
    }
    
    /**
     * 爬取并保存用户特征。
     */
    @Transactional
    public void crawlAndSaveUserFeature(String userId) {
        try {
            logger.info("开始爬取用户特征，userId: {}", userId);
            
            // 尝试从UserEntity获取用户的美团Cookie
            String userCookie = null;
            Optional<UserEntity> userOpt = userRepository.findById(userId);
            if (userOpt.isPresent() && userOpt.get().getMeituanAuthorized()) {
                userCookie = userOpt.get().getMeituanCookie();
                logger.info("使用用户授权的美团Cookie进行爬取，userId: {}", userId);
            }
            
            // 调用爬虫服务，传入用户Cookie
            UserFeature feature = crawlerService.crawlUserFeature(userId, userCookie);
            
            if (feature == null) {
                logger.warn("爬取用户特征失败，返回null，userId: {}", userId);
                return;
            }
            
            saveUserFeature(feature);
            logger.info("成功保存用户特征，userId: {}", userId);
            
        } catch (Exception e) {
            logger.error("爬取并保存用户特征失败，userId: {}", userId, e);
        }
    }
    
    /**
     * 更新用户当前地理位置和口味向量。
     */
    @Transactional
    public void updateUserLocationAndTaste(String userId, Double currentLat, Double currentLng, 
            com.example.teamdining.domain.user.model.TasteVector tasteVector) {
        if (currentLat == null && currentLng == null && tasteVector == null) {
            return; // 没有需要更新的信息
        }
        
        UserFeatureEntity entity = userFeatureRepository.findById(userId).orElse(null);
        if (entity == null) {
            // 如果用户特征不存在，创建一个新的
            entity = new UserFeatureEntity();
            entity.setUserId(userId);
        }
        
        // 更新地理位置
        if (currentLat != null) {
            entity.setCurrentLat(currentLat);
        }
        if (currentLng != null) {
            entity.setCurrentLng(currentLng);
        }
        
        // 更新口味向量
        if (tasteVector != null) {
            try {
                entity.setTasteVectorJson(objectMapper.writeValueAsString(tasteVector));
            } catch (Exception e) {
                logger.error("序列化口味向量失败", e);
            }
        }
        
        userFeatureRepository.save(entity);
        logger.info("更新用户地理位置和口味向量，userId: {}", userId);
    }
    
    /**
     * 保存用户特征到数据库。
     */
    @Transactional
    public void saveUserFeature(UserFeature feature) {
        UserFeatureEntity entity = userFeatureRepository.findById(feature.getUserId())
                .orElse(new UserFeatureEntity());
        
        // 更新字段
        entity.setUserId(feature.getUserId());
        entity.setAvgSpend(feature.getAvgSpend());
        entity.setLocation(feature.getLocation());
        entity.setHomeLat(feature.getHomeLat());
        entity.setHomeLng(feature.getHomeLng());
        
        // 更新当前地理位置（如果提供）
        if (feature.getCurrentLat() != null) {
            entity.setCurrentLat(feature.getCurrentLat());
        }
        if (feature.getCurrentLng() != null) {
            entity.setCurrentLng(feature.getCurrentLng());
        }
        
        // 序列化列表字段
        try {
            if (feature.getCuisinePrefs() != null) {
                entity.setCuisinePrefsJson(objectMapper.writeValueAsString(feature.getCuisinePrefs()));
            }
            
            // 序列化口味向量
            if (feature.getTasteVector() != null) {
                entity.setTasteVectorJson(objectMapper.writeValueAsString(feature.getTasteVector()));
            }
        } catch (Exception e) {
            logger.error("序列化用户特征失败", e);
        }
        
        entity.setLastCrawledAt(LocalDateTime.now());
        
        // 保存实体
        userFeatureRepository.save(entity);
        
        // 保存访问记录
        if (feature.getRecentVisits() != null && !feature.getRecentVisits().isEmpty()) {
            saveVisitRecords(feature.getUserId(), feature.getRecentVisits(), entity);
        }
    }
    
    /**
     * 保存访问记录。
     */
    private void saveVisitRecords(String userId, List<VisitRecord> visits, UserFeatureEntity entity) {
        // 删除旧的访问记录
        visitRecordRepository.deleteAll(entity.getVisitRecords());
        entity.getVisitRecords().clear();
        
        // 保存新的访问记录
        for (VisitRecord visit : visits) {
            UserVisitRecordEntity recordEntity = new UserVisitRecordEntity();
            recordEntity.setUserId(userId);
            recordEntity.setMerchantId(visit.getMerchantId());
            recordEntity.setVisitTime(LocalDateTime.ofInstant(visit.getVisitedAt(), ZoneId.systemDefault()));
            entity.getVisitRecords().add(recordEntity);
        }
        
        userFeatureRepository.save(entity);
    }
    
    /**
     * 判断是否需要更新用户特征。
     */
    private boolean shouldUpdate(UserFeatureEntity entity) {
        if (entity.getLastCrawledAt() == null) {
            return true;
        }
        LocalDateTime threshold = LocalDateTime.now().minusDays(UPDATE_INTERVAL_DAYS);
        return entity.getLastCrawledAt().isBefore(threshold);
    }
    
    /**
     * Entity转Model。
     */
    private UserFeature entityToModel(UserFeatureEntity entity) {
        UserFeature feature = new UserFeature();
        feature.setUserId(entity.getUserId());
        feature.setAvgSpend(entity.getAvgSpend() != null ? entity.getAvgSpend() : 0.0);
        feature.setLocation(entity.getLocation());
        feature.setHomeLat(entity.getHomeLat());
        feature.setHomeLng(entity.getHomeLng());
        feature.setCurrentLat(entity.getCurrentLat());
        feature.setCurrentLng(entity.getCurrentLng());
        
        // 反序列化列表字段
        try {
            if (entity.getCuisinePrefsJson() != null) {
                List<String> cuisinePrefs = objectMapper.readValue(
                        entity.getCuisinePrefsJson(),
                        new TypeReference<List<String>>() {}
                );
                feature.setCuisinePrefs(cuisinePrefs);
            }
            
            // 反序列化口味向量
            if (entity.getTasteVectorJson() != null) {
                com.example.teamdining.domain.user.model.TasteVector tasteVector = objectMapper.readValue(
                        entity.getTasteVectorJson(),
                        com.example.teamdining.domain.user.model.TasteVector.class
                );
                feature.setTasteVector(tasteVector);
            }
        } catch (Exception e) {
            logger.error("反序列化用户特征失败", e);
        }
        
        // 转换访问记录
        List<VisitRecord> visits = entity.getVisitRecords().stream()
                .map(v -> new VisitRecord(
                        v.getMerchantId(),
                        v.getVisitTime().atZone(ZoneId.systemDefault()).toInstant()
                ))
                .collect(Collectors.toList());
        feature.setRecentVisits(visits);
        
        return feature;
    }
}

