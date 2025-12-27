package com.example.teamdining.config;

import com.example.teamdining.service.InMemoryStore;
import com.example.teamdining.service.MerchantDataSource;
import com.example.teamdining.service.ScoringService;
import com.example.teamdining.service.UserFeatureDataSource;
import com.example.teamdining.service.DatabaseMerchantDataSource;
import com.example.teamdining.service.DatabaseUserFeatureDataSource;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableAsync
@EnableScheduling
public class AppConfig {
    
    /**
     * 数据源类型配置。
     * 可选值：
     * - "memory": 使用内存数据源（默认，用于开发和测试）
     * - "database": 使用数据库数据源（生产环境推荐）
     * - "crawler": 使用爬虫数据源（已废弃，请使用database）
     */
    @Value("${app.datasource.type:database}")
    private String dataSourceType;
    
    @Bean
    public InMemoryStore inMemoryStore() {
        return new InMemoryStore();
    }
    
    /**
     * 爬虫服务Bean。
     * 注意：MerchantCrawlerService 和 UserFeatureCrawlerService 已经在 domain.crawler.service 包下
     * 使用 @Service 注解自动注册，不需要在这里手动定义。
     */
    
    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }

    /**
     * 商户数据源Bean。
     * 根据配置选择使用内存数据源或数据库数据源。
     */
    @Bean
    public MerchantDataSource merchantDataSource(
            InMemoryStore inMemoryStore,
            DatabaseMerchantDataSource databaseMerchantDataSource
    ) {
        if ("database".equalsIgnoreCase(dataSourceType)) {
            return databaseMerchantDataSource;
        } else {
            // 默认使用内存数据源（兼容旧配置）
            return inMemoryStore;
        }
    }

    /**
     * 用户特征数据源Bean。
     * 根据配置选择使用内存数据源或数据库数据源。
     */
    @Bean
    public UserFeatureDataSource userFeatureDataSource(
            InMemoryStore inMemoryStore,
            DatabaseUserFeatureDataSource databaseUserFeatureDataSource
    ) {
        if ("database".equalsIgnoreCase(dataSourceType)) {
            return databaseUserFeatureDataSource;
        } else {
            // 默认使用内存数据源（兼容旧配置）
            return inMemoryStore;
        }
    }

    @Bean
    public ScoringService scoringService() {
        return new ScoringService();
    }
}

