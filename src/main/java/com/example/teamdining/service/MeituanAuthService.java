package com.example.teamdining.service;

import com.example.teamdining.domain.user.entity.UserEntity;
import com.example.teamdining.domain.user.repository.UserRepository;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * 美团授权服务。
 * 处理美团账号授权、用户信息提取等。
 */
@Service
public class MeituanAuthService {
    
    private static final Logger logger = LoggerFactory.getLogger(MeituanAuthService.class);
    
    private final UserRepository userRepository;
    
    public MeituanAuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }
    
    /**
     * 从Cookie中提取用户信息。
     * 通过访问美团用户页面获取用户名、头像等信息。
     * 
     * @param cookie 美团Cookie
     * @return 用户信息（用户名、头像、美团用户ID等）
     */
    public MeituanUserInfo extractUserInfoFromCookie(String cookie) {
        if (!StringUtils.hasText(cookie)) {
            logger.warn("Cookie为空，无法提取用户信息");
            return null;
        }
        
        try {
            // 访问美团用户中心页面
            Document doc = Jsoup.connect("https://www.meituan.com/account/")
                    .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                    .header("Cookie", cookie)
                    .timeout(10000)
                    .get();
            
            // 解析用户信息（这里需要根据实际页面结构调整选择器）
            MeituanUserInfo userInfo = new MeituanUserInfo();
            
            // 尝试从页面中提取用户名
            // 注意：实际选择器需要根据美团页面结构调整
            String username = extractUsername(doc);
            String avatarUrl = extractAvatarUrl(doc);
            String meituanUserId = extractMeituanUserId(doc, cookie);
            
            userInfo.setUsername(username != null ? username : "美团用户_" + UUID.randomUUID().toString().substring(0, 8));
            userInfo.setAvatarUrl(avatarUrl);
            userInfo.setMeituanUserId(meituanUserId);
            userInfo.setCookie(cookie);
            
            logger.info("成功提取用户信息，用户名: {}, 美团ID: {}", username, meituanUserId);
            
            return userInfo;
            
        } catch (IOException e) {
            logger.error("提取用户信息失败", e);
            // 如果无法访问，返回模拟信息（用于开发测试）
            return createMockUserInfo(cookie);
        }
    }
    
    /**
     * 创建或查找用户。
     * 如果用户已存在（通过美团用户ID），则返回现有用户；否则创建新用户。
     * 
     * @param userInfo 美团用户信息
     * @return 用户实体
     */
    public UserEntity createOrFindUser(MeituanUserInfo userInfo) {
        if (userInfo == null || !StringUtils.hasText(userInfo.getMeituanUserId())) {
            logger.warn("用户信息无效，无法创建用户");
            return null;
        }
        
        // 先通过美团用户ID查找
        Optional<UserEntity> existingUser = userRepository.findByMeituanUserId(userInfo.getMeituanUserId());
        
        if (existingUser.isPresent()) {
            UserEntity user = existingUser.get();
            // 更新授权状态和Cookie
            user.setMeituanAuthorized(true);
            user.setMeituanCookie(userInfo.getCookie());
            // 更新用户名和头像（如果变化）
            if (StringUtils.hasText(userInfo.getUsername())) {
                user.setUsername(userInfo.getUsername());
            }
            if (StringUtils.hasText(userInfo.getAvatarUrl())) {
                user.setAvatarUrl(userInfo.getAvatarUrl());
            }
            userRepository.save(user);
            logger.info("找到现有用户，userId: {}, 用户名: {}", user.getUserId(), user.getUsername());
            return user;
        }
        
        // 创建新用户
        UserEntity newUser = new UserEntity();
        newUser.setUserId(UUID.randomUUID().toString());
        newUser.setUsername(userInfo.getUsername());
        newUser.setAvatarUrl(userInfo.getAvatarUrl());
        newUser.setMeituanUserId(userInfo.getMeituanUserId());
        newUser.setMeituanAuthorized(true);
        newUser.setMeituanCookie(userInfo.getCookie());
        newUser.setOrderCrawlConsent(false); // 默认未同意
        
        userRepository.save(newUser);
        logger.info("创建新用户，userId: {}, 用户名: {}", newUser.getUserId(), newUser.getUsername());
        
        return newUser;
    }
    
    /**
     * 从页面中提取用户名（需要根据实际页面结构调整）
     */
    private String extractUsername(Document doc) {
        // 尝试多种可能的选择器
        String[] selectors = {
            ".user-name",
            ".username",
            "[data-username]",
            ".account-name"
        };
        
        for (String selector : selectors) {
            org.jsoup.nodes.Element element = doc.selectFirst(selector);
            if (element != null) {
                String text = element.text();
                if (StringUtils.hasText(text)) {
                    return text.trim();
                }
            }
        }
        
        return null;
    }
    
    /**
     * 从页面中提取头像URL
     */
    private String extractAvatarUrl(Document doc) {
        String[] selectors = {
            ".user-avatar img",
            ".avatar img",
            "[data-avatar]"
        };
        
        for (String selector : selectors) {
            org.jsoup.nodes.Element element = doc.selectFirst(selector);
            if (element != null) {
                String src = element.attr("src");
                if (StringUtils.hasText(src)) {
                    return src.trim();
                }
            }
        }
        
        return null;
    }
    
    /**
     * 从Cookie中提取美团用户ID
     */
    private String extractMeituanUserId(Document doc, String cookie) {
        // 尝试从Cookie中提取用户ID
        if (StringUtils.hasText(cookie)) {
            String[] pairs = cookie.split(";");
            for (String pair : pairs) {
                String[] kv = pair.trim().split("=");
                if (kv.length == 2) {
                    String key = kv[0].trim().toLowerCase();
                    if (key.contains("userid") || key.contains("user_id") || key.contains("uid")) {
                        return kv[1].trim();
                    }
                }
            }
        }
        
        // 如果无法从Cookie提取，生成一个基于用户名的ID
        String username = extractUsername(doc);
        if (StringUtils.hasText(username)) {
            return "mt_" + username.hashCode();
        }
        
        return UUID.randomUUID().toString();
    }
    
    /**
     * 创建模拟用户信息（用于开发测试）
     */
    private MeituanUserInfo createMockUserInfo(String cookie) {
        MeituanUserInfo userInfo = new MeituanUserInfo();
        userInfo.setUsername("美团用户_" + UUID.randomUUID().toString().substring(0, 8));
        userInfo.setAvatarUrl("https://via.placeholder.com/100");
        userInfo.setMeituanUserId("mt_" + UUID.randomUUID().toString());
        userInfo.setCookie(cookie);
        return userInfo;
    }
    
    /**
     * 美团用户信息
     */
    public static class MeituanUserInfo {
        private String username;
        private String avatarUrl;
        private String meituanUserId;
        private String cookie;
        
        public String getUsername() {
            return username;
        }
        
        public void setUsername(String username) {
            this.username = username;
        }
        
        public String getAvatarUrl() {
            return avatarUrl;
        }
        
        public void setAvatarUrl(String avatarUrl) {
            this.avatarUrl = avatarUrl;
        }
        
        public String getMeituanUserId() {
            return meituanUserId;
        }
        
        public void setMeituanUserId(String meituanUserId) {
            this.meituanUserId = meituanUserId;
        }
        
        public String getCookie() {
            return cookie;
        }
        
        public void setCookie(String cookie) {
            this.cookie = cookie;
        }
    }
}

