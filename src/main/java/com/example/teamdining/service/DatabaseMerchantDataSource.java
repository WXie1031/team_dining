package com.example.teamdining.service;

import com.example.teamdining.domain.merchant.model.Merchant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 基于数据库的商户数据源实现。
 * 支持Redis缓存。
 */
@Component
public class DatabaseMerchantDataSource implements MerchantDataSource {
    
    private static final Logger logger = LoggerFactory.getLogger(DatabaseMerchantDataSource.class);
    
    private final MerchantService merchantService;
    private final CacheService cacheService;
    
    public DatabaseMerchantDataSource(MerchantService merchantService, CacheService cacheService) {
        this.merchantService = merchantService;
        this.cacheService = cacheService;
    }
    
    @Override
    public List<Merchant> listMerchants() {
        // 返回所有商户（不分页，用于兼容接口）
        return merchantService.getMerchantsByIds(null);
    }
    
    @Override
    public List<Merchant> listMerchantsByIds(List<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return merchantService.getMerchantsByIds(null);
        }
        
        // 先尝试从缓存获取
        List<Merchant> merchants = ids.stream()
                .map(merchantId -> {
                    Merchant cached = cacheService.getMerchant(merchantId);
                    if (cached != null) {
                        logger.debug("从缓存获取商户，merchantId: {}", merchantId);
                        return cached;
                    }
                    return null;
                })
                .filter(m -> m != null)
                .collect(Collectors.toList());
        
        // 找出缓存中没有的商户ID
        List<String> missingIds = ids.stream()
                .filter(id -> merchants.stream().noneMatch(m -> m.getId().equals(id)))
                .collect(Collectors.toList());
        
        // 从数据库查询缺失的商户
        if (!missingIds.isEmpty()) {
            List<Merchant> dbMerchants = merchantService.getMerchantsByIds(missingIds);
            // 写入缓存
            for (Merchant merchant : dbMerchants) {
                cacheService.cacheMerchant(merchant.getId(), merchant);
            }
            merchants.addAll(dbMerchants);
        }
        
        return merchants;
    }
}

