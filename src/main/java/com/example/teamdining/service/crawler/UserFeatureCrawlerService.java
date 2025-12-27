package com.example.teamdining.service.crawler;

import com.example.teamdining.domain.user.model.UserFeature;
import com.example.teamdining.domain.user.model.VisitRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 用户特征数据爬虫服务。
 * 从公开的用户画像平台或社交平台爬取用户特征信息。
 * 
 * 注意：此实现为示例，实际使用时需要：
 * 1. 遵守目标网站的 robots.txt 和使用条款
 * 2. 遵守用户隐私保护相关法律法规
 * 3. 添加适当的请求头、User-Agent、Cookie 等
 * 4. 实现请求频率限制和错误重试机制
 * 5. 处理反爬虫机制
 */
public class UserFeatureCrawlerService {
    
    private static final Logger logger = LoggerFactory.getLogger(UserFeatureCrawlerService.class);
    
    /**
     * 根据用户ID爬取用户特征。
     * 
     * @param userId 用户ID
     * @return 用户特征，如果爬取失败返回null
     */
    public UserFeature crawlUserFeature(String userId) {
        try {
            logger.info("开始爬取用户特征，userId: {}", userId);
            
            // 构建用户详情页URL（示例）
            String userUrl = buildUserUrl(userId);
            
            // 发送HTTP请求
            Document doc = fetchDocument(userUrl);
            
            // 解析用户特征
            UserFeature feature = parseUserFeature(doc, userId);
            
            if (feature != null) {
                logger.info("成功爬取用户特征，userId: {}", userId);
            } else {
                logger.warn("未能解析用户特征，userId: {}", userId);
            }
            
            return feature;
            
        } catch (Exception e) {
            logger.error("爬取用户特征失败，userId: {}", userId, e);
            return null;
        }
    }
    
