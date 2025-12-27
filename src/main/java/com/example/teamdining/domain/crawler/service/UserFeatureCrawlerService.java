package com.example.teamdining.domain.crawler.service;

import com.example.teamdining.domain.merchant.model.Merchant;
import com.example.teamdining.domain.user.model.UserFeature;
import com.example.teamdining.domain.user.model.TasteVector;
import com.example.teamdining.domain.user.model.VisitRecord;
import com.example.teamdining.service.CacheService;
import com.example.teamdining.service.MerchantService;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 用户特征爬虫服务。
 * 模拟从外部数据源爬取用户的消费偏好和行为数据。
 */
@Service
public class UserFeatureCrawlerService {
    
    private static final Logger logger = LoggerFactory.getLogger(UserFeatureCrawlerService.class);
    
    private final Random random = new Random();
    private final CacheService cacheService;
    private final MerchantService merchantService;
    private final MerchantCrawlerService merchantCrawlerService;
    
    @Value("${app.crawler.meituan.user.cookie:}")
    private String meituanCookie;
    
    @Value("${app.crawler.meituan.user.orders-url:https://www.meituan.com/account/orderlist}")
    private String meituanOrdersUrl;
    
    @Value("${app.crawler.meituan.request-delay:2000}")
    private long requestDelay;
    
    @Value("${app.crawler.meituan.timeout:30000}")
    private int timeout;
    
    // 半年时间（180天）
    private static final int HALF_YEAR_DAYS = 180;
    
    public UserFeatureCrawlerService(
            CacheService cacheService,
            MerchantService merchantService,
            MerchantCrawlerService merchantCrawlerService) {
        this.cacheService = cacheService;
        this.merchantService = merchantService;
        this.merchantCrawlerService = merchantCrawlerService;
    }
    
    /**
     * 爬取用户特征数据。
     * 从美团用户页面爬取真实数据（需要用户授权Cookie）。
     * 
     * @param userId 用户ID
     * @param userCookie 用户的美团Cookie（可选，如果提供则使用，否则使用全局配置）
     */
    public UserFeature crawlUserFeature(String userId, String userCookie) {
        logger.info("开始爬取美团用户特征，userId: {}", userId);
        
        UserFeature userFeature = new UserFeature();
        userFeature.setUserId(userId);
        
        // 优先使用用户提供的Cookie，否则使用全局配置
        String cookieToUse = StringUtils.hasText(userCookie) ? userCookie : meituanCookie;
        
        // 检查是否有Cookie配置
        if (!StringUtils.hasText(cookieToUse)) {
            logger.warn("未配置美团Cookie，无法爬取真实用户数据，使用模拟数据");
            return generateMockUserFeature(userId);
        }
        
        try {
            // 爬取用户历史订单（使用用户Cookie）
            List<VisitRecord> orders = crawlUserOrders(userId, cookieToUse);
            userFeature.setRecentVisits(orders);
            
            // 从订单数据中分析用户特征
            if (!orders.isEmpty()) {
                // 筛选半年内的订单
                List<VisitRecord> recentOrders = filterRecentOrders(orders);
                
                if (!recentOrders.isEmpty()) {
                    // 获取订单对应的商户数据（优先缓存，然后数据库，最后爬虫）
                    List<Merchant> merchants = getMerchantsFromOrders(recentOrders);
                    
                    // 分析菜系偏好
                    userFeature.setCuisinePrefs(analyzeCuisinePrefs(merchants));
                    
                    // 分析平均消费
                    userFeature.setAvgSpend(analyzeAvgSpend(merchants));
                    
                    // 分析口味偏好
                    userFeature.setTasteVector(analyzeTasteVector(merchants));
                    
                    // 分析地理位置
                    analyzeLocation(merchants, userFeature);
                } else {
                    // 如果没有半年内的订单，使用默认值
                    setDefaultUserFeature(userFeature);
                }
            } else {
                // 如果没有订单数据，使用默认值
                setDefaultUserFeature(userFeature);
            }
            
            logger.info("成功爬取用户特征，userId: {}, 订单数: {}", userId, orders.size());
            
        } catch (Exception e) {
            logger.error("爬取美团用户特征失败，使用模拟数据作为fallback", e);
            return generateMockUserFeature(userId);
        }
        
        return userFeature;
    }
    
