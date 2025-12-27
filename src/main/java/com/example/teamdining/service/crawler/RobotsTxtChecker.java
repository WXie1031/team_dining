package com.example.teamdining.service.crawler;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URL;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Robots.txt检查服务。
 * 检查目标网站是否允许爬取指定URL。
 */
@Service
public class RobotsTxtChecker {
    
    private static final Logger logger = LoggerFactory.getLogger(RobotsTxtChecker.class);
    
    // 缓存已解析的robots.txt
    private final ConcurrentHashMap<String, RobotsTxtRules> robotsCache = new ConcurrentHashMap<>();
    
    // 默认User-Agent
    private static final String DEFAULT_USER_AGENT = "TeamDiningBot/1.0";
    
    /**
     * 检查是否允许爬取指定URL
     */
    public boolean isAllowed(String url, String userAgent) {
        try {
            URL urlObj = new URL(url);
            String baseUrl = urlObj.getProtocol() + "://" + urlObj.getHost();
            
            // 获取或解析robots.txt
            RobotsTxtRules rules = robotsCache.computeIfAbsent(baseUrl, this::parseRobotsTxt);
            
            // 检查是否允许
            return rules.isAllowed(url, userAgent != null ? userAgent : DEFAULT_USER_AGENT);
            
        } catch (Exception e) {
            logger.warn("检查robots.txt失败，默认允许: {}", url, e);
            // 如果检查失败，默认允许（但记录警告）
            return true;
        }
    }
    
    /**
     * 解析robots.txt
     */
    private RobotsTxtRules parseRobotsTxt(String baseUrl) {
        try {
            String robotsUrl = baseUrl + "/robots.txt";
            logger.debug("解析robots.txt: {}", robotsUrl);
            
            Document doc = Jsoup.connect(robotsUrl)
                    .timeout(5000)
                    .ignoreContentType(true)
                    .get();
            
            String content = doc.text();
            return new RobotsTxtRules(content);
            
        } catch (IOException e) {
            logger.warn("无法获取robots.txt: {}", baseUrl, e);
            // 如果无法获取，返回允许所有访问的规则
            return new RobotsTxtRules("");
        }
    }
    
    /**
     * Robots.txt规则解析器
     */
    private static class RobotsTxtRules {
        private final Set<String> disallowedPaths = new HashSet<>();
        private final Set<String> allowedPaths = new HashSet<>();
        private final Set<String> userAgents = new HashSet<>();
        private String currentUserAgent = "*";
        
        public RobotsTxtRules(String content) {
            if (content == null || content.isEmpty()) {
                return;
            }
            
            String[] lines = content.split("\n");
            for (String line : lines) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                
                String[] parts = line.split(":", 2);
                if (parts.length != 2) {
                    continue;
                }
                
                String key = parts[0].trim().toLowerCase();
                String value = parts[1].trim();
                
                switch (key) {
                    case "user-agent":
                        currentUserAgent = value;
                        userAgents.add(value);
                        break;
                    case "disallow":
                        if (currentUserAgent.equals("*") || currentUserAgent.equals(DEFAULT_USER_AGENT)) {
                            disallowedPaths.add(value);
                        }
                        break;
                    case "allow":
                        if (currentUserAgent.equals("*") || currentUserAgent.equals(DEFAULT_USER_AGENT)) {
                            allowedPaths.add(value);
                        }
                        break;
                }
            }
        }
        
        public boolean isAllowed(String url, String userAgent) {
            try {
                URL urlObj = new URL(url);
                String path = urlObj.getPath();
                
                // 检查是否在允许列表中
                for (String allowedPath : allowedPaths) {
                    if (path.startsWith(allowedPath)) {
                        return true;
                    }
                }
                
                // 检查是否在禁止列表中
                for (String disallowedPath : disallowedPaths) {
                    if (disallowedPath.equals("/")) {
                        // 禁止所有
                        return false;
                    }
                    if (path.startsWith(disallowedPath)) {
                        return false;
                    }
                }
                
                // 默认允许
                return true;
                
            } catch (Exception e) {
                logger.warn("解析URL失败: {}", url, e);
                return true;
            }
        }
    }
}

