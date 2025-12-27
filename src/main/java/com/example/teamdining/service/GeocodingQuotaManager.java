package com.example.teamdining.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * 地理编码配额管理器。
 * 管理地理编码API的调用配额，防止超限。
 */
@Service
public class GeocodingQuotaManager {
    
    private static final Logger logger = LoggerFactory.getLogger(GeocodingQuotaManager.class);
    
    @Value("${app.geocoding.quota.max-daily:300000}")
    private int maxDailyQuota;
    
    @Value("${app.geocoding.quota.warning-threshold:0.8}")
    private double warningThreshold;
    
    private final AtomicInteger dailyCount = new AtomicInteger(0);
    private final AtomicInteger totalCount = new AtomicInteger(0);
    
    /**
     * 检查是否可以发起请求
     */
    public boolean canMakeRequest() {
        return dailyCount.get() < maxDailyQuota;
    }
    
    /**
     * 记录一次API调用
     */
    public void recordRequest() {
        int count = dailyCount.incrementAndGet();
        totalCount.incrementAndGet();
        
        // 检查是否接近配额限制
        double usageRate = (double) count / maxDailyQuota;
        if (usageRate >= warningThreshold) {
            logger.warn("地理编码API配额使用率: {:.2f}% ({}/{})", 
                    usageRate * 100, count, maxDailyQuota);
        }
        
        // 如果超过配额，记录错误
        if (count >= maxDailyQuota) {
            logger.error("地理编码API配额已用完！今日已调用: {}", count);
        }
    }
    
    /**
     * 获取今日已使用配额
     */
    public int getDailyUsage() {
        return dailyCount.get();
    }
    
    /**
     * 获取剩余配额
     */
    public int getRemainingQuota() {
        return Math.max(0, maxDailyQuota - dailyCount.get());
    }
    
    /**
     * 获取配额使用率
     */
    public double getUsageRate() {
        if (maxDailyQuota == 0) {
            return 0.0;
        }
        return (double) dailyCount.get() / maxDailyQuota;
    }
    
    /**
     * 每天0点重置计数器
     */
    @Scheduled(cron = "0 0 0 * * ?")
    public void resetDailyCount() {
        int previousCount = dailyCount.getAndSet(0);
        logger.info("地理编码API配额已重置，昨日使用: {}", previousCount);
    }
    
    /**
     * 获取总调用次数
     */
    public int getTotalCount() {
        return totalCount.get();
    }
}