    /**
     * 生成模拟用户特征（fallback）
     */
    private UserFeature generateMockUserFeature(String userId) {
        UserFeature userFeature = new UserFeature();
        userFeature.setUserId(userId);
        userFeature.setCuisinePrefs(generateCuisinePrefs());
        userFeature.setTasteVector(generateRandomTasteVector());
        userFeature.setAvgSpend(generateAvgSpend());
        userFeature.setLocation(generateLocation());
        userFeature.setHomeLat(generateHomeLat());
        userFeature.setHomeLng(generateHomeLng());
        userFeature.setRecentVisits(generateRecentVisits(userId));
        return userFeature;
    }
    
    /**
     * 更新用户特征数据。
     * 从美团重新爬取最新数据。
     */
    public UserFeature updateUserFeature(String userId, UserFeature existingFeature) {
        logger.info("开始更新用户特征，userId: {}", userId);
        
        if (existingFeature == null) {
            return crawlUserFeature(userId);
        }
        
        // 重新爬取最新数据
        try {
            if (StringUtils.hasText(meituanCookie)) {
                // 爬取最新的订单数据（使用全局配置的Cookie）
                List<VisitRecord> newOrders = crawlUserOrders(userId, meituanCookie);
                existingFeature.setRecentVisits(newOrders);
                
                // 更新分析结果
                if (!newOrders.isEmpty()) {
                    // 筛选半年内的订单
                    List<VisitRecord> recentOrders = filterRecentOrders(newOrders);
                    
                    if (!recentOrders.isEmpty()) {
                        // 获取订单对应的商户数据
                        List<Merchant> merchants = getMerchantsFromOrders(recentOrders);
                        
                        existingFeature.setCuisinePrefs(analyzeCuisinePrefs(merchants));
                        existingFeature.setAvgSpend(analyzeAvgSpend(merchants));
                        existingFeature.setTasteVector(analyzeTasteVector(merchants));
                        analyzeLocation(merchants, existingFeature);
                    }
                }
            } else {
                // 如果没有Cookie，使用模拟更新
                existingFeature.setRecentVisits(generateRecentVisits(userId));
                if (random.nextDouble() < 0.3) {
                    existingFeature.setTasteVector(generateRandomTasteVector());
                }
                if (random.nextDouble() < 0.2) {
                    existingFeature.setAvgSpend(generateAvgSpend());
                }
            }
        } catch (Exception e) {
            logger.error("更新用户特征失败", e);
        }
        
        logger.info("成功更新用户特征，userId: {}", userId);
        return existingFeature;
    }
    
    private List<String> generateCuisinePrefs() {
        List<String> allCuisines = Arrays.asList(
            "川菜", "粤菜", "湘菜", "鲁菜", "苏菜", "浙菜", "闽菜", "徽菜",
            "东北菜", "西北菜", "日料", "韩料", "西餐", "火锅", "烧烤", "甜品"
        );
        
        List<String> prefs = new ArrayList<>();
        int count = 2 + random.nextInt(4); // 2-5个偏好
        
        for (int i = 0; i < count; i++) {
            String cuisine = allCuisines.get(random.nextInt(allCuisines.size()));
            if (!prefs.contains(cuisine)) {
                prefs.add(cuisine);
            }
        }
        
        return prefs;
    }
    
    private TasteVector generateRandomTasteVector() {
        return new TasteVector(
            random.nextDouble(),
            random.nextDouble(),
            random.nextDouble()
        );
    }
    
    private double generateAvgSpend() {
        // 生成50-300的平均消费
        return 50 + random.nextDouble() * 250;
    }
    
    private String generateLocation() {
        String[] locations = {
            "北京市朝阳区", "北京市海淀区", "北京市西城区", "北京市东城区",
            "上海市浦东新区", "上海市黄浦区", "深圳市南山区", "广州市天河区"
        };
        return locations[random.nextInt(locations.length)];
    }
    
    private Double generateHomeLat() {
        // 北京市区域的纬度范围
        return 39.8 + random.nextDouble() * 0.4;
    }
    
    private Double generateHomeLng() {
        // 北京市区域的经度范围
        return 116.2 + random.nextDouble() * 0.6;
    }
    
