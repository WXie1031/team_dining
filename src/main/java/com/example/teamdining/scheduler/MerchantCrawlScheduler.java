package com.example.teamdining.scheduler;

import com.example.teamdining.service.MerchantService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 商户数据爬虫定时任务。
 * 每天定时更新商户数据。
 */
@Component
public class MerchantCrawlScheduler {
    
    private static final Logger logger = LoggerFactory.getLogger(MerchantCrawlScheduler.class);
    
    private final MerchantService merchantService;
    
    @Value("${app.crawler.merchant.enabled:true}")
    private boolean crawlerEnabled;
    
    public MerchantCrawlScheduler(MerchantService merchantService) {
        this.merchantService = merchantService;
    }
    
    /**
     * 定时更新商户数据。
     * 默认每天凌晨2点执行。
     * 可通过 app.crawler.merchant.schedule-cron 配置修改执行时间。
     */
    @Scheduled(cron = "${app.crawler.merchant.schedule-cron:0 0 2 * * ?}")
    public void scheduledUpdateMerchants() {
        if (!crawlerEnabled) {
            logger.debug("商户爬虫已禁用，跳过定时任务");
            return;
        }
        
        logger.info("开始执行定时更新商户数据任务");
        try {
            merchantService.scheduledUpdateMerchants();
            logger.info("定时更新商户数据任务完成");
        } catch (Exception e) {
            logger.error("定时更新商户数据任务失败", e);
        }
    }
}

