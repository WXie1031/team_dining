package com.example.teamdining.service;

import com.example.teamdining.domain.merchant.model.Merchant;
import com.example.teamdining.domain.crawler.service.MerchantCrawlerService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 基于爬虫的商户数据源实现。
 * 从公开平台爬取真实商户数据。
 */
public class CrawlerMerchantDataSource implements MerchantDataSource {
    
    private static final Logger logger = LoggerFactory.getLogger(CrawlerMerchantDataSource.class);
    
    private final MerchantCrawlerService crawlerService;
    
    // 缓存已爬取的商户数据，避免重复爬取
    private final Map<String, Merchant> merchantCache = new ConcurrentHashMap<>();
    
    // 缓存城市+菜系的商户列表
    private final Map<String, List<Merchant>> listCache = new ConcurrentHashMap<>();
    
    public CrawlerMerchantDataSource(MerchantCrawlerService crawlerService) {
        this.crawlerService = crawlerService;
    }
    
    @Override
    public List<Merchant> listMerchants() {
        // 默认爬取上海的商户（可以根据配置调整）
        return listMerchants("上海", null);
    }
    
    /**
     * 根据城市和菜系获取商户列表。
     */
    public List<Merchant> listMerchants(String city, String cuisine) {
        String cacheKey = buildCacheKey(city, cuisine);
        
        // 检查缓存
        if (listCache.containsKey(cacheKey)) {
            logger.debug("从缓存获取商户列表，key: {}", cacheKey);
            return new ArrayList<>(listCache.get(cacheKey));
        }
        
        // 爬取数据
        logger.info("开始爬取商户列表，city: {}, cuisine: {}", city, cuisine);
        List<Merchant> merchants = crawlerService.crawlMerchants(city, cuisine, 100);
        
        // 更新缓存
        for (Merchant merchant : merchants) {
            if (merchant.getId() != null) {
                merchantCache.put(merchant.getId(), merchant);
            }
        }
        listCache.put(cacheKey, new ArrayList<>(merchants));
        
        logger.info("成功获取 {} 个商户", merchants.size());
        return merchants;
    }
    
    @Override
    public List<Merchant> listMerchantsByIds(List<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return listMerchants();
        }
        
        List<Merchant> result = new ArrayList<>();
        List<String> missingIds = new ArrayList<>();
        
        // 先从缓存获取
        for (String id : ids) {
            Merchant merchant = merchantCache.get(id);
            if (merchant != null) {
                result.add(merchant);
            } else {
                missingIds.add(id);
            }
        }
        
        // 对于缓存中没有的，尝试爬取详情
        for (String id : missingIds) {
            logger.info("爬取商户详情，id: {}", id);
            Merchant merchant = crawlerService.crawlMerchantDetail(id);
            if (merchant != null) {
                merchantCache.put(id, merchant);
                result.add(merchant);
            }
        }
        
        return result;
    }
    
    /**
     * 构建缓存键。
     */
    private String buildCacheKey(String city, String cuisine) {
        return (city != null ? city : "default") + "_" + (cuisine != null ? cuisine : "all");
    }
    
    /**
     * 清除缓存。
     */
    public void clearCache() {
        merchantCache.clear();
        listCache.clear();
        logger.info("已清除商户数据缓存");
    }
}