    private List<VisitRecord> generateRecentVisits(String userId) {
        List<VisitRecord> visits = new ArrayList<>();
        
        // 生成最近30天内的访问记录
        int visitCount = random.nextInt(10); // 0-9次访问
        
        for (int i = 0; i < visitCount; i++) {
            VisitRecord visit = new VisitRecord();
            visit.setMerchantId("merchant_" + random.nextInt(100));
            visit.setVisitedAt(Instant.now().minus(random.nextInt(30), ChronoUnit.DAYS));
            visits.add(visit);
        }
        
        return visits;
    }
    
    /**
     * 爬取用户历史订单
     * 需要用户授权Cookie才能访问
     * 
     * @param userId 用户ID
     * @param cookie 用户的美团Cookie
     */
    private List<VisitRecord> crawlUserOrders(String userId, String cookie) throws IOException {
        logger.info("开始爬取美团用户历史订单，userId: {}", userId);
        
        List<VisitRecord> orders = new ArrayList<>();
        
        if (!StringUtils.hasText(cookie)) {
            logger.warn("未提供美团Cookie，无法爬取用户订单");
            return orders;
        }
        
        try {
            // 添加延迟
            Thread.sleep(requestDelay);
            
            // 发送HTTP请求获取订单列表页面
            Document doc = fetchMeituanUserDocument(meituanOrdersUrl, cookie);
            
            // 解析订单列表
            orders = parseMeituanOrders(doc);
            
            logger.info("成功爬取 {} 个订单", orders.size());
            
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            logger.error("爬取订单时被中断", e);
        } catch (Exception e) {
            logger.error("爬取美团用户订单失败", e);
            throw e;
        }
        
        return orders;
    }
    
