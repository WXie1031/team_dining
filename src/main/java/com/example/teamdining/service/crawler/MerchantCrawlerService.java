package com.example.teamdining.service.crawler;

import com.example.teamdining.domain.merchant.model.Merchant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 商户数据爬虫服务。
 * 从公开的餐饮平台（如大众点评、美团等）爬取商户信息。
 * 
 * 注意：此实现为示例，实际使用时需要：
 * 1. 遵守目标网站的 robots.txt 和使用条款
 * 2. 添加适当的请求头、User-Agent、Cookie 等
 * 3. 实现请求频率限制和错误重试机制
 * 4. 处理反爬虫机制（验证码、IP封禁等）
 */
public class MerchantCrawlerService {
    
    private static final Logger logger = LoggerFactory.getLogger(MerchantCrawlerService.class);
    
    /**
     * 从指定城市爬取商户列表。
     * 
     * @param city 城市名称，如 "上海"、"北京"
     * @param cuisine 菜系过滤，可选
     * @param maxResults 最大返回数量
     * @return 商户列表
     */
    public List<Merchant> crawlMerchants(String city, String cuisine, int maxResults) {
        List<Merchant> merchants = new ArrayList<>();
        
        try {
            // 示例：从大众点评爬取（需要根据实际网站结构调整）
            // 这里提供一个通用的爬取框架
            
            // 构建搜索URL（示例，实际需要根据目标网站调整）
            String searchUrl = buildSearchUrl(city, cuisine);
            logger.info("开始爬取商户数据，URL: {}", searchUrl);
            
            // 发送HTTP请求（需要添加适当的请求头）
            Document doc = fetchDocument(searchUrl);
            
            // 解析HTML，提取商户信息
            merchants = parseMerchants(doc, maxResults);
            
            logger.info("成功爬取 {} 个商户", merchants.size());
            
        } catch (Exception e) {
            logger.error("爬取商户数据失败", e);
            // 返回空列表，避免影响系统运行
        }
        
        return merchants;
    }
    
    /**
     * 根据商户ID爬取详细信息。
     */
    public Merchant crawlMerchantDetail(String merchantId) {
        try {
            String detailUrl = buildDetailUrl(merchantId);
            Document doc = fetchDocument(detailUrl);
            return parseMerchantDetail(doc, merchantId);
        } catch (Exception e) {
            logger.error("爬取商户详情失败: {}", merchantId, e);
            return null;
        }
    }
    
    /**
     * 构建搜索URL。
     * 注意：这里提供示例框架，实际需要根据目标网站调整
     */
    private String buildSearchUrl(String city, String cuisine) {
        // 示例：大众点评搜索URL格式
        // 实际使用时需要根据目标网站的实际URL格式调整
        StringBuilder url = new StringBuilder("https://www.dianping.com/search/keyword/");
        if (city != null) {
            url.append(city);
        }
        if (cuisine != null) {
            url.append("/").append(cuisine);
        }
        return url.toString();
    }
    
    /**
     * 构建详情页URL。
     */
    private String buildDetailUrl(String merchantId) {
        // 示例URL格式，需要根据实际网站调整
        return "https://www.dianping.com/shop/" + merchantId;
    }
    