    /**
     * 批量爬取用户特征。
     */
    public List<UserFeature> crawlUserFeatures(List<String> userIds) {
        List<UserFeature> features = new ArrayList<>();
        
        for (String userId : userIds) {
            UserFeature feature = crawlUserFeature(userId);
            if (feature != null) {
                features.add(feature);
            }
            
            // 添加延迟，避免请求过快
            try {
                Thread.sleep(1000); // 1秒延迟
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        
        return features;
    }
    
    /**
     * 构建用户详情页URL。
     */
    private String buildUserUrl(String userId) {
        // 示例URL格式，需要根据实际平台调整
        // 这里假设是从某个用户画像平台或社交平台获取
        return "https://example-platform.com/user/" + userId;
    }
    
    /**
     * 发送HTTP请求获取HTML文档。
     */
    private Document fetchDocument(String url) throws IOException {
        return Jsoup.connect(url)
                .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "zh-CN,zh;q=0.9")
                .timeout(10000)
                .get();
    }
    
    /**
     * 解析用户特征。
     */
    private UserFeature parseUserFeature(Document doc, String userId) {
        try {
            UserFeature feature = new UserFeature();
            feature.setUserId(userId);
            
            // 解析用户名称
            Element nameElement = doc.selectFirst(".user-name, .profile-name");
            if (nameElement != null) {
                // 可以设置名称，但UserFeature模型中没有name字段，这里跳过
            }
            
            // 解析口味偏好
            Elements cuisineElements = doc.select(".cuisine-prefs .tag, .favorite-cuisines .tag");
            List<String> cuisinePrefs = new ArrayList<>();
            for (Element el : cuisineElements) {
                String cuisine = el.text().trim();
                if (!cuisine.isEmpty()) {
                    cuisinePrefs.add(cuisine);
                }
            }
            if (!cuisinePrefs.isEmpty()) {
                feature.setCuisinePrefs(cuisinePrefs);
            }
            
            // 解析口味特征（辣/甜/咸）
            Element tasteElement = doc.selectFirst(".taste-profile, .taste-preference");
            if (tasteElement != null) {
                String tasteText = tasteElement.text().toLowerCase();
                if (tasteText.contains("辣") || tasteText.contains("spicy")) {
                    feature.setTasteProfile("spicy");
                } else if (tasteText.contains("甜") || tasteText.contains("sweet")) {
                    feature.setTasteProfile("sweet");
                } else if (tasteText.contains("咸") || tasteText.contains("salty")) {
                    feature.setTasteProfile("salty");
                } else {
                    feature.setTasteProfile("mild");
                }
            }
            
            // 解析平均消费
            Element spendElement = doc.selectFirst(".avg-spend, .average-spending");
            if (spendElement != null) {
                try {
                    String spendText = spendElement.text().trim();
                    double avgSpend = parseSpend(spendText);
                    feature.setAvgSpend(avgSpend);
                } catch (Exception e) {
                    logger.debug("解析平均消费失败", e);
                }
            }
            
            // 解析位置信息
            Element locationElement = doc.selectFirst(".location, .address, .city");
            if (locationElement != null) {
                feature.setLocation(locationElement.text().trim());
            }
            
            // 解析经纬度
            parseUserCoordinates(doc, feature);
            
            // 解析最近访问记录
            List<VisitRecord> visits = parseVisitRecords(doc);
            if (!visits.isEmpty()) {
                feature.setRecentVisits(visits);
            }
            
            return feature;
            
        } catch (Exception e) {
            logger.error("解析用户特征失败", e);
            return null;
        }
    }
    
    /**
     * 解析用户坐标。
     */
    private void parseUserCoordinates(Document doc, UserFeature feature) {
        // 尝试从data属性中提取
        Element locationElement = doc.selectFirst(".location-data, [data-lat]");
        if (locationElement != null) {
            String latStr = locationElement.attr("data-lat");
            String lngStr = locationElement.attr("data-lng");
            
            if (latStr != null && lngStr != null) {
                try {
                    feature.setHomeLat(Double.parseDouble(latStr));
                    feature.setHomeLng(Double.parseDouble(lngStr));
                } catch (Exception e) {
                    logger.debug("解析用户坐标失败", e);
                }
            }
        }
        
        // 如果没有找到，尝试从JavaScript变量中提取
        // 这里可以添加更复杂的解析逻辑
    }
    
    /**
     * 解析访问记录。
     */
    private List<VisitRecord> parseVisitRecords(Document doc) {
        List<VisitRecord> visits = new ArrayList<>();
        
        try {
            Elements visitElements = doc.select(".visit-record, .recent-visits .item");
            
            for (Element el : visitElements) {
                VisitRecord record = parseVisitRecord(el);
                if (record != null) {
                    visits.add(record);
                }
            }
            
        } catch (Exception e) {
            logger.debug("解析访问记录失败", e);
        }
        
        return visits;
    }
    
    /**
     * 解析单条访问记录。
     */
    private VisitRecord parseVisitRecord(Element element) {
        try {
            // 解析商户ID
            Element merchantLink = element.selectFirst("a");
            String merchantId = null;
            if (merchantLink != null) {
                String href = merchantLink.attr("href");
                merchantId = extractMerchantIdFromUrl(href);
            }
            
            if (merchantId == null) {
                return null;
            }
            
            // 解析访问时间
            Element timeElement = element.selectFirst(".visit-time, .time");
            Instant visitTime = Instant.now().minusSeconds(86400 * 7); // 默认7天前
            if (timeElement != null) {
                visitTime = parseTime(timeElement.text());
            }
            
            return new VisitRecord(merchantId, visitTime);
            
        } catch (Exception e) {
            logger.debug("解析访问记录元素失败", e);
            return null;
        }
    }
    
    /**
     * 解析消费金额。
     */
    private double parseSpend(String spendText) {
        Pattern pattern = Pattern.compile("(\\d+)");
        Matcher matcher = pattern.matcher(spendText);
        if (matcher.find()) {
            return Double.parseDouble(matcher.group(1));
        }
        return 0.0;
    }
    
    /**
     * 解析时间文本。
     */
    private Instant parseTime(String timeText) {
        // 简化实现，实际需要更复杂的时间解析逻辑
        // 这里假设时间文本包含天数，如 "3天前"、"1周前"
        Pattern pattern = Pattern.compile("(\\d+)");
        Matcher matcher = pattern.matcher(timeText);
        if (matcher.find()) {
            int days = Integer.parseInt(matcher.group(1));
            return Instant.now().minusSeconds(86400L * days);
        }
        return Instant.now();
    }
    
    /**
     * 从URL中提取商户ID。
     */
    private String extractMerchantIdFromUrl(String url) {
        if (url == null || url.isEmpty()) {
            return null;
        }
        Pattern pattern = Pattern.compile("/shop/(\\d+)");
        Matcher matcher = pattern.matcher(url);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }
}