    /**
     * 发送HTTP请求获取美团用户页面（需要Cookie）
     * 
     * @param url 请求URL
     * @param cookie 用户的美团Cookie
     */
    private Document fetchMeituanUserDocument(String url, String cookie) throws IOException {
        logger.debug("请求美团用户页面: {}", url);
        
        // 使用Jsoup发送请求，携带Cookie
        return Jsoup.connect(url)
                .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,*/*;q=0.8")
                .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
                .header("Accept-Encoding", "gzip, deflate, br")
                .header("Connection", "keep-alive")
                .header("Upgrade-Insecure-Requests", "1")
                .header("Sec-Fetch-Dest", "document")
                .header("Sec-Fetch-Mode", "navigate")
                .header("Sec-Fetch-Site", "same-origin")
                .header("Cookie", cookie)
                .timeout(timeout)
                .get();
    }
    
    /**
     * 重载方法，兼容旧代码（使用全局配置的Cookie）
     */
    public UserFeature crawlUserFeature(String userId) {
        return crawlUserFeature(userId, null);
    }
    
    /**
     * 解析美团订单列表
     */
    private List<VisitRecord> parseMeituanOrders(Document doc) {
        List<VisitRecord> orders = new ArrayList<>();
        
        try {
            // 美团订单列表的选择器可能会变化，需要根据实际页面调整
            Elements orderElements = doc.select(".order-item, [class*='order'], [data-order-id]");
            
            if (orderElements.isEmpty()) {
                // 尝试其他可能的选择器
                orderElements = doc.select("tr[data-orderid], .order-list-item");
            }
            
            for (Element orderElement : orderElements) {
                try {
                    VisitRecord order = parseOrderElement(orderElement);
                    if (order != null && order.getMerchantId() != null) {
                        orders.add(order);
                    }
                } catch (Exception e) {
                    logger.warn("解析订单元素失败", e);
                }
            }
            
            // 如果HTML解析失败，尝试从JSON数据中解析
            if (orders.isEmpty()) {
                String pageText = doc.html();
                orders = parseOrdersFromJson(pageText);
            }
            
            logger.info("从页面解析到 {} 个订单", orders.size());
            
        } catch (Exception e) {
            logger.error("解析美团订单列表失败", e);
        }
        
        return orders;
    }
    
    /**
     * 从单个元素解析订单信息
     */
    private VisitRecord parseOrderElement(Element element) {
        VisitRecord order = new VisitRecord();
        
        try {
            // 提取商户ID（从链接或data属性中）
            String merchantId = extractMerchantIdFromOrder(element);
            if (merchantId == null || merchantId.isEmpty()) {
                return null;
            }
            order.setMerchantId(merchantId);
            
            // 提取订单时间
            String timeText = element.selectFirst(".order-time, [class*='time'], [class*='date']") != null ?
                    element.selectFirst(".order-time, [class*='time'], [class*='date']").text() : "";
            order.setVisitedAt(parseOrderTime(timeText));
            
        } catch (Exception e) {
            logger.warn("解析订单元素时出错", e);
            return null;
        }
        
        return order;
    }
    
    /**
     * 从订单元素中提取商户ID
     */
    private String extractMerchantIdFromOrder(Element element) {
        // 尝试从链接中提取
        Element link = element.selectFirst("a[href*='/meishi/'], a[href*='/shop/']");
        if (link != null) {
            String href = link.attr("href");
            Pattern pattern = Pattern.compile("/(?:meishi|shop)/(\\d+)/?");
            Matcher matcher = pattern.matcher(href);
            if (matcher.find()) {
                return matcher.group(1);
            }
        }
        
        // 尝试从data属性中提取
        String orderId = element.attr("data-order-id");
        if (!orderId.isEmpty()) {
            return orderId;
        }
        
        // 尝试从商户名称链接中提取
        Element merchantLink = element.selectFirst("a[href*='merchant'], a[href*='poi']");
        if (merchantLink != null) {
            String href = merchantLink.attr("href");
            Pattern pattern = Pattern.compile("(?:merchant|poi)[_=](\\d+)");
            Matcher matcher = pattern.matcher(href);
            if (matcher.find()) {
                return matcher.group(1);
            }
        }
        
        return null;
    }
    
    /**
     * 解析订单时间
     */
    private Instant parseOrderTime(String timeText) {
        if (timeText == null || timeText.isEmpty()) {
            // 默认返回最近30天内的随机时间
            return Instant.now().minus(random.nextInt(30), ChronoUnit.DAYS);
        }
        
        try {
            // 尝试解析常见的时间格式
            DateTimeFormatter[] formatters = {
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
                DateTimeFormatter.ofPattern("yyyy-MM-dd"),
                DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm"),
                DateTimeFormatter.ofPattern("MM-dd HH:mm")
            };
            
            for (DateTimeFormatter formatter : formatters) {
                try {
                    LocalDateTime dateTime = LocalDateTime.parse(timeText.trim(), formatter);
                    // 如果是没有年份的格式，假设是今年
                    if (dateTime.getYear() == 0) {
                        dateTime = dateTime.withYear(LocalDateTime.now().getYear());
                    }
                    return dateTime.atZone(ZoneId.systemDefault()).toInstant();
                } catch (Exception e) {
                    // 继续尝试下一个格式
                }
            }
            
            // 如果所有格式都失败，尝试提取数字
            Pattern pattern = Pattern.compile("(\\d{4})[年-](\\d{1,2})[月-](\\d{1,2})");
            Matcher matcher = pattern.matcher(timeText);
            if (matcher.find()) {
                int year = Integer.parseInt(matcher.group(1));
                int month = Integer.parseInt(matcher.group(2));
                int day = Integer.parseInt(matcher.group(3));
                LocalDateTime dateTime = LocalDateTime.of(year, month, day, 12, 0);
                return dateTime.atZone(ZoneId.systemDefault()).toInstant();
            }
            
        } catch (Exception e) {
            logger.warn("解析订单时间失败: {}", timeText, e);
        }
        
        // 默认返回最近30天内的随机时间
        return Instant.now().minus(random.nextInt(30), ChronoUnit.DAYS);
    }
    
    /**
     * 从JSON数据中解析订单（备用方案）
     */
    private List<VisitRecord> parseOrdersFromJson(String pageText) {
        List<VisitRecord> orders = new ArrayList<>();
        
        try {
            // 尝试查找页面中的JSON数据
            Pattern jsonPattern = Pattern.compile("window\\._orderList\\s*=\\s*(\\[.*?\\]);", Pattern.DOTALL);
            Matcher matcher = jsonPattern.matcher(pageText);
            
            if (matcher.find()) {
                // 这里可以使用JSON解析库（如Jackson）来解析
                // 由于需要添加依赖，这里先提供一个框架
                // String jsonStr = matcher.group(1);
                logger.debug("找到订单JSON数据，需要进一步解析");
            }
            
        } catch (Exception e) {
            logger.warn("从JSON解析订单失败", e);
        }
        
        return orders;
    }
    
    /**
     * 筛选半年内的订单
     */
    private List<VisitRecord> filterRecentOrders(List<VisitRecord> orders) {
        Instant halfYearAgo = Instant.now().minus(HALF_YEAR_DAYS, ChronoUnit.DAYS);
        return orders.stream()
                .filter(order -> order.getVisitedAt() != null && order.getVisitedAt().isAfter(halfYearAgo))
                .collect(Collectors.toList());
    }
    
    /**
     * 根据订单获取商户数据（优先缓存，然后数据库，最后爬虫）
     */
    private List<Merchant> getMerchantsFromOrders(List<VisitRecord> orders) {
        List<Merchant> merchants = new ArrayList<>();
        List<String> merchantIds = orders.stream()
                .map(VisitRecord::getMerchantId)
                .filter(id -> id != null && !id.isEmpty())
                .distinct()
                .collect(Collectors.toList());
        
        if (merchantIds.isEmpty()) {
            return merchants;
        }
        
        logger.info("开始获取 {} 个商户的特征数据", merchantIds.size());
        
        // 第一步：从缓存获取
        List<String> missingIds = new ArrayList<>();
        for (String merchantId : merchantIds) {
            Merchant merchant = cacheService.getMerchant(merchantId);
            if (merchant != null) {
                merchants.add(merchant);
                logger.debug("从缓存获取商户，merchantId: {}", merchantId);
            } else {
                missingIds.add(merchantId);
            }
        }
        
        if (missingIds.isEmpty()) {
            logger.info("所有商户数据都从缓存获取");
            return merchants;
        }
        
        logger.info("缓存中缺失 {} 个商户，尝试从数据库获取", missingIds.size());
        
        // 第二步：从数据库获取
        List<Merchant> dbMerchants = merchantService.getMerchantsByIds(missingIds);
        List<String> foundInDb = new ArrayList<>();
        for (Merchant merchant : dbMerchants) {
            merchants.add(merchant);
            foundInDb.add(merchant.getId());
            // 写入缓存
            cacheService.cacheMerchant(merchant.getId(), merchant);
            logger.debug("从数据库获取商户并写入缓存，merchantId: {}", merchant.getId());
        }
        
        // 找出数据库中也没有的商户ID
        List<String> needCrawl = missingIds.stream()
                .filter(id -> !foundInDb.contains(id))
                .collect(Collectors.toList());
        
        if (needCrawl.isEmpty()) {
            logger.info("所有缺失的商户数据都从数据库获取");
            return merchants;
        }
        
        logger.info("数据库中缺失 {} 个商户，开始爬虫获取", needCrawl.size());
        
        // 第三步：从爬虫获取
        for (String merchantId : needCrawl) {
            try {
                Merchant merchant = merchantCrawlerService.crawlMerchantDetail(merchantId);
                if (merchant != null) {
                    merchants.add(merchant);
                    // 保存到数据库
                    merchantService.saveMerchant(merchant);
                    // 写入缓存
                    cacheService.cacheMerchant(merchant.getId(), merchant);
                    logger.info("从爬虫获取商户并保存，merchantId: {}", merchantId);
                } else {
                    logger.warn("爬虫未能获取到商户数据，merchantId: {}", merchantId);
                }
            } catch (Exception e) {
                logger.error("爬取商户数据失败，merchantId: {}", merchantId, e);
            }
        }
        
        logger.info("成功获取 {} 个商户的特征数据", merchants.size());
        return merchants;
    }
    
    /**
     * 从商户数据中分析菜系偏好
     * 统计用户订单中各个菜系出现的频率，取前N个作为偏好
     */
    private List<String> analyzeCuisinePrefs(List<Merchant> merchants) {
        if (merchants == null || merchants.isEmpty()) {
            return generateCuisinePrefs();
        }
        
        // 统计各菜系出现的次数
        Map<String, Integer> cuisineCount = new HashMap<>();
        for (Merchant merchant : merchants) {
            if (merchant.getCuisineTags() != null) {
                for (String cuisine : merchant.getCuisineTags()) {
                    cuisineCount.put(cuisine, cuisineCount.getOrDefault(cuisine, 0) + 1);
                }
            }
        }
        
        // 按出现次数排序，取前5个
        List<String> prefs = cuisineCount.entrySet().stream()
                .sorted((e1, e2) -> e2.getValue().compareTo(e1.getValue()))
                .limit(5)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
        
        // 如果结果为空，使用默认值
        if (prefs.isEmpty()) {
            return generateCuisinePrefs();
        }
        
        logger.debug("分析得到用户菜系偏好: {}", prefs);
        return prefs;
    }
    
    /**
     * 从商户数据中分析平均消费
     * 计算用户订单中所有商户的平均价格
     */
    private double analyzeAvgSpend(List<Merchant> merchants) {
        if (merchants == null || merchants.isEmpty()) {
            return generateAvgSpend();
        }
        
        // 计算所有商户的平均价格
        double totalPrice = 0.0;
        int count = 0;
        for (Merchant merchant : merchants) {
            if (merchant.getPriceAvg() > 0) {
                totalPrice += merchant.getPriceAvg();
                count++;
            }
        }
        
        if (count == 0) {
            return generateAvgSpend();
        }
        
        double avgSpend = totalPrice / count;
        logger.debug("分析得到用户平均消费: {}", avgSpend);
        return avgSpend;
    }
    
    /**
     * 从商户数据中分析口味偏好
     * 计算用户订单中所有商户的口味向量的平均值
     */
    private TasteVector analyzeTasteVector(List<Merchant> merchants) {
        if (merchants == null || merchants.isEmpty()) {
            return generateRandomTasteVector();
        }
        
        double totalSweetness = 0.0;
        double totalSpiciness = 0.0;
        double totalSaltiness = 0.0;
        int count = 0;
        
        for (Merchant merchant : merchants) {
            TasteVector tasteVector = merchant.getTasteVector();
            if (tasteVector != null) {
                totalSweetness += tasteVector.getSweetness();
                totalSpiciness += tasteVector.getSpiciness();
                totalSaltiness += tasteVector.getSaltiness();
                count++;
            }
        }
        
        if (count == 0) {
            return generateRandomTasteVector();
        }
        
        TasteVector avgTasteVector = new TasteVector(
                totalSweetness / count,
                totalSpiciness / count,
                totalSaltiness / count
        );
        
        logger.debug("分析得到用户口味向量: sweetness={}, spiciness={}, saltiness={}",
                avgTasteVector.getSweetness(), avgTasteVector.getSpiciness(), avgTasteVector.getSaltiness());
        return avgTasteVector;
    }
    
    /**
     * 从商户数据中分析地理位置
     * 计算用户订单中所有商户的地理位置的平均值，作为常驻位置
     */
    private void analyzeLocation(List<Merchant> merchants, UserFeature userFeature) {
        if (merchants == null || merchants.isEmpty()) {
            userFeature.setLocation(generateLocation());
            userFeature.setHomeLat(generateHomeLat());
            userFeature.setHomeLng(generateHomeLng());
            return;
        }
        
        // 统计位置信息
        double totalLat = 0.0;
        double totalLng = 0.0;
        int count = 0;
        String mostCommonLocation = null;
        Map<String, Integer> locationCount = new HashMap<>();
        
        for (Merchant merchant : merchants) {
            // 统计经纬度
            if (merchant.getLat() != null && merchant.getLng() != null) {
                totalLat += merchant.getLat();
                totalLng += merchant.getLng();
                count++;
            }
            
            // 统计位置字符串
            if (merchant.getLocation() != null && !merchant.getLocation().isEmpty()) {
                locationCount.put(merchant.getLocation(), 
                        locationCount.getOrDefault(merchant.getLocation(), 0) + 1);
            }
        }
        
        // 设置平均经纬度
        if (count > 0) {
            userFeature.setHomeLat(totalLat / count);
            userFeature.setHomeLng(totalLng / count);
        } else {
            userFeature.setHomeLat(generateHomeLat());
            userFeature.setHomeLng(generateHomeLng());
        }
        
        // 设置最常见的位置
        if (!locationCount.isEmpty()) {
            mostCommonLocation = locationCount.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse(null);
        }
        
        userFeature.setLocation(mostCommonLocation != null ? mostCommonLocation : generateLocation());
        
        logger.debug("分析得到用户位置: location={}, lat={}, lng={}",
                userFeature.getLocation(), userFeature.getHomeLat(), userFeature.getHomeLng());
    }
    
    /**
     * 设置默认用户特征
     */
    private void setDefaultUserFeature(UserFeature userFeature) {
        userFeature.setCuisinePrefs(generateCuisinePrefs());
        userFeature.setTasteVector(generateRandomTasteVector());
        userFeature.setAvgSpend(generateAvgSpend());
        userFeature.setLocation(generateLocation());
        userFeature.setHomeLat(generateHomeLat());
        userFeature.setHomeLng(generateHomeLng());
    }
}