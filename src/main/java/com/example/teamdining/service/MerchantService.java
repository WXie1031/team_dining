package com.example.teamdining.service;

import com.example.teamdining.domain.merchant.entity.MerchantEntity;
import com.example.teamdining.domain.merchant.model.Merchant;
import com.example.teamdining.domain.merchant.repository.MerchantRepository;
import com.example.teamdining.domain.crawler.service.MerchantCrawlerService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 商户服务。
 * 负责商户数据的爬取、存储和查询。
 */
@Service
public class MerchantService {

    private static final Logger logger = LoggerFactory.getLogger(MerchantService.class);

    private final MerchantRepository merchantRepository;
    private final MerchantCrawlerService crawlerService;
    private final ObjectMapper objectMapper;

    public MerchantService(
            MerchantRepository merchantRepository,
            MerchantCrawlerService crawlerService,
            ObjectMapper objectMapper) {
        this.merchantRepository = merchantRepository;
        this.crawlerService = crawlerService;
        this.objectMapper = objectMapper;
    }
    
    /**
     * 获取爬虫服务（用于测试）。
     */
    public MerchantCrawlerService getCrawlerService() {
        return crawlerService;
    }

    /**
     * 获取所有商户（分页）。
     */
    public Page<MerchantEntity> getAllMerchants(Pageable pageable) {
        return merchantRepository.findAll(pageable);
    }

    /**
     * 根据ID列表获取商户。
     */
    public List<Merchant> getMerchantsByIds(List<String> ids) {
        if (ids == null || ids.isEmpty()) {
            List<MerchantEntity> all = merchantRepository.findAll();
            return all.stream()
                    .map(this::entityToModel)
                    .collect(Collectors.toList());
        }

        List<MerchantEntity> entities = merchantRepository.findByIdIn(ids);
        return entities.stream()
                .map(this::entityToModel)
                .collect(Collectors.toList());
    }

    /**
     * 根据城市和菜系过滤商户。
     */
    public List<Merchant> filterMerchants(String city, String cuisine) {
        List<MerchantEntity> entities = merchantRepository.findAll();

        return entities.stream()
                .filter(m -> city == null || (m.getLocation() != null && m.getLocation().contains(city)))
                .filter(m -> cuisine == null || matchesCuisine(m, cuisine))
                .map(this::entityToModel)
                .collect(Collectors.toList());
    }

    /**
     * 刷新商户数据（异步）。
     */
    @Async
    public void refreshMerchants(String city, String cuisine) {
        logger.info("开始刷新商户数据，city: {}, cuisine: {}", city, cuisine);

        try {
            List<Merchant> merchants = crawlerService.crawlMerchants(city, cuisine, 100);

            for (Merchant merchant : merchants) {
                saveMerchant(merchant);
            }

            logger.info("成功刷新 {} 个商户数据", merchants.size());

        } catch (Exception e) {
            logger.error("刷新商户数据失败", e);
        }
    }

    /**
     * 定时更新商户数据。
     */
    @Async
    public void scheduledUpdateMerchants() {
        logger.info("开始定时更新商户数据");

        try {
            // 查询需要更新的商户
            LocalDateTime yesterday = LocalDateTime.now().minusDays(1);
            List<MerchantEntity> needUpdate = merchantRepository.findMerchantsNeedingUpdate(yesterday);

            logger.info("找到 {} 个需要更新的商户", needUpdate.size());

            // 批量更新
            for (MerchantEntity entity : needUpdate) {
                try {
                    Merchant merchant = crawlerService.crawlMerchantDetail(entity.getId());
                    if (merchant != null) {
                        saveMerchant(merchant);
                    } else {
                        entity.setCrawlStatus(MerchantEntity.CrawlStatus.FAILED);
                        merchantRepository.save(entity);
                    }
                } catch (Exception e) {
                    logger.error("更新商户失败，merchantId: {}", entity.getId(), e);
                    entity.setCrawlStatus(MerchantEntity.CrawlStatus.FAILED);
                    merchantRepository.save(entity);
                }
            }

            logger.info("定时更新商户数据完成");

        } catch (Exception e) {
            logger.error("定时更新商户数据失败", e);
        }
    }