    /**
     * 发送HTTP请求获取HTML文档。
     */
    private Document fetchDocument(String url) throws IOException {
        // 添加适当的请求头，模拟浏览器访问
        return Jsoup.connect(url)
                .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "zh-CN,zh;q=0.9")
                .timeout(10000)
                .get();
    }
    
    /**
     * 解析HTML，提取商户列表。
     * 注意：选择器需要根据实际网站HTML结构调整
     */
    private List<Merchant> parseMerchants(Document doc, int maxResults) {
        List<Merchant> merchants = new ArrayList<>();
        
        try {
            // 示例选择器，需要根据实际网站调整
            // 这里使用通用的选择器示例
            Elements merchantElements = doc.select(".shop-list .shop-item");
            
            int count = 0;
            for (Element element : merchantElements) {
                if (count >= maxResults) {
                    break;
                }
                
                Merchant merchant = parseMerchantElement(element);
                if (merchant != null) {
                    merchants.add(merchant);
                    count++;
                }
            }
            
        } catch (Exception e) {
            logger.error("解析商户列表失败", e);
        }
        
        return merchants;
    }
    
    /**
     * 解析单个商户元素。
     */
    private Merchant parseMerchantElement(Element element) {
        try {
            Merchant merchant = new Merchant();
            
            // 解析商户名称
            Element nameElement = element.selectFirst(".shop-name, .name");
            if (nameElement != null) {
                merchant.setName(nameElement.text().trim());
            }
            
            // 解析商户ID（从链接中提取）
            Element linkElement = element.selectFirst("a");
            if (linkElement != null) {
                String href = linkElement.attr("href");
                String id = extractIdFromUrl(href);
                if (id != null) {
                    merchant.setId(id);
                }
            }
            
            // 解析评分
            Element ratingElement = element.selectFirst(".rating, .score");
            if (ratingElement != null) {
                try {
                    String ratingText = ratingElement.text().trim();
                    double rating = parseRating(ratingText);
                    merchant.setTasteRating(rating);
                    merchant.setServiceRating(rating); // 如果没有单独的服务评分，使用相同值
                } catch (Exception e) {
                    logger.debug("解析评分失败", e);
                }
            }
            
            // 解析均价
            Element priceElement = element.selectFirst(".price, .avg-price");
            if (priceElement != null) {
                try {
                    String priceText = priceElement.text().trim();
                    double price = parsePrice(priceText);
                    merchant.setPriceAvg(price);
                } catch (Exception e) {
                    logger.debug("解析价格失败", e);
                }
            }
            
            // 解析菜系标签
            Elements cuisineElements = element.select(".cuisine, .tag");
            List<String> cuisines = new ArrayList<>();
            for (Element cuisineEl : cuisineElements) {
                String cuisine = cuisineEl.text().trim();
                if (!cuisine.isEmpty()) {
                    cuisines.add(cuisine);
                }
            }
            merchant.setCuisineTags(cuisines);
            
            // 解析位置信息
            Element locationElement = element.selectFirst(".location, .address");
            if (locationElement != null) {
                merchant.setLocation(locationElement.text().trim());
            }
            
            // 解析经纬度（如果页面中有）
            parseCoordinates(element, merchant);
            
            // 解析营业时间
            Element hoursElement = element.selectFirst(".hours, .open-time");
            if (hoursElement != null) {
                merchant.setOpenHours(hoursElement.text().trim());
            }
            
            // 解析是否有包间
            Element roomElement = element.selectFirst(".private-room");
            if (roomElement != null) {
                merchant.setHasPrivateRoom(true);
            }
            
            return merchant;
            
        } catch (Exception e) {
            logger.error("解析商户元素失败", e);
            return null;
        }
    }
    
    /**
     * 解析商户详情页。
     */
    private Merchant parseMerchantDetail(Document doc, String merchantId) {
        Merchant merchant = new Merchant();
        merchant.setId(merchantId);
        
        try {
            // 解析详细信息
            Element nameElement = doc.selectFirst("h1, .shop-name");
            if (nameElement != null) {
                merchant.setName(nameElement.text().trim());
            }
            
            // 解析更多详细信息...
            // 这里可以补充更详细的解析逻辑
            
        } catch (Exception e) {
            logger.error("解析商户详情失败", e);
        }
        
        return merchant;
    }
    
    /**
     * 从URL中提取商户ID。
     */
    private String extractIdFromUrl(String url) {
        if (url == null || url.isEmpty()) {
            return null;
        }
        // 示例：从 /shop/123456 中提取 123456
        Pattern pattern = Pattern.compile("/shop/(\\d+)");
        Matcher matcher = pattern.matcher(url);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }
    
    /**
     * 解析评分文本。
     */
    private double parseRating(String ratingText) {
        // 提取数字，如 "4.5分" -> 4.5
        Pattern pattern = Pattern.compile("(\\d+\\.?\\d*)");
        Matcher matcher = pattern.matcher(ratingText);
        if (matcher.find()) {
            return Double.parseDouble(matcher.group(1));
        }
        return 0.0;
    }
    
    /**
     * 解析价格文本。
     */
    private double parsePrice(String priceText) {
        // 提取数字，如 "人均¥120" -> 120
        Pattern pattern = Pattern.compile("(\\d+)");
        Matcher matcher = pattern.matcher(priceText);
        if (matcher.find()) {
            return Double.parseDouble(matcher.group(1));
        }
        return 0.0;
    }
    
    /**
     * 解析经纬度坐标。
     */
    private void parseCoordinates(Element element, Merchant merchant) {
        // 尝试从data属性或JavaScript变量中提取坐标
        String latStr = element.attr("data-lat");
        String lngStr = element.attr("data-lng");
        
        if (latStr != null && lngStr != null) {
            try {
                merchant.setLat(Double.parseDouble(latStr));
                merchant.setLng(Double.parseDouble(lngStr));
            } catch (Exception e) {
                logger.debug("解析坐标失败", e);
            }
        }
    }
}

