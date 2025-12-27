package com.example.teamdining.service.crawler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Cookie管理器。
 * 管理爬虫使用的Cookie，支持自动刷新和过期检查。
 */
@Service
public class CookieManager {
    
    private static final Logger logger = LoggerFactory.getLogger(CookieManager.class);
    
    @Value("${app.crawler.meituan.user.cookie:}")
    private String meituanCookie;
    
    @Value("${app.crawler.cookie.refresh-interval-hours:24}")
    private int refreshIntervalHours;
    
    private LocalDateTime lastRefreshTime;
    private String cachedCookie;
    
    /**
     * 获取有效的Cookie
     */
    public String getValidCookie() {
        // 检查Cookie是否过期
        if (isCookieExpired()) {
            logger.warn("Cookie可能已过期，建议手动更新");
            // 这里可以添加自动刷新逻辑（如果支持）
        }
        
        return StringUtils.hasText(meituanCookie) ? meituanCookie : cachedCookie;
    }
    
    /**
     * 检查Cookie是否过期
     */
    private boolean isCookieExpired() {
        if (lastRefreshTime == null) {
            lastRefreshTime = LocalDateTime.now();
            return false;
        }
        
        return LocalDateTime.now().isAfter(lastRefreshTime.plusHours(refreshIntervalHours));
    }
    
    /**
     * 更新Cookie
     */
    public void updateCookie(String newCookie) {
        this.meituanCookie = newCookie;
        this.cachedCookie = newCookie;
        this.lastRefreshTime = LocalDateTime.now();
        logger.info("Cookie已更新");
    }
    
    /**
     * 解析Cookie字符串为Map
     */
    public Map<String, String> parseCookies(String cookieString) {
        Map<String, String> cookies = new HashMap<>();
        if (cookieString == null || cookieString.isEmpty()) {
            return cookies;
        }
        
        String[] pairs = cookieString.split(";");
        for (String pair : pairs) {
            String[] keyValue = pair.trim().split("=", 2);
            if (keyValue.length == 2) {
                cookies.put(keyValue[0].trim(), keyValue[1].trim());
            }
        }
        
        return cookies;
    }
    
    /**
     * 检查Cookie中是否包含关键字段
     */
    public boolean isValidCookie(String cookie) {
        if (cookie == null || cookie.isEmpty()) {
            return false;
        }
        
        // 检查是否包含常见的认证字段
        String lowerCookie = cookie.toLowerCase();
        return lowerCookie.contains("session") || 
               lowerCookie.contains("token") || 
               lowerCookie.contains("auth");
    }
}