    /**
     * 保存商户到数据库。
     */
    @Transactional
    public void saveMerchant(Merchant merchant) {
        MerchantEntity entity = merchantRepository.findById(merchant.getId())
                .orElse(new MerchantEntity());

        entity.setId(merchant.getId());
        entity.setName(merchant.getName());
        entity.setPriceAvg(merchant.getPriceAvg());
        entity.setLocation(merchant.getLocation());
        entity.setLat(merchant.getLat());
        entity.setLng(merchant.getLng());
        entity.setTasteRating(merchant.getTasteRating());
        entity.setServiceRating(merchant.getServiceRating());
        entity.setOpenHours(merchant.getOpenHours());
        entity.setHasPrivateRoom(merchant.isHasPrivateRoom());

        // 新增字段
        entity.setSourceUrl(merchant.getSourceUrl());
        entity.setSourcePlatform(merchant.getSourcePlatform());
        entity.setSourceMerchantId(merchant.getSourceMerchantId());
        entity.setImageUrl(merchant.getImageUrl());
        entity.setDescription(merchant.getDescription());

        // 序列化菜系标签和口味向量
        try {
            if (merchant.getCuisineTags() != null) {
                entity.setCuisineTagsJson(objectMapper.writeValueAsString(merchant.getCuisineTags()));
            }

            if (merchant.getTasteVector() != null) {
                entity.setTasteVectorJson(objectMapper.writeValueAsString(merchant.getTasteVector()));
            }
        } catch (Exception e) {
            logger.error("序列化商户数据失败", e);
        }

        entity.setLastCrawledAt(LocalDateTime.now());
        entity.setCrawlStatus(MerchantEntity.CrawlStatus.SUCCESS);

        merchantRepository.save(entity);
    }

    /**
     * 判断商户是否匹配菜系。
     */
    private boolean matchesCuisine(MerchantEntity entity, String cuisine) {
        if (entity.getCuisineTagsJson() == null) {
            return false;
        }

        try {
            List<String> tags = objectMapper.readValue(
                    entity.getCuisineTagsJson(),
                    new TypeReference<List<String>>() {
                    });
            String cuisineLower = cuisine.toLowerCase();
            return tags.stream()
                    .anyMatch(tag -> tag.toLowerCase().contains(cuisineLower));
        } catch (Exception e) {
            logger.error("反序列化菜系标签失败", e);
            return false;
        }
    }

    /**
     * Entity转Model。
     */
    private Merchant entityToModel(MerchantEntity entity) {
        Merchant merchant = new Merchant();
        merchant.setId(entity.getId());
        merchant.setName(entity.getName());
        merchant.setPriceAvg(entity.getPriceAvg() != null ? entity.getPriceAvg() : 0.0);
        merchant.setLocation(entity.getLocation());
        merchant.setLat(entity.getLat());
        merchant.setLng(entity.getLng());
        merchant.setTasteRating(entity.getTasteRating() != null ? entity.getTasteRating() : 0.0);
        merchant.setServiceRating(entity.getServiceRating() != null ? entity.getServiceRating() : 0.0);
        merchant.setOpenHours(entity.getOpenHours());
        merchant.setHasPrivateRoom(entity.getHasPrivateRoom() != null && entity.getHasPrivateRoom());

        // 新增字段
        merchant.setSourceUrl(entity.getSourceUrl());
        merchant.setSourcePlatform(entity.getSourcePlatform());
        merchant.setSourceMerchantId(entity.getSourceMerchantId());
        merchant.setImageUrl(entity.getImageUrl());
        merchant.setDescription(entity.getDescription());

        // 反序列化菜系标签
        try {
            if (entity.getCuisineTagsJson() != null) {
                List<String> tags = objectMapper.readValue(
                        entity.getCuisineTagsJson(),
                        new TypeReference<List<String>>() {
                        });
                merchant.setCuisineTags(tags);
            }

            // 反序列化口味向量
            if (entity.getTasteVectorJson() != null) {
                com.example.teamdining.domain.user.model.TasteVector tasteVector = objectMapper.readValue(
                        entity.getTasteVectorJson(),
                        com.example.teamdining.domain.user.model.TasteVector.class);
                merchant.setTasteVector(tasteVector);
            }
        } catch (Exception e) {
            logger.error("反序列化商户数据失败", e);
            merchant.setCuisineTags(new ArrayList<>());
        }

        return merchant;
    }
}
